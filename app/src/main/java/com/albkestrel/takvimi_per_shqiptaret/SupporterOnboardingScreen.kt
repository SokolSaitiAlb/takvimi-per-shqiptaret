package com.albkestrel.takvimi_per_shqiptaret

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.billing.BillingManager
import com.example.data.billing.BillingUiState
import com.example.data.billing.EntitlementStatus
import com.example.data.billing.SupporterPlan
import com.example.data.billing.SupporterPurchaseState
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.OnboardingColors
import com.example.ui.viewmodels.SupporterOnboardingViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Premium Onboarding and Subscription Screen for "Mbështet Takvimi".
 * Language: Albanian
 * Architecture: Server-authoritative Google Play Billing integration with Zero-Trust entitlement verification.
 */
@Composable
fun SupporterOnboardingScreen(
    onContinueClicked: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SupporterOnboardingViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val uiState by viewModel.uiState.collectAsState()
    val selectedProductId by viewModel.selectedProductId.collectAsState()

    val onDismiss = {
        onContinueClicked()
        viewModel.markOnboardingDismissed()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OnboardingColors.BackgroundGradient)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("supporter_onboarding_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar with Close / Skip actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("supporter_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Mbyll",
                        tint = OnboardingColors.TextLightGray
                    )
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("supporter_skip_button")
                ) {
                    Text(
                        text = stringResource(R.string.supporter_btn_skip),
                        color = AntiqueGold,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Header Container - Material 3 Expressive with Islamic Inspiration & Brand Identity
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OnboardingColors.GoldBorder, RoundedCornerShape(24.dp))
                    .testTag("supporter_header_container"),
                shape = RoundedCornerShape(24.dp),
                color = OnboardingColors.CardBackground
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Crescent & Heart Seal
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, AntiqueGold, CircleShape)
                            .background(Color(0xFF03191D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Titulli
                    Text(
                        text = stringResource(R.string.supporter_screen_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("supporter_screen_title")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Subtitle
                    Text(
                        text = stringResource(R.string.supporter_screen_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnboardingColors.TextLightGray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .testTag("supporter_screen_subtitle")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Description Container
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF134B54), RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF03191D)
                    ) {
                        Text(
                            text = stringResource(R.string.supporter_screen_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFECEFF1),
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(14.dp)
                                .testTag("supporter_screen_description")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // State-Specific Status Banners (Phase 4)
            SupporterStateBanner(uiState = uiState)

            Spacer(modifier = Modifier.height(14.dp))

            // Plans Section (Phase 2 & Phase 3)
            val plans = uiState.plans.ifEmpty { BillingManager.getDefaultPlans() }
            val monthlyPlan = plans.firstOrNull { it.productId == BillingManager.PRODUCT_MONTHLY || it.productId.contains("monthly") }
                ?: plans.getOrNull(0)
            val yearlyPlan = plans.firstOrNull { it.productId == BillingManager.PRODUCT_YEARLY || it.productId.contains("yearly") }
                ?: plans.getOrNull(1)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("supporter_plans_container"),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (monthlyPlan != null) {
                    val isSelected = selectedProductId == monthlyPlan.productId
                    PlanCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("supporter_monthly_card"),
                        plan = monthlyPlan,
                        badgeText = stringResource(R.string.supporter_plan_monthly_badge),
                        isSelected = isSelected,
                        onClick = { viewModel.selectProduct(monthlyPlan.productId) }
                    )
                }

                if (yearlyPlan != null) {
                    val isSelected = selectedProductId == yearlyPlan.productId
                    PlanCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("supporter_yearly_card"),
                        plan = yearlyPlan,
                        badgeText = stringResource(R.string.supporter_savings_yearly),
                        isSelected = isSelected,
                        onClick = { viewModel.selectProduct(yearlyPlan.productId) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Purchase / Action Buttons (Respects loading, pending, active states)
            val isButtonDisabled = uiState.isLoading ||
                    uiState.isRestoring ||
                    !uiState.hasPurchasableProducts ||
                    uiState.canonicalEntitlement.status == EntitlementStatus.ACTIVE_SUPPORTER ||
                    uiState.canonicalEntitlement.status == EntitlementStatus.PURCHASE_PENDING ||
                    uiState.canonicalEntitlement.status == EntitlementStatus.VERIFICATION_PENDING

            Button(
                onClick = {
                    if (activity != null) {
                        viewModel.launchPurchaseFlow(activity)
                    }
                },
                enabled = !isButtonDisabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("supporter_purchase_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AntiqueGold,
                    contentColor = Color(0xFF021B20),
                    disabledContainerColor = Color(0xFF37474F),
                    disabledContentColor = Color(0xFF90A4AE)
                )
            ) {
                if (uiState.isLoading && !uiState.isRestoring) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color(0xFF021B20),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Duke u ngarkuar...",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else if (!uiState.hasPurchasableProducts) {
                    Text(
                        text = "Google Play nuk është i disponueshëm",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.supporter_screen_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // If already active, show Manage Subscription button
            if (uiState.canonicalEntitlement.hasSupporterPrivileges) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { viewModel.openSubscriptionManagement(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("supporter_manage_support_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AntiqueGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold)
                ) {
                    Text(
                        text = stringResource(R.string.supporter_manage_support),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Restore Purchases Button (Phase 9)
            OutlinedButton(
                onClick = { viewModel.restorePurchases() },
                enabled = !uiState.isRestoring && !uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("supporter_restore_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF134B54)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold)
            ) {
                if (uiState.isRestoring) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = AntiqueGold,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.supporter_restore_in_progress),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.supporter_btn_restore_label),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Disclaimer on Google Play Processing
            Text(
                text = stringResource(R.string.supporter_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF78909C),
                textAlign = TextAlign.Center,
                lineHeight = 15.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * State banner rendering exact Phase 4 purchase states.
 */
@Composable
private fun SupporterStateBanner(uiState: BillingUiState) {
    val canonical = uiState.canonicalEntitlement

    when {
        // Active State
        canonical.status == EntitlementStatus.ACTIVE_SUPPORTER -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, AntiqueGold, RoundedCornerShape(14.dp))
                    .testTag("supporter_active_badge"),
                shape = RoundedCornerShape(14.dp),
                color = AntiqueGold.copy(alpha = 0.15f)
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = AntiqueGold,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.supporter_active_thanks),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.supporter_active_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnboardingColors.TextLightGray
                        )
                    }
                }
            }
        }

        // Cancelled but Active State
        canonical.status == EntitlementStatus.CANCELLED_BUT_ACTIVE -> {
            val formattedDate = formatTimestamp(canonical.expiryTimeMillis)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, Color(0xFFFFB74D), RoundedCornerShape(14.dp))
                    .testTag("supporter_cancelled_active_badge"),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF3E2723).copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFFFFB74D),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.supporter_cancelled_active_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.supporter_cancelled_active_desc, formattedDate),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFE082)
                        )
                    }
                }
            }
        }

        // Verification Pending State
        canonical.status == EntitlementStatus.VERIFICATION_PENDING -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFFFB74D), RoundedCornerShape(12.dp))
                    .testTag("supporter_verification_pending_badge"),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF3E2723).copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color(0xFFFFB74D),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.supporter_verification_pending_message),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFE082)
                    )
                }
            }
        }

        // Google Play Purchase Pending State
        canonical.status == EntitlementStatus.PURCHASE_PENDING -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFFFB74D), RoundedCornerShape(12.dp))
                    .testTag("supporter_pending_badge"),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF3E2723).copy(alpha = 0.5f)
            ) {
                Text(
                    text = stringResource(R.string.supporter_pending_payment_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFFE082),
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Expired State
        canonical.status == EntitlementStatus.EXPIRED_SUPPORTER -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF90A4AE), RoundedCornerShape(12.dp))
                    .testTag("supporter_expired_badge"),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF263238).copy(alpha = 0.5f)
            ) {
                Text(
                    text = stringResource(R.string.supporter_expired_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFECEFF1),
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Error / Verification Failed State
        uiState.errorMessage != null || canonical.status == EntitlementStatus.VERIFICATION_FAILED -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFEF5350), RoundedCornerShape(12.dp))
                    .testTag("supporter_failed_badge"),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF3E1F1F).copy(alpha = 0.5f)
            ) {
                Text(
                    text = uiState.errorMessage ?: stringResource(R.string.supporter_verification_failed_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFFCDD2),
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Informational status message
        uiState.statusMessage != null -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AntiqueGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .testTag("supporter_status_badge"),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF032227)
            ) {
                Text(
                    text = uiState.statusMessage ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = AntiqueGold,
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Plan selection card component.
 */
@Composable
private fun PlanCard(
    plan: SupporterPlan,
    badgeText: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) AntiqueGold else Color(0xFF134B54)
    val backgroundColor = if (isSelected) Color(0xFF072E34) else Color(0xFF031E23)

    Surface(
        modifier = modifier
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "${plan.title}, ${plan.price}${if (isSelected) ", e zgjedhur" else ""}"
            },
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Badge tag (e.g. "Kurseni ~16.3%" or "Më e preferuara")
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (plan.isRecommended) AntiqueGold else Color(0xFF0E505B)
                ) {
                    Text(
                        text = badgeText,
                        color = if (plan.isRecommended) Color(0xFF021B20) else Color(0xFFECEFF1),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(20.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Plan Title
            Text(
                text = plan.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) AntiqueGold else Color.White
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Price formatted
            Text(
                text = plan.price,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Description
            Text(
                text = plan.description,
                style = MaterialTheme.typography.bodySmall,
                color = OnboardingColors.TextLightGray,
                textAlign = TextAlign.Center,
                lineHeight = 14.sp,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Selection indicator circle
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) AntiqueGold else Color.Transparent)
                    .border(1.5.dp, if (isSelected) AntiqueGold else Color(0xFF78909C), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color(0xFF021B20),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private fun formatTimestamp(millis: Long?): String {
    if (millis == null || millis <= 0L) return "data e pacaktuar"
    return try {
        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale("sq", "AL"))
        sdf.format(Date(millis))
    } catch (_: Exception) {
        val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        sdf.format(Date(millis))
    }
}
