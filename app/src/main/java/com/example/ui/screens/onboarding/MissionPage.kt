package com.example.ui.screens.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.OnboardingColors

@Composable
fun MissionPage(
    selectedLanguage: String,
    onNextClicked: () -> Unit,
    onReadMoreClicked: () -> Unit = {}
) {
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
        // Main Arch Frame Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp, bottomStart = 24.dp, bottomEnd = 24.dp))
                .border(
                    width = 1.dp,
                    color = OnboardingColors.GoldBorder,
                    shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                )
                .background(OnboardingColors.CardBackground)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize()
            ) {
                // Header with Circle Icon & Title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(1.dp, OnboardingColors.GoldBorder, CircleShape)
                            .background(Color(0xFF03191D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_praying_silhouette),
                            contentDescription = "Mosque Icon",
                            colorFilter = ColorFilter.tint(OnboardingColors.PrimaryGold),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = if (selectedLanguage.startsWith("Shqip")) "Takvimi për Shqiptarët" else "Muslim-Made",
                        color = OnboardingColors.TextGold,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Mission Description Paragraphs
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = if (selectedLanguage.startsWith("Shqip")) {
                            "Jemi myslimanë si ju, me qëllim që të fuqizojmë Ummetin tonë me aplikacione të besueshme që na ndihmojnë të praktikojmë fenë me lehtësi."
                        } else {
                            "We're Everyday Muslims like you who just want to empower our Ummah with reliable apps that can help us practice our deen with ease."
                        },
                        color = OnboardingColors.TextLightGray,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = if (selectedLanguage.startsWith("Shqip")) {
                            "Aplikacione që janë plotësisht falas, pa reklama që shfaqen në çdo faqe dhe pa mbledhur apo shitur të dhënat tuaja."
                        } else {
                            "Apps that are free, without ads popping up on every page and without our data getting collected and sold to third parties."
                        },
                        color = OnboardingColors.TextLightGray,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Center Illustration: Praying Person Illustration
                PrayingPersonIllustration(modifier = Modifier.size(180.dp))

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Callout text
                Text(
                    text = if (selectedLanguage.startsWith("Shqip")) {
                        "Bëhuni pjesë e këtij udhëtimi, bëni dua për ne dhe shpërndajeni Takvimin me familjen dhe miqtë tuaj."
                    } else {
                        "Join us on this journey, make dua for us and share Everyday Muslim with your family and friends."
                    },
                    color = OnboardingColors.TextLightGray,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))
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
                text = if (selectedLanguage.startsWith("Shqip")) "Lexoni më shumë rreth nesh këtu" else "Read more about us here",
                color = OnboardingColors.TextGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable { onReadMoreClicked() }
            )

            Button(
                onClick = onNextClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("continue_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnboardingColors.PrimaryGold,
                    contentColor = Color(0xFF021B20)
                )
            ) {
                Text(
                    text = if (selectedLanguage.startsWith("Shqip")) "Vazhdo" else "Continue",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

}
@Composable
private fun PrayingPersonIllustration(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Custom Styled Praying Figure matching screenshot (Person in blue shirt, orange cap, kneeling)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Cap (Orange)
            drawCircle(
                color = Color(0xFFFF9800),
                radius = w * 0.10f,
                center = Offset(w * 0.44f, h * 0.22f)
            )

            // Head (Skin tone)
            drawCircle(
                color = Color(0xFFFFCC80),
                radius = w * 0.11f,
                center = Offset(w * 0.45f, h * 0.28f)
            )

            // Body / Shirt (Bright Blue)
            val shirtPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.35f, h * 0.38f)
                lineTo(w * 0.52f, h * 0.38f)
                lineTo(w * 0.58f, h * 0.68f)
                lineTo(w * 0.32f, h * 0.68f)
                close()
            }
            drawPath(shirtPath, Color(0xFF2196F3))

            // Arms raised in Dua (Skin tone)
            val armsPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.50f, h * 0.45f)
                lineTo(w * 0.68f, h * 0.48f)
                lineTo(w * 0.65f, h * 0.54f)
                lineTo(w * 0.48f, h * 0.50f)
                close()
            }
            drawPath(armsPath, Color(0xFFFFCC80))

            // Pants / Legs kneeling (Deeper Blue / Azure)
            val legsPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.32f, h * 0.66f)
                lineTo(w * 0.62f, h * 0.66f)
                lineTo(w * 0.66f, h * 0.85f)
                lineTo(w * 0.28f, h * 0.85f)
                close()
            }
            drawPath(legsPath, Color(0xFF1976D2))

            // Feet (Skin tone)
            drawCircle(
                color = Color(0xFFFFCC80),
                radius = w * 0.05f,
                center = Offset(w * 0.27f, h * 0.84f)
            )
        }
    }
    }

