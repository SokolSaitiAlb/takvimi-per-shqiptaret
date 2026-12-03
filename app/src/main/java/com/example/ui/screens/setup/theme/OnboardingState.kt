package com.example.ui.screens.setup.theme

enum class GenderEnum(val displayName: String) {
    MALE("Male"),
    FEMALE("Female"),
    PREFER_NOT_TO_SAY("Prefer not to say");

    companion object {
        fun fromString(value: String): GenderEnum {
            return entries.find { it.displayName.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true) } ?: MALE
        }
    }
}

data class ThemeState(
    val primaryColorHex: String = "#E2C068",
    val secondaryColorHex: String = "#072E34",
    val selectedFont: String = "Montserrat",
    val is24HourFormat: Boolean = true,
    val navigationStyle: NavigationStyle = NavigationStyle.MINI_CIRCULAR_FLOATED,
    val selectedWallpaper: String = "Default Teal",
    val savedThemes: List<String> = emptyList()
)

data class UserProfileState(
    val name: String = "Sokol",
    val gender: String = GenderEnum.MALE.displayName,
    val ageRange: String = "25–34"
)

data class OnboardingUiState(
    val themeState: ThemeState = ThemeState(),
    val userProfileState: UserProfileState = UserProfileState(),
    val isSaved: Boolean = false
)

typealias SettingsUiState = OnboardingUiState
