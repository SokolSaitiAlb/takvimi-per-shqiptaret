package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Use a navigation rail on expanded layouts while retaining bottom navigation on phones.
 * Android's fontScale is respected because labels use sp through Material typography.
 */
internal fun shouldUseNavigationRail(screenWidthDp: Int): Boolean = screenWidthDp >= 600

@Composable
fun DynamicNavigationRail(
    tabs: List<NavTabItem>,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier
            .fillMaxHeight()
            .width(88.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        tabs.forEach { tab ->
            NavigationRailItem(
                selected = tab.isSelected,
                onClick = tab.onClick,
                icon = {
                    androidx.compose.material3.Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label
                    )
                },
                label = { Text(tab.label, maxLines = 1) },
                alwaysShowLabel = true,
                modifier = Modifier.semantics {
                    contentDescription = tab.label
                    role = Role.Tab
                }
            )
        }
    }
}
