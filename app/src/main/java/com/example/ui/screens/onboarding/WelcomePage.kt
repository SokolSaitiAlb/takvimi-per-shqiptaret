package com.example.ui.screens.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.OnboardingColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomePage(
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onNextClicked: () -> Unit,
    onRestoreClicked: () -> Unit = {},
    onAboutUsClicked: () -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }

    val languages = listOf("Shqip (Primary)", "English (Primary)")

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
        // Arch Framed Container for Visual Top Section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 160.dp, topEnd = 160.dp, bottomStart = 24.dp, bottomEnd = 24.dp))
                .border(
                    width = 1.dp,
                    color = OnboardingColors.GoldBorder,
                    shape = RoundedCornerShape(topStart = 160.dp, topEnd = 160.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                )
                .background(OnboardingColors.CardBackground)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Mosque Circle Illustration
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, OnboardingColors.GoldBorder, CircleShape)
                        .background(Color(0xFF03191D)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_praying_silhouette),
                        contentDescription = "Mosque Silhouette",
                        colorFilter = ColorFilter.tint(OnboardingColors.PrimaryGold),
                        modifier = Modifier.size(70.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Greeting Title
                Text(
                    text = "As-salāmu 'alaykum",
                    color = OnboardingColors.TextGold,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "(اَلْسَّلَامُ عَلَيْكُم)",
                    color = OnboardingColors.TextGold,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Subtitle Description
                Text(
                    text = if (selectedLanguage.startsWith("Shqip")) {
                        "Mirësevini në Takvimi për Shqiptarët! Një aplikacion pa reklama, falas dhe i fokusuar plotësisht te privatësia juaj."
                    } else {
                        "Welcome to Everyday Muslim! A Muslim-made, FREE, AD-FREE and privacy-focused prayer times app brought to you by UMRATECH."
                    },
                    color = OnboardingColors.TextLightGray,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Primary Language Selector Label
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "Primary Language",
                        color = OnboardingColors.TextLightGray,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    // Dropdown Outlined Box
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedCard(
                            onClick = { expanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("language_dropdown_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = CardDefaults.outlinedCardBorder().copy(
                                brush = androidx.compose.ui.graphics.SolidColor(OnboardingColors.GoldBorder)
                            ),
                            colors = CardDefaults.outlinedCardColors(containerColor = Color(0xFF03191D))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedLanguage,
                                    color = OnboardingColors.TextWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Dropdown Arrow",
                                    tint = OnboardingColors.PrimaryGold
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier
                                .background(Color(0xFF03191D))
                                .border(1.dp, OnboardingColors.GoldBorder, RoundedCornerShape(8.dp))
                        ) {
                            languages.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = lang,
                                            color = OnboardingColors.TextWhite,
                                            fontSize = 14.sp
                                        )
                                    },
                                    onClick = {
                                        onLanguageSelected(lang)
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bottom Action Button & Footer Links
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onNextClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("get_started_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnboardingColors.PrimaryGold,
                    contentColor = Color(0xFF021B20)
                )
            ) {
                Text(
                    text = if (selectedLanguage.startsWith("Shqip")) "Fillo" else "Get Started",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Footer Links
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Want to restore your backup? ",
                    color = OnboardingColors.TextLightGray,
                    fontSize = 13.sp
                )
                Text(
                    text = "Restore",
                    color = OnboardingColors.TextGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable { onRestoreClicked() }
                )
            }

            val context = LocalContext.current
            val openUrl: (String) -> Unit = { url ->
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, "No browser available", Toast.LENGTH_SHORT).show()
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (selectedLanguage.startsWith("Shqip")) "Rreth Projektit" else "About the Project",
                    color = OnboardingColors.TextGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable { openUrl("https://sokolsaitialb.github.io/takvimi-per-shqiptaret/") }
                        .padding(vertical = 4.dp)
                )
                Text(
                    text = if (selectedLanguage.startsWith("Shqip")) "Politika e Privatësisë" else "Privacy Policy",
                    color = OnboardingColors.TextGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable { openUrl("https://sokolsaitialb.github.io/takvimi-per-shqiptaret/privacy-policy/") }
                        .padding(vertical = 4.dp)
                )
                Text(
                    text = if (selectedLanguage.startsWith("Shqip")) "Mbështetje" else "Support",
                    color = OnboardingColors.TextGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable { openUrl("https://sokolsaitialb.github.io/takvimi-per-shqiptaret/support/") }
                        .padding(vertical = 4.dp)
                )
            }
        }
    }
    }
}
