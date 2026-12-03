package com.example.ui.viewmodels

import androidx.lifecycle.ViewModel
import com.example.data.repository.KhairPartner
import com.example.data.repository.KhairPartnersRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class KhairPartnersViewModel : ViewModel() {
    private val repository = KhairPartnersRepository()

    private val _partners = MutableStateFlow<List<KhairPartner>>(emptyList())
    val partners: StateFlow<List<KhairPartner>> = _partners.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Të gjitha")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    init {
        _partners.value = repository.getPartners()
    }

    fun filterByCategory(category: String) {
        _selectedCategory.value = category
        if (category == "Të gjitha") {
            _partners.value = repository.getPartners()
        } else {
            _partners.value = repository.getPartners().filter { it.category.equals(category, ignoreCase = true) }
        }
    }
}
