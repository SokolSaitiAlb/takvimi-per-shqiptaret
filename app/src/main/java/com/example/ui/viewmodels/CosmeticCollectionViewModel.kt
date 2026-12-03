package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.models.cosmetics.CosmeticCatalog
import com.example.data.models.cosmetics.CosmeticItem
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticType
import com.example.data.models.cosmetics.EquippedCosmetics
import com.example.data.models.cosmetics.OwnedCosmetic
import com.example.data.repository.community.FirebaseAuthRepositoryImpl
import com.example.data.repository.cosmetics.CosmeticRepository
import com.example.data.repository.cosmetics.FirebaseCosmeticRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * UI State model for cosmetic collections and profile personalization.
 */
data class CosmeticCollectionUiState(
    val catalog: List<CosmeticItem> = CosmeticCatalog.ALL_ITEMS,
    val ownedMap: Map<String, OwnedCosmetic> = emptyMap(),
    val equipped: EquippedCosmetics = EquippedCosmetics(),
    val selectedTypeFilter: CosmeticType? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Foundational ViewModel boundary for Takvimi Collections / Cosmetics system.
 * Acts as a testable bridge between domain repositories and future UI layers.
 */
class CosmeticCollectionViewModel @JvmOverloads constructor(
    application: Application,
    private val cosmeticRepository: CosmeticRepository = FirebaseCosmeticRepositoryImpl(application),
    private val authRepository: com.example.data.repository.community.AuthRepository = FirebaseAuthRepositoryImpl(application)
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CosmeticCollectionUiState())
    val uiState: StateFlow<CosmeticCollectionUiState> = _uiState.asStateFlow()

    init {
        observeRepositoryFlows()
        loadCatalogAndUserData()
    }

    private fun observeRepositoryFlows() {
        viewModelScope.launch {
            combine(
                cosmeticRepository.ownedCosmeticsFlow,
                cosmeticRepository.equippedCosmeticsFlow
            ) { owned, equipped ->
                Pair(owned, equipped)
            }.collect { (owned, equipped) ->
                _uiState.update { current ->
                    current.copy(
                        ownedMap = owned,
                        equipped = equipped
                    )
                }
            }
        }
    }

    fun loadCatalogAndUserData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val catalogResult = cosmeticRepository.getCatalog()
            val catalog = catalogResult.getOrDefault(CosmeticCatalog.ALL_ITEMS)

            val currentUser = authRepository.currentUser.value
            val uid = currentUser?.uid ?: "local_user"
            cosmeticRepository.getOwnedCosmetics(uid)

            _uiState.update { current ->
                current.copy(
                    catalog = catalog,
                    isLoading = false
                )
            }
        }
    }

    fun filterByType(type: CosmeticType?) {
        _uiState.update { it.copy(selectedTypeFilter = type) }
    }

    fun equipCosmetic(cosmeticId: String) {
        viewModelScope.launch {
            val currentUser = authRepository.currentUser.value
            val uid = currentUser?.uid ?: "local_user"
            val result = cosmeticRepository.equipCosmetic(uid, cosmeticId)
            if (result.isFailure) {
                _uiState.update { it.copy(errorMessage = result.exceptionOrNull()?.localizedMessage) }
            }
        }
    }

    fun unequipCosmetic(cosmeticId: String) {
        viewModelScope.launch {
            val currentUser = authRepository.currentUser.value
            val uid = currentUser?.uid ?: "local_user"
            val result = cosmeticRepository.unequipCosmetic(uid, cosmeticId)
            if (result.isFailure) {
                _uiState.update { it.copy(errorMessage = result.exceptionOrNull()?.localizedMessage) }
            }
        }
    }

    fun getOwnershipState(cosmeticId: String): CosmeticOwnershipState {
        val state = _uiState.value
        val isEquipped = when (cosmeticId) {
            state.equipped.activeAvatarFrameId,
            state.equipped.activeProfileBackgroundId,
            state.equipped.activeThemeId,
            state.equipped.activeBadgeId -> true
            else -> false
        }
        if (isEquipped) return CosmeticOwnershipState.EQUIPPED
        return if (state.ownedMap.containsKey(cosmeticId)) CosmeticOwnershipState.OWNED else CosmeticOwnershipState.LOCKED
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
