package com.example.ui.components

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.billing.BillingUiState
import com.example.data.billing.PurchaseStatus
import com.example.data.billing.SupporterProductInfo
import com.example.data.billing.isPurchasable
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.ForestGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportBottomSheet(
    uiState: BillingUiState,
    onDismiss: () -> Unit,
    onPurchaseClicked: (Activity, SupporterProductInfo) -> Unit,
    onManageSubscriptionClicked: () -> Unit,
    modifier: Modifier = Modifier,
    onRestoreClicked: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var selectedProduct by remember(uiState.products) {
        mutableStateOf(uiState.products.getOrNull(1) ?: uiState.products.firstOrNull())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag("support_sheet"),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Black.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AntiqueGold.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "💸", fontSize = 18.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Mbështet Takvimi",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_support_sheet_button")
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Mbyll")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Bëhu pjesë e zhvillimit dhe mirëmbajtjes së aplikacionit 'Takvimi për Shqiptarët'. Abonimi juaj siguron përditësime të vazhdueshme dhe shërbim pa reklama.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Supporter entitlement badge if active
            when (uiState.canonicalEntitlement.status) {
                com.example.data.billing.EntitlementStatus.ACTIVE_SUPPORTER -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("supporter_active_badge_card"),
                        colors = CardDefaults.cardColors(
                            containerColor = AntiqueGold.copy(alpha = 0.15f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AntiqueGold)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ju jeni Mbështetës Dixhital! 🌟",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Faleminderit për kontributin tuaj në mirëmbajtjen e Takvimit.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
                com.example.data.billing.EntitlementStatus.CANCELLED_BUT_ACTIVE -> {
                    val expiryDate = uiState.canonicalEntitlement.expiryTimeMillis?.let {
                        try {
                            java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date(it))
                        } catch (_: Exception) { "" }
                    } ?: ""
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("supporter_cancelled_active_badge_card"),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFFFF3E0)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFFFB74D))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Abonimi i Anuluar (Aktiv)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE65100)
                            )
                            Text(
                                text = if (expiryDate.isNotEmpty()) "Mbështetja mbetet aktive deri më $expiryDate." else "Mbështetja mbetet aktive deri në fund të ciklit aktual.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
                com.example.data.billing.EntitlementStatus.PURCHASE_PENDING,
                com.example.data.billing.EntitlementStatus.VERIFICATION_PENDING -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("supporter_pending_card"),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Pagesa është në pritje të konfirmimit nga Google Play.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
                else -> {}
            }

            if (uiState.statusMessage != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("supporter_status_msg_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = DeepEmerald.copy(alpha = 0.1f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = uiState.statusMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                        color = DeepEmerald,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Products section
            Text(
                text = "Zgjidhni Plani e Abonimit:",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )

            if (uiState.products.isNotEmpty()) {
                uiState.products.forEachIndexed { index, product ->
                    val isSelected = selectedProduct?.productId == product.productId
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) DeepEmerald else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedProduct = product }
                            .testTag("support_plan_card_${index + 1}"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) DeepEmerald.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = product.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = product.formattedPrice,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepEmerald
                                )
                                Text(
                                    text = if (product.billingPeriod == "P1Y") "/ vit" else "/ muaj",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                // Offline / Unavailable fallback state
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Abonimet e Google Play (Nuk janë të disponueshme):",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Abonimet kërkojnë lidhje me Google Play Store. Çmimet: $1.99/muaj ose $19.99/vit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action button
            if (activity != null && selectedProduct != null) {
                val canPurchase = uiState.hasPurchasableProducts && (selectedProduct?.isPurchasable == true)
                Button(
                    onClick = {
                        if (canPurchase) {
                            selectedProduct?.let { onPurchaseClicked(activity, it) }
                        }
                    },
                    enabled = canPurchase,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("purchase_plan_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepEmerald
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (canPurchase) {
                            "Abonohu me Google Play (${selectedProduct?.formattedPrice ?: ""})"
                        } else {
                            "Google Play nuk është i disponueshëm"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }

            if (uiState.canonicalEntitlement.hasSupporterPrivileges) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onManageSubscriptionClicked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("manage_subscription_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "Menaxho Abonimin në Google Play")
                }
            }

            if (onRestoreClicked != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRestoreClicked,
                    enabled = !uiState.isRestoring,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("restore_subscription_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (uiState.isRestoring) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = DeepEmerald,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(text = "Rikthe Mbështetjen")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Google Play Subscription Policy Disclosures
            Text(
                text = "Pagesa rinovohet automatikisht derisa ta anuloni. Mund ta anuloni ose menaxhoni abonimin tuaj në çdo kohë përmes cilësimeve të llogarisë në Google Play.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}
