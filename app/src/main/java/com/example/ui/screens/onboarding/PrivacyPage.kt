package com.example.ui.screens.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ColorFilter
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.OnboardingColors

@Composable
fun PrivacyPage(
    selectedLanguage: String,
    onCompleteClicked: () -> Unit,
    onPrivacyPolicyClicked: () -> Unit = {}
) {
    val context = LocalContext.current
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.onboarding_kaaba_doors_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
        // Main Arch Framed Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 120.dp, topEnd = 120.dp, bottomStart = 24.dp, bottomEnd = 24.dp))
                .border(
                    width = 1.dp,
                    color = OnboardingColors.GoldBorder,
                    shape = RoundedCornerShape(topStart = 120.dp, topEnd = 120.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                )
                .background(OnboardingColors.CardBackground)
                .padding(20.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Circle Icon
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, OnboardingColors.GoldBorder, CircleShape)
                        .background(Color(0xFF03191D)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_praying_silhouette),
                        contentDescription = "Mosque Icon",
                        colorFilter = ColorFilter.tint(OnboardingColors.PrimaryGold),
                        modifier = Modifier.size(44.dp)
                    )
                }

                // Title
                Text(
                    text = if (selectedLanguage.startsWith("Shqip")) "Privatësia Juaj është Me Rëndësi" else "Your Privacy Matters",
                    color = OnboardingColors.TextGold,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                // Subtitle Card Banner
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF134B54), RoundedCornerShape(10.dp)),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF03191D)
                ) {
                    Text(
                        text = if (selectedLanguage.startsWith("Shqip")) "Asnjë reklamë, pop-up apo video reklama. Asnjëherë." else "Zero banners, pop-ups, or video ads. Ever.",
                        color = OnboardingColors.TextLightGray,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)
                    )
                }

                // Card 1: No Data Sharing
                PrivacyFeatureCard(
                    title = if (selectedLanguage.startsWith("Shqip")) "Pa shpërndarje të dhënash" else "No Data Sharing",
                    description = if (selectedLanguage.startsWith("Shqip")) {
                        "Udhëtimi juaj shpirtëror është vetëm i juaji. Ne nuk shesim të dhëna."
                    } else {
                        "Your spiritual journey is yours alone. We don't sell data."
                    },
                    testTag = "privacy_card_1"
                )

                // Card 2: Local Data Storage
                PrivacyFeatureCard(
                    title = if (selectedLanguage.startsWith("Shqip")) "Ruajtja lokale e të dhënave" else "Local Data Storage",
                    description = if (selectedLanguage.startsWith("Shqip")) {
                        "Të dhënat tuaja ruhen lokalisht në pajisjen tuaj. Ruajtjet në cloud përjashtojnë lokacionin tuaj të saktë."
                    } else {
                        "Personal data is stored locally on your device unless you choose to back it up. For your privacy, cloud backups exclude sensitive details like your exact location."
                    },
                    testTag = "privacy_card_2"
                )

                // Card 3: Optional Backup & Restore
                PrivacyFeatureCard(
                    title = if (selectedLanguage.startsWith("Shqip")) "Backup & Rikthim Opsional" else "Optional Backup & Restore",
                    description = if (selectedLanguage.startsWith("Shqip")) {
                        "Ruani me siguri cilësimet tuaja duke u kyçur në cloud backup. Riktheni të dhënat në çdo pajisje lehtësisht."
                    } else {
                        "Securely preserve your settings and progress by opting into cloud backup. Seamlessly restore your data across all your devices with a private login. Your information is never shared."
                    },
                    testTag = "privacy_card_3"
                )

                // Declaration on the source of prayer times
                PrivacyFeatureCard(
                    title = stringResource(R.string.prayer_time_source_declaration_title),
                    description = stringResource(R.string.prayer_time_source_declaration_body),
                    testTag = "prayer_time_source_declaration_card"
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bottom Footer Link & Action Button
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (selectedLanguage.startsWith("Shqip")) "Lexoni Politikën e Plotë të Privatësisë." else "Read Full Privacy Policy.",
                color = OnboardingColors.TextGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable {
                    val url = "https://github.com/SokolSaitiAlb/takvimi-per-shqiptaret/blob/main/PRIVACY_POLICY.md"
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    } catch (e: ActivityNotFoundException) {
                        Toast.makeText(context, "No browser available", Toast.LENGTH_SHORT).show()
                    }
                }
            )

            Button(
                onClick = onCompleteClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("lets_personalize_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnboardingColors.PrimaryGold,
                    contentColor = Color(0xFF021B20)
                )
            ) {
                Text(
                    text = if (selectedLanguage.startsWith("Shqip")) "Fillo Përshtatjen" else "Let's Personalize",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

}
@Composable
private fun PrivacyFeatureCard(
    title: String,
    description: String,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, OnboardingColors.GoldBorder, RoundedCornerShape(12.dp))
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF03191D)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Checkmark",
                tint = OnboardingColors.CheckmarkGreen,
                modifier = Modifier
                    .size(20.dp)
                    .padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = OnboardingColors.TextGold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = description,
                    color = OnboardingColors.TextLightGray,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
    }

