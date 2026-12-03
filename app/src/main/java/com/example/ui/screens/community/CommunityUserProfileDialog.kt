package com.example.ui.screens.community

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.community.CommunityUser
import com.example.ui.components.cosmetics.TakvimiAvatar
import com.example.ui.components.cosmetics.TakvimiProfileBackground
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CommunityUserProfileDialog(
    user: CommunityUser,
    currentUser: CommunityUser?,
    onDismiss: () -> Unit,
    onBlockUser: (String) -> Unit,
    onReportUser: (String) -> Unit,
    onUpdateDisplayName: (String) -> Unit
) {
    val isSelf = currentUser != null && (currentUser.uid == user.uid || user.uid == "local_anonymous_user")
    var isEditingName by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf(user.displayName) }

    val primaryGreen = Color(0xFF1B5E20)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            TakvimiProfileBackground(
                backgroundId = user.activeProfileBackgroundId,
                scrimAlpha = 0.3f,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dialog_profile_background_header")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TakvimiAvatar(
                        frameId = user.activeAvatarFrameId,
                        displayName = user.displayName,
                        avatarUrl = user.avatarUrl,
                        size = 54.dp,
                        modifier = Modifier.testTag("dialog_user_avatar")
                    )
                    Column {
                        Text(
                            text = if (isSelf && isEditingName) "Ndrysho Emrin" else user.displayName.ifBlank { "Besimtar" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (isSelf) "Profili Juaj" else "Anëtar i Komunitetit",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isEditingName) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Emri i shfaqur") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Statusi:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Aktiv ✓", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = primaryGreen)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Anëtar që nga:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val dateStr = SimpleDateFormat("MMMM yyyy", Locale("sq", "AL")).format(Date(if (user.createdAt > 0) user.createdAt else System.currentTimeMillis()))
                                Text(dateStr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (!isSelf) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onReportUser(user.uid)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Raporto", fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    onDismiss()
                                    onBlockUser(user.uid)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Blloko", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isSelf) {
                if (isEditingName) {
                    Button(
                        onClick = {
                            if (nameInput.isNotBlank()) {
                                onUpdateDisplayName(nameInput.trim())
                                isEditingName = false
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primaryGreen)
                    ) {
                        Text("Ruaj")
                    }
                } else {
                    OutlinedButton(
                        onClick = { isEditingName = true }
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ndrysho Emrin")
                    }
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Mbyll")
                }
            }
        },
        dismissButton = {
            if (isEditingName) {
                TextButton(onClick = { isEditingName = false }) {
                    Text("Anulo")
                }
            }
        }
    )
}
