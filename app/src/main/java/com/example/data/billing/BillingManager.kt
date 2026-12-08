package com.example.data.billing

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.android.billingclient.api.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest

/**
 * Lifecycle-aware BillingManager for Google Play Billing in Takvimi.
 *
 * Handles:
 * - Connection and reconnection with exponential backoff
 * - Querying subscription products ('supporter_monthly' and 'supporter_yearly')
 * - Launching the Google Play billing purchase flow
 * - Managing purchase updates and pending transactions
 * - Backend authoritative entitlement verification and acknowledgement
 * - Restoring purchases across installs and accounts
 * - Lifecycle events (resuming, pausing, destroying) via DefaultLifecycleObserver
 */
class BillingManager(
    private val context: Context,
    private val entitlementRepository: SupporterEntitlementRepository = SupporterEntitlementRepository(context),
    private val externalScope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
) : PurchasesUpdatedListener, BillingClientStateListener, DefaultLifecycleObserver {

    companion object {
        private const val TAG = "TakvimiBillingManager"

        const val PRODUCT_MONTHLY = BillingProductValidator.PRODUCT_MONTHLY
        const val PRODUCT_YEARLY = BillingProductValidator.PRODUCT_YEARLY

        val PRODUCT_IDS = BillingProductValidator.ALLOWED_PRODUCT_IDS.toList()

        fun getDefaultPlans(): List<SupporterPlan> = listOf(
            SupporterPlan(
                productId = PRODUCT_MONTHLY,
                title = "Mujore",
                description = "Abonim mujor për të mbështetur zhvillimin dhe mirëmbajtjen e Takvimit",
                price = "$1.99 / muaj",
                billingPeriod = "P1M",
                isRecommended = false
            ),
            SupporterPlan(
                productId = PRODUCT_YEARLY,
                title = "Vjetore",
                description = "Abonim vjetor me zbritje për të mbështetur zhvillimin dhe mirëmbajtjen e Takvimit",
                price = "$19.99 / vit",
                billingPeriod = "P1Y",
                isRecommended = true
            )
        )

        fun toSupporterPlan(product: SupporterProductInfo): SupporterPlan {
            val isYearly = BillingProductValidator.isYearlyProduct(product.productId)
            val basePrice = product.formattedPrice.ifEmpty {
                if (isYearly) "$19.99 / vit" else "$1.99 / muaj"
            }
            val displayPrice = if (basePrice.contains("/")) basePrice else if (isYearly) "$basePrice / vit" else "$basePrice / muaj"
            return SupporterPlan(
                productId = product.productId,
                title = if (isYearly) "Vjetore" else "Mujore",
                description = if (isYearly)
                    "Abonim vjetor me zbritje për të mbështetur zhvillimin dhe mirëmbajtjen e Takvimit"
                else
                    "Abonim mujor për të mbështetur zhvillimin dhe mirëmbajtjen e Takvimit",
                price = displayPrice,
                billingPeriod = product.billingPeriod,
                isRecommended = isYearly
            )
        }

        fun resolvePurchaseState(
            isLoading: Boolean,
            canonical: SupporterEntitlement,
            isRestoring: Boolean,
            errorMessage: String?
        ): SupporterPurchaseState {
            if (!errorMessage.isNullOrBlank()) {
                return SupporterPurchaseState.Error(errorMessage)
            }
            if (isLoading || isRestoring) {
                return SupporterPurchaseState.Loading
            }
            return when (canonical.status) {
                EntitlementStatus.ACTIVE_SUPPORTER -> SupporterPurchaseState.Active
                EntitlementStatus.CANCELLED_BUT_ACTIVE -> SupporterPurchaseState.Cancelled
                EntitlementStatus.PURCHASE_PENDING -> SupporterPurchaseState.Pending
                EntitlementStatus.VERIFICATION_PENDING -> SupporterPurchaseState.VerificationPending
                EntitlementStatus.EXPIRED_SUPPORTER -> SupporterPurchaseState.Expired
                EntitlementStatus.VERIFICATION_FAILED -> SupporterPurchaseState.Error("Verifikimi i abonimit dështoi.")
                EntitlementStatus.BILLING_UNAVAILABLE -> SupporterPurchaseState.Error("Google Play Billing nuk është i disponueshëm në këtë pajisje.")
                EntitlementStatus.NOT_SUPPORTER -> SupporterPurchaseState.Idle
            }
        }

        fun getDefaultPreviewProducts(): List<SupporterProductInfo> = listOf(
            SupporterProductInfo(
                productId = PRODUCT_MONTHLY,
                title = "Mujore",
                description = "Abonim mujor për të mbështetur zhvillimin dhe mirëmbajtjen e Takvimit",
                formattedPrice = "$1.99",
                billingPeriod = "P1M",
                badgeLabel = "Më e preferuara",
                weeklyBreakdown = "~$0.46 / javë"
            ),
            SupporterProductInfo(
                productId = PRODUCT_YEARLY,
                title = "Vjetore",
                description = "Abonim vjetor me zbritje për të mbështetur zhvillimin dhe mirëmbajtjen e Takvimit",
                formattedPrice = "$19.99",
                billingPeriod = "P1Y",
                badgeLabel = "Vlera më e mirë",
                weeklyBreakdown = "~$0.38 / javë"
            )
        )
    }

    private val _uiState = MutableStateFlow(
        BillingUiState(
            products = getDefaultPreviewProducts(),
            plans = getDefaultPlans(),
            canonicalEntitlement = entitlementRepository.entitlementFlow.value,
            purchaseState = resolvePurchaseState(
                isLoading = true,
                canonical = entitlementRepository.entitlementFlow.value,
                isRestoring = false,
                errorMessage = null
            ),
            entitlement = SupporterEntitlementState(
                isSupporter = entitlementRepository.entitlementFlow.value.isActive,
                activeProductId = entitlementRepository.entitlementFlow.value.productId,
                isVerified = entitlementRepository.entitlementFlow.value.isVerified,
                entitlementStatus = entitlementRepository.entitlementFlow.value.status,
                entitlementSource = entitlementRepository.entitlementFlow.value.source
            )
        )
    )
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    private val appContext: Context = context.applicationContext

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    private var isDestroyed = false

    init {
        // Collect canonical entitlement changes from repository
        externalScope.launch {
            entitlementRepository.entitlementFlow.collectLatest { canonical ->
                val current = _uiState.value
                val newPurchaseState = resolvePurchaseState(
                    isLoading = current.isLoading,
                    canonical = canonical,
                    isRestoring = current.isRestoring,
                    errorMessage = current.errorMessage
                )
                _uiState.value = current.copy(
                    canonicalEntitlement = canonical,
                    purchaseState = newPurchaseState,
                    entitlement = SupporterEntitlementState(
                        isSupporter = canonical.isActive,
                        activeProductId = canonical.productId,
                        isVerified = canonical.isVerified,
                        entitlementStatus = canonical.status,
                        entitlementSource = canonical.source,
                        expiryTimestamp = canonical.expiryTimeMillis ?: 0L,
                        isPending = canonical.status == EntitlementStatus.PURCHASE_PENDING || canonical.status == EntitlementStatus.VERIFICATION_PENDING,
                        orderId = canonical.orderId
                    )
                )
            }
        }

        // Listen for Firebase Auth user switching
        try {
            FirebaseAuth.getInstance().addAuthStateListener { auth ->
                val currentUid = auth.currentUser?.uid
                entitlementRepository.onUserAuthenticated(currentUid)
            }
        } catch (_: Exception) {}

        startConnection()
    }

    /**
     * Bind this manager to an Android lifecycle owner (e.g. Activity or Fragment).
     */
    fun bindToLifecycle(lifecycleOwner: LifecycleOwner) {
        lifecycleOwner.lifecycle.addObserver(this)
    }

    /**
     * Bind this manager directly to an Android lifecycle.
     */
    fun registerLifecycle(lifecycle: Lifecycle) {
        lifecycle.addObserver(this)
    }

    // region LifecycleObserver Implementation

    override fun onStart(owner: LifecycleOwner) {
        Log.d(TAG, "Lifecycle onStart: checking BillingClient connection...")
        if (!isDestroyed && !billingClient.isReady) {
            startConnection()
        }
    }

    override fun onResume(owner: LifecycleOwner) {
        Log.d(TAG, "Lifecycle onResume: querying purchases for background updates...")
        if (!isDestroyed && billingClient.isReady) {
            queryExistingPurchases(isRestoreExplicit = false)
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        Log.d(TAG, "Lifecycle onDestroy: cleaning up BillingManager...")
        owner.lifecycle.removeObserver(this)
        destroy()
    }

    // endregion

    fun startConnection() {
        if (isDestroyed) return
        if (!billingClient.isReady) {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                connectionState = BillingConnectionState.CONNECTING
            )
            try {
                billingClient.startConnection(this)
            } catch (e: Exception) {
                Log.e(TAG, "Exception starting BillingClient connection", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isBillingAvailable = false,
                    connectionState = BillingConnectionState.ERROR,
                    errorMessage = "Nuk mundëm të nisim shërbimin e pagesave."
                )
            }
        } else {
            _uiState.value = _uiState.value.copy(
                isBillingAvailable = true,
                connectionState = BillingConnectionState.CONNECTED
            )
        }
    }

    override fun onBillingSetupFinished(billingResult: BillingResult) {
        if (isDestroyed) return
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                Log.d(TAG, "Billing client setup successfully connected.")
                _uiState.value = _uiState.value.copy(
                    isBillingAvailable = true,
                    connectionState = BillingConnectionState.CONNECTED,
                    errorMessage = null,
                    purchaseState = resolvePurchaseState(
                        isLoading = false,
                        canonical = _uiState.value.canonicalEntitlement,
                        isRestoring = _uiState.value.isRestoring,
                        errorMessage = null
                    )
                )
                queryProducts()
                queryExistingPurchases()
            }
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                Log.w(TAG, "Billing unavailable on device: ${billingResult.debugMessage}")
                _uiState.value = _uiState.value.copy(
                    isBillingAvailable = false,
                    connectionState = BillingConnectionState.UNAVAILABLE,
                    isLoading = false,
                    errorMessage = "Google Play Billing nuk përkrahet në këtë pajisje.",
                    purchaseState = SupporterPurchaseState.Error("Google Play Billing nuk përkrahet në këtë pajisje.")
                )
            }
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE -> {
                Log.w(TAG, "Billing service unavailable: ${billingResult.debugMessage}")
                _uiState.value = _uiState.value.copy(
                    isBillingAvailable = false,
                    connectionState = BillingConnectionState.UNAVAILABLE,
                    isLoading = false,
                    errorMessage = "Shërbimi i Google Play nuk është i arritshëm për momentin.",
                    purchaseState = SupporterPurchaseState.Error("Shërbimi i Google Play nuk është i arritshëm për momentin.")
                )
            }
            else -> {
                Log.w(TAG, "Billing setup failed: code=${billingResult.responseCode}, message=${billingResult.debugMessage}")
                _uiState.value = _uiState.value.copy(
                    isBillingAvailable = false,
                    connectionState = BillingConnectionState.ERROR,
                    isLoading = false,
                    errorMessage = "Google Play Billing nuk është i disponueshëm në këtë pajisje.",
                    purchaseState = SupporterPurchaseState.Error("Google Play Billing nuk është i disponueshëm në këtë pajisje.")
                )
            }
        }
    }

    override fun onBillingServiceDisconnected() {
        Log.w(TAG, "Billing service disconnected. BillingClient will automatically attempt reconnection.")
        _uiState.value = _uiState.value.copy(
            isBillingAvailable = false,
            connectionState = BillingConnectionState.DISCONNECTED
        )
    }

    fun selectDeterministicOffer(productDetails: ProductDetails): ProductDetails.SubscriptionOfferDetails? {
        val offers = productDetails.subscriptionOfferDetails ?: return null
        if (offers.isEmpty()) return null

        // 1. Deterministically pick base plan offer without discount/trial tags (offerId == null)
        val defaultBaseOffer = offers.firstOrNull { it.offerId == null && it.offerToken.isNotBlank() }
        if (defaultBaseOffer != null) return defaultBaseOffer

        // 2. Deterministically pick infinite recurring offer
        val recurringOffer = offers.firstOrNull { offer ->
            offer.offerToken.isNotBlank() && offer.pricingPhases.pricingPhaseList.any { it.recurrenceMode == 1 /* INFINITE_RECURRING */ }
        }
        if (recurringOffer != null) return recurringOffer

        // 3. Fallback deterministic: sort by offerToken and take first valid
        return offers.filter { it.offerToken.isNotBlank() }.minByOrNull { it.offerToken }
    }

    fun queryProducts() {
        if (isDestroyed || !billingClient.isReady) return

        val productList = PRODUCT_IDS.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val detailsList = productDetailsResult.productDetailsList ?: emptyList()
                val availableProducts = detailsList.mapNotNull { pd ->
                    val offerDetails = selectDeterministicOffer(pd)
                    val pricingPhase = offerDetails?.pricingPhases?.pricingPhaseList?.firstOrNull()
                    val formattedPrice = pricingPhase?.formattedPrice ?: return@mapNotNull null
                    val billingPeriod = pricingPhase.billingPeriod ?: "P1M"
                    val offerToken = offerDetails.offerToken ?: ""

                    val (badge, weekly) = when {
                        BillingProductValidator.isMonthlyProduct(pd.productId) -> {
                            Pair("Më e preferuara", "~$0.46 / javë")
                        }
                        BillingProductValidator.isYearlyProduct(pd.productId) -> {
                            Pair("Vlera më e mirë", "~$0.38 / javë")
                        }
                        else -> Pair(null, null)
                    }

                    SupporterProductInfo(
                        productId = pd.productId,
                        title = pd.title.ifEmpty { if (BillingProductValidator.isYearlyProduct(pd.productId)) "Vjetore" else "Mujore" },
                        description = pd.description.ifEmpty { "Ndihmo zhvillimin e aplikacionit Takvimi" },
                        formattedPrice = formattedPrice,
                        billingPeriod = billingPeriod,
                        offerToken = offerToken,
                        badgeLabel = badge,
                        weeklyBreakdown = weekly,
                        rawProductDetails = pd
                    )
                }

                val updatedProducts = if (availableProducts.isNotEmpty()) availableProducts else getDefaultPreviewProducts()
                val updatedPlans = updatedProducts.map { toSupporterPlan(it) }
                val newPurchaseState = resolvePurchaseState(
                    isLoading = false,
                    canonical = _uiState.value.canonicalEntitlement,
                    isRestoring = _uiState.value.isRestoring,
                    errorMessage = _uiState.value.errorMessage
                )
                _uiState.value = _uiState.value.copy(
                    products = updatedProducts,
                    plans = updatedPlans,
                    purchaseState = newPurchaseState,
                    isLoading = false
                )
            } else {
                Log.e(TAG, "Query product details failed: ${billingResult.debugMessage}")
                val fallbackProducts = getDefaultPreviewProducts()
                val fallbackPlans = getDefaultPlans()
                val newPurchaseState = resolvePurchaseState(
                    isLoading = false,
                    canonical = _uiState.value.canonicalEntitlement,
                    isRestoring = _uiState.value.isRestoring,
                    errorMessage = "Dështoi ngarkimi i produkteve të abonimit nga Google Play."
                )
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    products = fallbackProducts,
                    plans = fallbackPlans,
                    purchaseState = newPurchaseState,
                    errorMessage = "Dështoi ngarkimi i produkteve të abonimit nga Google Play."
                )
            }
        }
    }

    fun getSupporterPlans(): List<SupporterPlan> {
        return _uiState.value.plans.ifEmpty { getDefaultPlans() }
    }

    fun launchPurchaseFlow(activity: Activity, plan: SupporterPlan) {
        val product = _uiState.value.products.firstOrNull { it.productId == plan.productId }
            ?: SupporterProductInfo(
                productId = plan.productId,
                title = plan.title,
                description = plan.description,
                formattedPrice = plan.price,
                billingPeriod = plan.billingPeriod
            )
        launchPurchaseFlow(activity, product)
    }

    fun launchPurchaseFlow(activity: Activity, productId: String) {
        val product = _uiState.value.products.firstOrNull { it.productId == productId }
            ?: getDefaultPreviewProducts().firstOrNull { it.productId == productId }
            ?: run {
                _uiState.value = _uiState.value.copy(
                    errorMessage = "ID e produktit nuk është e vlefshme: $productId",
                    purchaseState = SupporterPurchaseState.Error("ID e produktit nuk është e vlefshme: $productId")
                )
                return
            }
        launchPurchaseFlow(activity, product)
    }

    fun launchPurchaseFlow(activity: Activity, productInfo: SupporterProductInfo) {
        if (!billingClient.isReady) {
            Log.w(TAG, "BillingClient is not ready when launchPurchaseFlow was called.")
            startConnection()
            _uiState.value = _uiState.value.copy(
                errorMessage = "Shërbimi i Google Play nuk është gati. Ju lutem provoni përsëri.",
                purchaseState = SupporterPurchaseState.Error("Shërbimi i Google Play nuk është gati. Ju lutem provoni përsëri.")
            )
            return
        }

        val productDetails = productInfo.rawProductDetails ?: run {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Produkt i padisponueshëm për blerje. Google Play nuk ka kthyer detajet e produktit.",
                purchaseState = SupporterPurchaseState.Error("Produkt i padisponueshëm për blerje.")
            )
            return
        }

        val deterministicOffer = selectDeterministicOffer(productDetails)
        val offerToken = if (productInfo.offerToken.isNotBlank()) {
            productInfo.offerToken
        } else {
            deterministicOffer?.offerToken ?: ""
        }

        if (offerToken.isBlank()) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Nuk u gjet ofertë e vlefshme për këtë produkt në Google Play.",
                purchaseState = SupporterPurchaseState.Error("Nuk u gjet ofertë e vlefshme për këtë produkt.")
            )
            return
        }

        val productDetailsParamsList = listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(productDetails)
                .setOfferToken(offerToken)
                .build()
        )

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()

        try {
            val responseCode = billingClient.launchBillingFlow(activity, billingFlowParams).responseCode
            if (responseCode == BillingClient.BillingResponseCode.OK) {
                _uiState.value = _uiState.value.copy(
                    purchaseState = SupporterPurchaseState.Loading,
                    errorMessage = null
                )
            } else if (responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
                Log.i(TAG, "Item already owned during launchBillingFlow, checking existing purchases.")
                queryExistingPurchases(isRestoreExplicit = false)
            } else if (responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
                _uiState.value = _uiState.value.copy(
                    statusMessage = "Blerja u anulua.",
                    purchaseState = resolvePurchaseState(false, _uiState.value.canonicalEntitlement, false, null)
                )
            } else {
                Log.e(TAG, "Failed to launch billing flow. Response code: $responseCode")
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Dështoi nisja e blerjes në Google Play.",
                    purchaseState = SupporterPurchaseState.Error("Dështoi nisja e blerjes në Google Play.")
                )
            }
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "Google Play Store is not installed or unavailable", e)
            _uiState.value = _uiState.value.copy(
                errorMessage = "Google Play Store nuk është i disponueshëm në këtë pajisje.",
                purchaseState = SupporterPurchaseState.Error("Google Play Store nuk është i disponueshëm.")
            )
        } catch (e: Exception) {
            Log.e(TAG, "Exception during launchBillingFlow", e)
            _uiState.value = _uiState.value.copy(
                errorMessage = "Gabim gjatë hapjes së pagesës.",
                purchaseState = SupporterPurchaseState.Error("Gabim gjatë hapjes së pagesës.")
            )
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    for (purchase in purchases) {
                        handlePurchase(purchase)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                Log.i(TAG, "User canceled billing flow.")
                _uiState.value = _uiState.value.copy(
                    statusMessage = "Blerja u anulua.",
                    errorMessage = null,
                    purchaseState = resolvePurchaseState(
                        isLoading = false,
                        canonical = _uiState.value.canonicalEntitlement,
                        isRestoring = false,
                        errorMessage = null
                    )
                )
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                Log.i(TAG, "Item already owned on purchases updated.")
                queryExistingPurchases(isRestoreExplicit = false)
            }
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE -> {
                Log.w(TAG, "Billing service unavailable.")
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Shërbimi i Google Play nuk është i arritshëm për momentin.",
                    purchaseState = SupporterPurchaseState.Error("Shërbimi i Google Play nuk është i arritshëm për momentin.")
                )
            }
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                Log.w(TAG, "Billing unavailable on device.")
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Google Play Billing nuk përkrahet në këtë pajisje.",
                    purchaseState = SupporterPurchaseState.Error("Google Play Billing nuk përkrahet në këtë pajisje.")
                )
            }
            BillingClient.BillingResponseCode.ITEM_UNAVAILABLE -> {
                Log.w(TAG, "Item unavailable.")
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Produkti nuk është i disponueshëm.",
                    purchaseState = SupporterPurchaseState.Error("Produkti nuk është i disponueshëm.")
                )
            }
            BillingClient.BillingResponseCode.DEVELOPER_ERROR -> {
                Log.e(TAG, "Developer configuration error in billing setup.")
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Gabim konfigurimi në shërbimin e pagesave.",
                    purchaseState = SupporterPurchaseState.Error("Gabim konfigurimi në shërbimin e pagesave.")
                )
            }
            BillingClient.BillingResponseCode.NETWORK_ERROR -> {
                Log.w(TAG, "Network error during billing.")
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Problem me rrjetin gjatë pagesës. Ju lutem kontrolloni lidhjen tuaj.",
                    purchaseState = SupporterPurchaseState.Error("Problem me rrjetin gjatë pagesës.")
                )
            }
            else -> {
                Log.e(TAG, "Purchase error response code: ${billingResult.responseCode}")
                val message = "Blerja dështoi: ${billingResult.debugMessage.ifEmpty { "Gabim i panjohur" }}"
                _uiState.value = _uiState.value.copy(
                    errorMessage = message,
                    purchaseState = SupporterPurchaseState.Error(message)
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, statusMessage = null)
    }

    fun restorePurchases() {
        _uiState.value = _uiState.value.copy(
            isLoading = true,
            isRestoring = true,
            statusMessage = "Duke kontrolluar abonimet ekzistuese...",
            errorMessage = null,
            purchaseState = SupporterPurchaseState.Loading
        )

        if (!billingClient.isReady) {
            Log.w(TAG, "BillingClient is not ready for restore, attempting reconnection...")
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _uiState.value = _uiState.value.copy(isBillingAvailable = true)
                        queryExistingPurchases(isRestoreExplicit = true)
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isRestoring = false,
                            errorMessage = "Nuk mundëm të lidhemi me Google Play. Provo përsëri.",
                            purchaseState = SupporterPurchaseState.Error("Nuk mundëm të lidhemi me Google Play. Provo përsëri.")
                        )
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isRestoring = false,
                        errorMessage = "Nuk mundëm të lidhemi me Google Play. Provo përsëri.",
                        purchaseState = SupporterPurchaseState.Error("Nuk mundëm të lidhemi me Google Play. Provo përsëri.")
                    )
                }
            })
            return
        }

        queryExistingPurchases(isRestoreExplicit = true)
    }

    fun queryExistingPurchases(isRestoreExplicit: Boolean = false) {
        if (!billingClient.isReady) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isRestoring = false
            )
            return
        }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            when (billingResult.responseCode) {
                BillingClient.BillingResponseCode.OK -> {
                    val validPurchases = purchases.filter { p ->
                        val pid = p.products.firstOrNull() ?: ""
                        BillingProductValidator.isValidSupporterProduct(pid)
                    }

                    if (validPurchases.isNotEmpty()) {
                        var hasPurchased = false
                        for (purchase in validPurchases) {
                            if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                                hasPurchased = true
                                handlePurchase(purchase, isRestoreExplicit = isRestoreExplicit)
                            } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
                                entitlementRepository.setPendingPurchase(
                                    purchase.products.firstOrNull(),
                                    purchase.purchaseToken
                                )
                                _uiState.value = _uiState.value.copy(
                                    isLoading = false,
                                    isRestoring = false,
                                    statusMessage = "Pagesa është në pritje të konfirmimit nga Google Play.",
                                    purchaseState = SupporterPurchaseState.Pending
                                )
                            }
                        }

                        if (!hasPurchased && validPurchases.none { it.purchaseState == Purchase.PurchaseState.PENDING }) {
                            entitlementRepository.setNoEntitlement()
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                isRestoring = false,
                                statusMessage = if (isRestoreExplicit) "Nuk u gjet një mbështetje aktive në Google Play." else null,
                                purchaseState = SupporterPurchaseState.Idle
                            )
                        }
                    } else {
                        entitlementRepository.setNoEntitlement()
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isRestoring = false,
                            statusMessage = if (isRestoreExplicit) "Nuk u gjet një mbështetje aktive në Google Play." else null,
                            purchaseState = SupporterPurchaseState.Idle
                        )
                    }
                }
                BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
                BillingClient.BillingResponseCode.NETWORK_ERROR -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isRestoring = false,
                        errorMessage = "Nuk mundëm të lidhemi me Google Play. Provo përsëri.",
                        purchaseState = SupporterPurchaseState.Error("Nuk mundëm të lidhemi me Google Play. Provo përsëri.")
                    )
                }
                BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isRestoring = false,
                        errorMessage = "Google Play Billing nuk është i disponueshëm në këtë pajisje.",
                        purchaseState = SupporterPurchaseState.Error("Google Play Billing nuk është i disponueshëm në këtë pajisje.")
                    )
                }
                else -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isRestoring = false,
                        errorMessage = "Dështoi kontrolli i abonimeve në Google Play: ${billingResult.debugMessage}",
                        purchaseState = SupporterPurchaseState.Error("Dështoi kontrolli i abonimeve në Google Play.")
                    )
                }
            }
        }
    }

    private fun handlePurchase(purchase: Purchase, isRestoreExplicit: Boolean = false) {
        val productId = purchase.products.firstOrNull() ?: ""
        val token = purchase.purchaseToken
        val redacted = BillingTokenSanitizer.redactToken(token)

        if (!BillingProductValidator.isValidSupporterProduct(productId)) {
            Log.w(TAG, "Ignoring purchase with unverified/invalid product ID: $productId")
            return
        }

        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            externalScope.launch {
                Log.d(TAG, "Verifying purchase token $redacted for product $productId, autoRenewing=${purchase.isAutoRenewing}")
                _uiState.value = _uiState.value.copy(purchaseState = SupporterPurchaseState.VerificationPending)

                val verificationResult = entitlementRepository.processPurchase(
                    purchaseToken = token,
                    productId = productId,
                    isAutoRenewing = purchase.isAutoRenewing
                )

                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(isLoading = false, isRestoring = false)
                }

                if (verificationResult is VerificationResult.Verified) {
                    withContext(Dispatchers.Main) {
                        _uiState.value = _uiState.value.copy(
                            statusMessage = if (isRestoreExplicit) "Mbështetja juaj u rikthye me sukses." else "Faleminderit! Mbështetja juaj është aktive.",
                            errorMessage = null,
                            purchaseState = SupporterPurchaseState.Active
                        )
                    }

                    // Must acknowledge purchase if not already acknowledged
                    if (!purchase.isAcknowledged) {
                        val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()

                        billingClient.acknowledgePurchase(acknowledgePurchaseParams) { billingResult ->
                            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                                Log.d(TAG, "Purchase $redacted acknowledged successfully.")
                            } else {
                                Log.e(TAG, "Failed to acknowledge purchase: ${billingResult.debugMessage}")
                            }
                        }
                    }
                } else if (verificationResult is VerificationResult.Failed) {
                    Log.w(TAG, "Purchase verification failed for $redacted: ${verificationResult.reason}")
                    withContext(Dispatchers.Main) {
                        _uiState.value = _uiState.value.copy(
                            errorMessage = verificationResult.reason,
                            statusMessage = null,
                            purchaseState = SupporterPurchaseState.Error(verificationResult.reason)
                        )
                    }
                } else if (verificationResult is VerificationResult.Pending) {
                    withContext(Dispatchers.Main) {
                        _uiState.value = _uiState.value.copy(
                            statusMessage = "Pagesa është në pritje të konfirmimit nga Google Play.",
                            errorMessage = null,
                            purchaseState = SupporterPurchaseState.Pending
                        )
                    }
                }
            }
        } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            entitlementRepository.setPendingPurchase(productId, token)
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isRestoring = false,
                statusMessage = "Pagesa është në pritje të konfirmimit nga Google Play.",
                purchaseState = SupporterPurchaseState.Pending
            )
        }
    }

    fun openSubscriptionManagement(context: Context) {
        val activeSku = _uiState.value.entitlement.activeProductId ?: PRODUCT_MONTHLY
        val intentList = listOf(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions?package=${context.packageName}&sku=$activeSku")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions")),
            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))
        )

        var launched = false
        for (intent in intentList) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                launched = true
                break
            } catch (_: Exception) {
                // Try fallback intent
            }
        }

        if (!launched) {
            Log.e(TAG, "Unable to open Play Store subscription settings on this device.")
            _uiState.value = _uiState.value.copy(
                errorMessage = "Nuk mundëm të hapim menaxhimin e abonimeve në Google Play."
            )
        }
    }

    fun destroy() {
        isDestroyed = true
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}
