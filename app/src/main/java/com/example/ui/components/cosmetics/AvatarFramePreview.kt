package com.example.ui.components.cosmetics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.models.cosmetics.CosmeticCatalog
import com.example.data.models.cosmetics.CosmeticItem
import com.example.data.models.cosmetics.CosmeticOwnershipState
import com.example.data.models.cosmetics.CosmeticRarity
import com.example.data.models.cosmetics.UnlockSource

/**
 * Canonical Application-Wide Avatar Composable for Takvimi.
 *
 * Implements the Single Avatar Rendering Principle:
 * Visualizes user avatar photo or initial, composited with any equipped procedural/vector avatar frame.
 * Seamlessly handles:
 *  - Custom avatar image (avatarUrl via Coil)
 *  - Deterministic name initials or placeholder fallback
 *  - Unframed avatars (frameId is null, blank, or "none")
 *  - Canonical avatar frames from CosmeticCatalog (e.g. frame_crescent_gold, frame_classic)
 *  - Robust accessibility semantics and testTags
 */
@Composable
fun TakvimiAvatar(
    modifier: Modifier = Modifier,
    frameId: String? = null,
    displayName: String = "Besimtar",
    avatarUrl: String = "",
    size: Dp = 48.dp,
    contentColor: Color = Color.White,
    fallbackBackgroundColor: Color = Color(0xFF062C33)
) {
    val goldColor = Color(0xFFE2C068)
    val hasFrame = !frameId.isNullOrBlank() && frameId != "none" && frameId != "frame_none"
    val frameItem = if (hasFrame) frameId?.let { CosmeticCatalog.getItemById(it) } else null
    val frameName = frameItem?.name ?: if (hasFrame) "Kornizë Speciale" else "Pa kornizë"

    val accessibilityDesc = "Profili i ${displayName.ifBlank { "Besimtar" }}, $frameName"

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = accessibilityDesc }
            .testTag("avatar_with_frame_${frameId ?: "none"}")
            .testTag("takvimi_avatar"),
        contentAlignment = Alignment.Center
    ) {
        // 1. Outer Frame Glow / Halo (for ornate frames like crescent gold)
        if (frameId == "frame_crescent_gold") {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(goldColor.copy(alpha = 0.35f), Color.Transparent),
                        center = center,
                        radius = size.toPx() / 2f
                    )
                )
            }
        }

        // 2. Base Avatar Circle
        val avatarInnerSize = if (hasFrame) size * 0.82f else size
        Box(
            modifier = Modifier
                .size(avatarInnerSize)
                .clip(CircleShape)
                .background(fallbackBackgroundColor)
                .border(
                    width = if (hasFrame) 1.dp else 1.5.dp,
                    color = if (hasFrame) Color.White.copy(alpha = 0.15f) else goldColor.copy(alpha = 0.4f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (avatarUrl.isNotBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            } else {
                val initial = displayName.trim().take(1).uppercase().ifBlank { "B" }
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    fontSize = (avatarInnerSize.value * 0.44f).sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // 3. Frame Overlay Ring & Ornaments
        if (hasFrame) {
            when (frameId) {
                "frame_default_none", "frame_classic" -> {
                    // Classic minimal border ring
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = goldColor.copy(alpha = 0.6f),
                            radius = (size.toPx() / 2f) - 2.dp.toPx(),
                            style = Stroke(width = (size.value * 0.035f).coerceAtLeast(1.5f).dp.toPx())
                        )
                    }
                }
                "frame_crescent_gold" -> {
                    // Ornate gold double-ring with crescent accent
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = (size.value * 0.045f).coerceAtLeast(2f).dp.toPx()
                        val radius = (size.toPx() / 2f) - (strokeWidth / 2f) - 1.dp.toPx()
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color(0xFFFFD700),
                                    Color(0xFFE2C068),
                                    Color(0xFFB8860B),
                                    Color(0xFFFFD700)
                                )
                            ),
                            radius = radius,
                            style = Stroke(width = strokeWidth)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.6f),
                            radius = (radius - strokeWidth).coerceAtLeast(1f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    // Top-right mini crescent badge icon
                    val ornamentSize = (size * 0.30f).coerceAtLeast(14.dp)
                    Box(
                        modifier = Modifier
                            .size(ornamentSize)
                            .align(Alignment.TopEnd)
                            .offset(x = 1.dp, y = (-1).dp)
                            .clip(CircleShape)
                            .background(goldColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFF021B20),
                            modifier = Modifier.size(ornamentSize * 0.65f)
                        )
                    }
                }
                "frame_emerald_crescent" -> {
                    // Epic Emerald & Gold gradient ring
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = (size.value * 0.05f).coerceAtLeast(2.5f).dp.toPx()
                        val radius = (size.toPx() / 2f) - (strokeWidth / 2f) - 1.dp.toPx()
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color(0xFF00E676),
                                    Color(0xFFE2C068),
                                    Color(0xFF00B0FF),
                                    Color(0xFF00E676)
                                )
                            ),
                            radius = radius,
                            style = Stroke(width = strokeWidth)
                        )
                    }
                }
                "frame_dhikr_silver" -> {
                    // Platinum Silver ring with soft luster
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = (size.value * 0.045f).coerceAtLeast(2f).dp.toPx()
                        val radius = (size.toPx() / 2f) - (strokeWidth / 2f) - 1.dp.toPx()
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color(0xFFCFD8DC),
                                    Color(0xFFECEFF1),
                                    Color(0xFF90A4AE),
                                    Color(0xFFECEFF1)
                                )
                            ),
                            radius = radius,
                            style = Stroke(width = strokeWidth)
                        )
                    }
                }
                "frame_community_participant" -> {
                    // Community Teal & Coral ring
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = (size.value * 0.045f).coerceAtLeast(2f).dp.toPx()
                        val radius = (size.toPx() / 2f) - (strokeWidth / 2f) - 1.dp.toPx()
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color(0xFF26A69A),
                                    Color(0xFFFF7043),
                                    Color(0xFF26A69A)
                                )
                            ),
                            radius = radius,
                            style = Stroke(width = strokeWidth)
                        )
                    }
                }
                else -> {
                    // Fallback procedural frame for other/custom catalog items
                    val ringColor = when (frameItem?.rarity) {
                        CosmeticRarity.EPIC -> Color(0xFFBA68C8)
                        CosmeticRarity.LEGENDARY -> Color(0xFFFFB300)
                        CosmeticRarity.RARE -> Color(0xFF0288D1)
                        else -> goldColor.copy(alpha = 0.75f)
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = ringColor,
                            radius = (size.toPx() / 2f) - 2.dp.toPx(),
                            style = Stroke(width = (size.value * 0.04f).coerceAtLeast(2f).dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

/**
 * Backward-compatible alias for TakvimiAvatar.
 */
@Composable
fun AvatarWithFrame(
    frameId: String?,
    displayName: String = "Besimtar",
    avatarUrl: String = "",
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    contentColor: Color = Color.White
) {
    TakvimiAvatar(
        modifier = modifier,
        frameId = frameId,
        displayName = displayName,
        avatarUrl = avatarUrl,
        size = size,
        contentColor = contentColor
    )
}

/**
 * Reusable card representing an individual Avatar Frame in the cosmetic catalog.
 */
@Composable
fun AvatarFrameCard(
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
            .testTag("avatar_frame_card_${item.id}"),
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

            // Center: Live Frame Preview
            AvatarWithFrame(
                frameId = item.id,
                displayName = "Takvimi",
                size = 72.dp
            )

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
