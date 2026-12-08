package com.example.ui.components.cosmetics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.cosmetics.CosmeticItem
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticRarity
import com.example.data.models.cosmetics.UnlockSource

/**
 * Returns a procedural brush/gradient corresponding to a profile background asset key.
 */
fun getProfileBackgroundBrush(backgroundId: String?): Brush {
    return when (backgroundId) {
        "bg_default_classic", "bg_takvimi_classic" -> {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF021B20),
                    Color(0xFF062C33),
                    Color(0xFF0B463E)
                )
            )
        }
        "bg_mosque_silhouette" -> {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF1E0F2E),
                    Color(0xFF2C1645),
                    Color(0xFF0D3B2E)
                )
            )
        }
        "bg_dhikr_serenity" -> {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF063327),
                    Color(0xFF0A4F3D),
                    Color(0xFF0F2E2B)
                )
            )
        }
        else -> {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF021B20),
                    Color(0xFF093937)
                )
            )
        }
    }
}

/**
 * Canonical Application-Wide Profile Background Composable for Takvimi.
 *
 * Implements the Single Profile Background Rendering Principle:
 * Visualizes background gradients, twilight silhouettes, Albanian heritage tones, and scrim layers.
 * Seamlessly handles:
 *  - Unbacked / default fallback (backgroundId is null, blank, or "none")
 *  - Canonical backgrounds from CosmeticCatalog (e.g. bg_default_classic, bg_mosque_silhouette)
 *  - Architectural mosque horizon silhouettes with dome arches and minarets
 *  - Controlled accessibility scrims (protecting contrast for text, buttons, and avatars)
 *  - Deterministic rendering and testTags
 */
@Composable
fun TakvimiProfileBackground(
    modifier: Modifier = Modifier,
    backgroundId: String? = null,
    scrimAlpha: Float = 0.35f,
    showPattern: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.ui.graphics.RectangleShape,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val backgroundBrush = getProfileBackgroundBrush(backgroundId)
    val testId = backgroundId?.ifBlank { "default" } ?: "default"

    Box(
        modifier = modifier
            .testTag("takvimi_profile_background_$testId")
            .clip(shape)
            .background(backgroundBrush)
    ) {
        // Architectural mosque silhouette horizon overlay for "bg_mosque_silhouette"
        if (showPattern && backgroundId == "bg_mosque_silhouette") {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .align(Alignment.BottomCenter)
            ) {
                val w = size.width
                val h = size.height
                val path = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.65f)
                    // Dome arch 1
                    cubicTo(w * 0.15f, h * 0.65f, w * 0.2f, h * 0.32f, w * 0.3f, h * 0.32f)
                    cubicTo(w * 0.4f, h * 0.32f, w * 0.45f, h * 0.65f, w * 0.6f, h * 0.65f)
                    // Minaret spike
                    lineTo(w * 0.65f, h * 0.12f)
                    lineTo(w * 0.67f, h * 0.65f)
                    // Dome arch 2
                    cubicTo(w * 0.75f, h * 0.65f, w * 0.8f, h * 0.42f, w * 0.88f, h * 0.42f)
                    cubicTo(w * 0.95f, h * 0.42f, w * 0.98f, h * 0.65f, w, h * 0.65f)
                    lineTo(w, h)
                    close()
                }
                drawPath(path, color = Color(0xFF041215).copy(alpha = 0.45f))
            }
        }

        // Accessibility Scrim layer ensuring WCAG contrast for all foreground content
        if (scrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF021B20).copy(alpha = scrimAlpha))
            )
        }

        // Foreground Content
        content()
    }
}

/**
 * Live composite banner showing the equipped profile background, avatar frame, and user title.
 */
@Composable
fun ProfileLivePreviewBanner(
    backgroundId: String?,
    frameId: String?,
    displayName: String = "Përdorues i Takvimit",
    avatarUrl: String = "",
    badgeLabel: String = "Besimtar i Përkushtuar",
    modifier: Modifier = Modifier
) {
    val goldColor = Color(0xFFE2C068)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_live_preview_banner"),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        TakvimiProfileBackground(
            backgroundId = backgroundId,
            scrimAlpha = 0.25f,
            showPattern = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TakvimiAvatar(
                    frameId = frameId,
                    displayName = displayName,
                    avatarUrl = avatarUrl,
                    size = 68.dp,
                    modifier = Modifier.testTag("profile_preview_avatar")
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName.ifBlank { "Besimtar" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = goldColor.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = goldColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Pamja e drejtpërdrejtë e profilit",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

/**
 * Reusable card representing an individual Profile Background in the cosmetic catalog.
 */
@Composable
fun ProfileBackgroundCard(
    item: CosmeticItem,
    ownershipState: CosmeticOwnershipState,
    onEquip: () -> Unit,
    onUnequip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val goldColor = Color(0xFFE2C068)
    val isEquipped = ownershipState == CosmeticOwnershipState.EQUIPPED
    val isOwned = ownershipState == CosmeticOwnershipState.OWNED || isEquipped
    val isLocked = ownershipState == CosmeticOwnershipState.LOCKED

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_background_card_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isEquipped) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (isEquipped) {
            androidx.compose.foundation.BorderStroke(2.dp, goldColor)
        } else {
            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top: Rarity & Status Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rarity Tag
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (item.rarity) {
                        CosmeticRarity.COMMON -> Color(0xFF455A64).copy(alpha = 0.25f)
                        CosmeticRarity.RARE -> Color(0xFF0288D1).copy(alpha = 0.25f)
                        CosmeticRarity.EPIC -> Color(0xFF7B1FA2).copy(alpha = 0.25f)
                        CosmeticRarity.LEGENDARY -> Color(0xFFFF8F00).copy(alpha = 0.25f)
                    }
                ) {
                    Text(
                        text = when (item.rarity) {
                            CosmeticRarity.COMMON -> "E Zakonshme"
                            CosmeticRarity.RARE -> "E Rrallë"
                            CosmeticRarity.EPIC -> "Epike"
                            CosmeticRarity.LEGENDARY -> "Legjendare"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = when (item.rarity) {
                            CosmeticRarity.COMMON -> MaterialTheme.colorScheme.onSurfaceVariant
                            CosmeticRarity.RARE -> Color(0xFF0288D1)
                            CosmeticRarity.EPIC -> Color(0xFFBA68C8)
                            CosmeticRarity.LEGENDARY -> Color(0xFFFFB300)
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Unlock Source badge
                val sourceLabel = when (item.unlockSource) {
                    UnlockSource.DEFAULT -> "Fillestare"
                    UnlockSource.ACHIEVEMENT -> "Arritje"
                    UnlockSource.SEASONAL -> "Sezonale"
                    UnlockSource.COMMUNITY -> "Komuniteti"
                    UnlockSource.SUPPORTER -> "Mbështetës"
                    UnlockSource.ADMIN -> "Speciale"
                }
                Text(
                    text = sourceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Center: Background Swatch Preview
            TakvimiProfileBackground(
                backgroundId = item.id,
                scrimAlpha = 0.2f,
                showPattern = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Title & Description
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = 36.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Action / Status Button
            when {
                isEquipped -> {
                    OutlinedButton(
                        onClick = onUnequip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("unequip_button_${item.id}"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Equipped",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Veshur • Hiq", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                isOwned -> {
                    Button(
                        onClick = onEquip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("equip_button_${item.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Përdor", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                isLocked -> {
                    val lockedReason = if (item.unlockSource == UnlockSource.ACHIEVEMENT) {
                        com.example.data.models.achievements.AchievementRewardResolver.getAchievementForCosmetic(item.id)?.title?.let { "Arritje: $it" } ?: "Zhbllokohet me arritje"
                    } else if (item.unlockSource == UnlockSource.SUPPORTER) {
                        "Për mbështetësit"
                    } else {
                        "Zhbllokohet më vonë"
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("locked_button_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Locked",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = lockedReason,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
