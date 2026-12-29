package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.LocationSettings
import com.example.engine.PrayerCalculationProfile
import com.example.engine.profiles.KosovoRegionalProfileResolver

/**
 * Phase 3.25 — read-only transparency section describing the ACTUAL runtime calculation
 * methodology. Every value is sourced from the active runtime configuration (method name,
 * persisted Asr/high-lat, canonical location settings, engine profile factory). No parameter
 * is hardcoded, no preference is mutated, and no unverified source is presented as official.
 */
@Composable
fun PrayerMethodologyTransparencySection(
    method: String,
    asrMadhab: String,
    highLatitudeRule: String,
    locationSettings: LocationSettings,
    modifier: Modifier = Modifier
) {
    val profile = remember(method) { PrayerCalculationProfile.fromSettingsName(method) }
    val kosovoProfile = remember(locationSettings) {
        KosovoRegionalProfileResolver.resolve(
            countryCode = locationSettings.country,
            locality = locationSettings.locality ?: locationSettings.city,
            municipality = locationSettings.municipality,
            profileId = locationSettings.selectedProfileId,
            latitude = locationSettings.latitude,
            longitude = locationSettings.longitude
        )
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.methodology_sources_and_methodology_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("methodology_overall_title")
        )
        SectionHeading(stringResource(R.string.methodology_astronomical_section_title))


        // 1. Active configuration
        Card(
            modifier = Modifier.fillMaxWidth().testTag("methodology_active_config_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    stringResource(R.string.methodology_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.methodology_active_method), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(method, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.testTag("methodology_active_method_value"))
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.methodology_active_profile), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        kosovoProfile?.displayNameSq ?: stringResource(R.string.methodology_profile_astronomical),
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("methodology_active_profile_value")
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.methodology_verification_status), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (kosovoProfile != null) stringResource(R.string.methodology_status_approximation)
                        else stringResource(R.string.methodology_status_unverified),
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.testTag("methodology_verification_status_value")
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.methodology_approximation_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("methodology_approximation_disclaimer")
                )
            }
        }

        // 2. Astronomical parameters (actual active values)
        Card(
            modifier = Modifier.fillMaxWidth().testTag("methodology_params_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(stringResource(R.string.methodology_params_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                ParamRow(stringResource(R.string.methodology_param_fajr), "${profile.fajrAngle}°", Modifier.testTag("methodology_param_fajr_value"), stringResource(R.string.methodology_param_fajr_explain))
                ParamRow(stringResource(R.string.methodology_param_isha), "${profile.ishaAngle}°", Modifier.testTag("methodology_param_isha_value"), stringResource(R.string.methodology_param_isha_explain))
                ParamRow(stringResource(R.string.methodology_param_asr), asrMadhab, Modifier.testTag("methodology_param_asr_value"), stringResource(R.string.methodology_param_asr_explain))
                ParamRow(stringResource(R.string.methodology_param_highlat), highLatitudeRule, Modifier.testTag("methodology_param_highlat_value"), stringResource(R.string.methodology_param_highlat_explain))
                ParamRow(stringResource(R.string.methodology_param_imsak), stringResource(R.string.methodology_param_imsak_value), Modifier.testTag("methodology_param_imsak_value"), stringResource(R.string.methodology_param_imsak_explain))
                ParamRow(stringResource(R.string.methodology_param_temkin), stringResource(R.string.methodology_param_temkin_value), Modifier.testTag("methodology_param_temkin_value"), stringResource(R.string.methodology_param_temkin_explain))
                ParamRow(stringResource(R.string.methodology_param_cityoffset), stringResource(R.string.methodology_param_cityoffset_value), Modifier.testTag("methodology_param_cityoffset_value"), stringResource(R.string.methodology_param_cityoffset_explain))
            }
        }

        // 3. Individual prayer explanations
        Card(
            modifier = Modifier.fillMaxWidth().testTag("methodology_prayers_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(stringResource(R.string.methodology_prayers_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                PrayerExplain(stringResource(R.string.prayer_imsak), stringResource(R.string.explain_imsak))
                PrayerExplain(stringResource(R.string.prayer_fajr), stringResource(R.string.explain_fajr))
                PrayerExplain(stringResource(R.string.prayer_sunrise), stringResource(R.string.explain_sunrise))
                PrayerExplain(stringResource(R.string.prayer_dhuhr), stringResource(R.string.explain_dhuhr))
                PrayerExplain(stringResource(R.string.prayer_asr), stringResource(R.string.explain_asr))
                PrayerExplain(stringResource(R.string.prayer_maghrib), stringResource(R.string.explain_maghrib))
                PrayerExplain(stringResource(R.string.prayer_isha), stringResource(R.string.explain_isha))
            }
        }

        // 4. Location & time
        Card(
            modifier = Modifier.fillMaxWidth().testTag("methodology_location_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(stringResource(R.string.methodology_location_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.methodology_location_mode), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (locationSettings.isLiveLocation) stringResource(R.string.methodology_location_mode_auto) else stringResource(R.string.methodology_location_mode_manual), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.testTag("methodology_location_mode_value"))
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.methodology_location_place), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${locationSettings.country.uppercase()} • ${locationSettings.city.replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.testTag("methodology_location_place_value"))
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.methodology_location_coords), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${String.format("%.4f", locationSettings.latitude)}, ${String.format("%.4f", locationSettings.longitude)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.testTag("methodology_location_coords_value"))
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.methodology_location_timezone), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(locationSettings.timezone, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.testTag("methodology_location_timezone_value"))
                }
            }
        }

        // 5. Source & provenance
        Card(
            modifier = Modifier.fillMaxWidth().testTag("methodology_sources_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(stringResource(R.string.methodology_sources_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.methodology_source_adhan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("methodology_source_adhan"))
                Text(stringResource(R.string.methodology_source_bik), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("methodology_source_bik"))
                Text(stringResource(R.string.methodology_source_namazvakti), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("methodology_source_namazvakti"))
                Text(stringResource(R.string.methodology_source_timezone), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("methodology_source_timezone"))
            }
        }

        // KMSH is an approved source, but its live API integration is not yet present in this build.
        SectionHeading(stringResource(R.string.methodology_kmsh_section_title))
        Card(
            modifier = Modifier.fillMaxWidth().testTag("methodology_kmsh_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    stringResource(R.string.methodology_kmsh_status_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.methodology_kmsh_status_pending),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.testTag("methodology_kmsh_status")
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.methodology_kmsh_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                ParamRow(
                    stringResource(R.string.methodology_kmsh_city_label),
                    locationSettings.locality ?: locationSettings.city,
                    explain = stringResource(R.string.methodology_kmsh_city_explain)
                )
                ParamRow(
                    stringResource(R.string.methodology_kmsh_sync_label),
                    stringResource(R.string.methodology_kmsh_sync_unavailable),
                    explain = stringResource(R.string.methodology_kmsh_sync_explain)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.methodology_kmsh_architecture_title),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    stringResource(R.string.methodology_kmsh_architecture_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
    )
}

@Composable
private fun ParamRow(label: String, value: String, modifier: Modifier = Modifier, explain: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = modifier)
        }
        Text(explain, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PrayerExplain(name: String, explain: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        Text(explain, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}