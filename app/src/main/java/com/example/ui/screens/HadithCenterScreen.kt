package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.HadithItem
import com.example.ui.viewmodels.HadithViewModel

import com.example.ui.components.ParchmentBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithCenterScreen(
    viewModel: HadithViewModel,
    onBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    ParchmentBackground {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Qendra e Haditheve", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kthehu")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                    actions = {
                    IconButton(onClick = { viewModel.refreshRandomHadith() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Hadith i rastësishëm")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Field
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { viewModel.search(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Kërko sipas fjalëve kyçe, transmetuesit ose temës...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.search("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Pastro")
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            if (uiState.searchQuery.isNotBlank()) {
                // Search Results View
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "Rezultatet e kërkimit (${uiState.searchResults.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (uiState.searchResults.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Nuk u gjet asnjë hadith me këtë fjalë kyçe.")
                            }
                        }
                    } else {
                        items(uiState.searchResults) { item ->
                            HadithCardItem(item = item, onClick = { onNavigateToDetail(item.id) })
                        }
                    }
                }
            } else {
                // Main Category Scroll View
                val tabs = listOf(
                    "📘 40 Neveviut",
                    "📗 Buhari",
                    "📙 Muslim",
                    "📕 Rijadus Salihin",
                    "📖 Tematike",
                    "⭐ Të Ruajtura"
                )

                ScrollableTabRow(
                    selectedTabIndex = uiState.selectedTab,
                    edgePadding = 16.dp,
                    divider = {}
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = uiState.selectedTab == index,
                            onClick = { viewModel.setSelectedTab(index) },
                            text = { Text(title, fontWeight = if (uiState.selectedTab == index) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Daily Hadith Banner
                    if (uiState.selectedTab == 0 && uiState.dailyHadith != null) {
                        item {
                            DailyHadithBanner(
                                hadith = uiState.dailyHadith!!,
                                streak = uiState.dailyStreak,
                                onClick = { onNavigateToDetail(uiState.dailyHadith!!.id) },
                                onShare = {
                                    shareHadith(context, uiState.dailyHadith!!)
                                }
                            )
                        }
                    }

                    // Contextual Recommendations (e.g. Friday, Morning, Evening)
                    if (uiState.selectedTab == 0 && uiState.recommendations.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = "💡 Sugjeruar për këtë kohë",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(uiState.recommendations) { rec ->
                                        RecommendationCard(item = rec, onClick = { onNavigateToDetail(rec.id) })
                                    }
                                }
                            }
                        }
                    }

                    // Tab Content Items
                    when (uiState.selectedTab) {
                        0 -> { // Nawawi 40
                            item {
                                SectionHeader(
                                    title = uiState.nawawi40Meta?.title ?: "40 Hadithet e Imam Neveviut",
                                    subtitle = uiState.nawawi40Meta?.description ?: "Themelet kryesore të fesë Islame"
                                )
                            }
                            items(uiState.nawawi40List) { item ->
                                PaddingBox {
                                    HadithCardItem(item = item, onClick = { onNavigateToDetail(item.id) })
                                }
                            }
                        }
                        1 -> { // Buhari
                            item {
                                SectionHeader(
                                    title = "Sahih El-Buhari",
                                    subtitle = "Libri më autentik i thënieve të Profetit Muhammed ﷺ"
                                )
                            }
                            items(uiState.bukhariList) { item ->
                                PaddingBox {
                                    HadithCardItem(item = item, onClick = { onNavigateToDetail(item.id) })
                                }
                            }
                        }
                        2 -> { // Muslim
                            item {
                                SectionHeader(
                                    title = "Sahih Muslim",
                                    subtitle = "Koleksioni autentik i Imam Muslimit i renditur me precizitet"
                                )
                            }
                            items(uiState.muslimList) { item ->
                                PaddingBox {
                                    HadithCardItem(item = item, onClick = { onNavigateToDetail(item.id) })
                                }
                            }
                        }
                        3 -> { // Rijadus Salihin
                            item {
                                SectionHeader(
                                    title = "Rijadus Salihin",
                                    subtitle = "Kopshti i të Mirëve - Udhëzime morale dhe shpirtërore"
                                )
                            }
                            items(uiState.riyadList) { item ->
                                PaddingBox {
                                    HadithCardItem(item = item, onClick = { onNavigateToDetail(item.id) })
                                }
                            }
                        }
                        4 -> { // Topics
                            item {
                                SectionHeader(
                                    title = "Hadithe sipas Temave",
                                    subtitle = "Koleksione të kategorizuara sipas fushave të jetës"
                                )
                            }
                            item {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(uiState.topics) { topic ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { viewModel.selectTopic(topic.id) },
                                            label = { Text("${topic.title} (${topic.count})") }
                                        )
                                    }
                                }
                            }
                            items(if (uiState.selectedTopicHadiths.isNotEmpty()) uiState.selectedTopicHadiths else uiState.bukhariList) { item ->
                                PaddingBox {
                                    HadithCardItem(item = item, onClick = { onNavigateToDetail(item.id) })
                                }
                            }
                        }
                        5 -> { // Favorites & History
                            item {
                                SectionHeader(
                                    title = "Të preferuarat e tua",
                                    subtitle = "Hadithet e ruajtura për lexim të mëvonshëm"
                                )
                            }
                            if (uiState.favoriteHadiths.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Nuk keni asnjë hadith të ruajtur si favorit akoma.")
                                    }
                                }
                            } else {
                                items(uiState.favoriteHadiths) { item ->
                                    PaddingBox {
                                        HadithCardItem(item = item, onClick = { onNavigateToDetail(item.id) })
                                    }
                                }
                            }

                            if (uiState.recentlyReadHadiths.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    SectionHeader(
                                        title = "Lexuar së fundmi",
                                        subtitle = "Historiku i leximit tuaj"
                                    )
                                }
                                items(uiState.recentlyReadHadiths) { item ->
                                    PaddingBox {
                                        HadithCardItem(item = item, onClick = { onNavigateToDetail(item.id) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun PaddingBox(content: @Composable () -> Unit) {
    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        content()
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DailyHadithBanner(
    hadith: HadithItem,
    streak: Int,
    onClick: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Hadithi i Ditës",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$streak ditë me radhë",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = hadith.arabic,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "“${hadith.translation}”",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${hadith.narrator} • ${hadith.collection}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )

                IconButton(onClick = onShare) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "Shpërndaj",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    item: HadithItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(260.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.translation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.collection,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun HadithCardItem(
    item: HadithItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = item.collection,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        fontWeight = FontWeight.Bold
                    )
                }

                if (item.hadithNumber.isNotBlank()) {
                    Text(
                        text = "Hadithi nr. ${item.hadithNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (item.arabic.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.arabic,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = item.translation,
                style = MaterialTheme.typography.bodyMedium, // Make it a bit bigger than bodySmall
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Transmeton: ${item.narrator}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${item.readingTime} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

private fun shareHadith(context: Context, item: HadithItem) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, item.title)
        putExtra(
            Intent.EXTRA_TEXT,
            "📖 ${item.title}\n\n" +
                    "🇦🇱 \"${item.translation}\"\n\n" +
                    "🇸🇦 ${item.arabic}\n\n" +
                    "👤 Transmeton: ${item.narrator}\n" +
                    "📚 Koleksioni: ${item.collection}\n" +
                    "📱 Takvimi për Shqiptarët"
        )
    }
    context.startActivity(Intent.createChooser(shareIntent, "Shpërndaj Hadithin"))
}
