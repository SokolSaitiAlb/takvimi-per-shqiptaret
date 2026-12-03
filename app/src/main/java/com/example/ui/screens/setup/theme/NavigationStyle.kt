package com.example.ui.screens.setup.theme

enum class NavigationStyle(
    val id: String,
    val displayName: String,
    val isFloated: Boolean,
    val isCircular: Boolean,
    val isGlass: Boolean,
    val isMini: Boolean,
    val showLabels: Boolean
) {
    MINI_CIRCULAR_FLOATED(
        id = "mini_circular_floated",
        displayName = "Mini Circular Floated",
        isFloated = true,
        isCircular = true,
        isGlass = false,
        isMini = true,
        showLabels = true
    ),
    CIRCULAR_FLOATED(
        id = "circular_floated",
        displayName = "Circular Floated",
        isFloated = true,
        isCircular = true,
        isGlass = false,
        isMini = false,
        showLabels = true
    ),
    FLOATED(
        id = "floated",
        displayName = "Floated",
        isFloated = true,
        isCircular = false,
        isGlass = false,
        isMini = false,
        showLabels = true
    ),
    NO_LABEL(
        id = "no_label",
        displayName = "No Label",
        isFloated = true,
        isCircular = true,
        isGlass = false,
        isMini = false,
        showLabels = false
    ),
    DEFAULT(
        id = "default",
        displayName = "Default",
        isFloated = false,
        isCircular = false,
        isGlass = false,
        isMini = false,
        showLabels = true
    ),
    MINI_CIRCULAR_FLOATED_GLASS(
        id = "mini_circular_floated_glass",
        displayName = "Mini Circular Floated Glass",
        isFloated = true,
        isCircular = true,
        isGlass = true,
        isMini = true,
        showLabels = true
    ),
    CIRCULAR_FLOATED_GLASS(
        id = "circular_floated_glass",
        displayName = "Circular Floated Glass",
        isFloated = true,
        isCircular = true,
        isGlass = true,
        isMini = false,
        showLabels = true
    ),
    FLOATED_GLASS(
        id = "floated_glass",
        displayName = "Floated Glass",
        isFloated = true,
        isCircular = false,
        isGlass = true,
        isMini = false,
        showLabels = true
    );

    companion object {
        fun fromId(id: String): NavigationStyle {
            return entries.find { it.id == id } ?: MINI_CIRCULAR_FLOATED
        }
    }
}
