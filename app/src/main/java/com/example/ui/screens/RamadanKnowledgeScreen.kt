package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodels.RamadanViewModel
import com.example.data.models.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamadanKnowledgeScreen(
    viewModel: RamadanViewModel,
    onBack: () -> Unit
) {
    val history by viewModel.history.collectAsState()
    val sunnahs by viewModel.sunnahs.collectAsState()
    val faqs by viewModel.faqs.collectAsState()
    val hadiths by viewModel.hadiths.collectAsState()
    val ayahs by viewModel.ayahs.collectAsState()
    val dhikrs by viewModel.dhikrs.collectAsState()
    val duas by viewModel.duas.collectAsState()
    val timeline by viewModel.timeline.collectAsState()
    val itikaf by viewModel.itikaf.collectAsState()
    val zakat by viewModel.zakat.collectAsState()
    val laylatulQadr by viewModel.laylatulQadr.collectAsState()
    val favoritesTrigger by viewModel.favoritesUpdateTrigger.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val context = LocalContext.current

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = viewModel.readingProgressRepository.lastScrollPosition
    )

    DisposableEffect(Unit) {
        onDispose {
            viewModel.saveReadingProgress("Ramazani", listState.firstVisibleItemIndex)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fillimi i Ramazanit", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kthehu")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                RamadanHero()
            }
            
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    label = { Text("Kërko") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
            }
            
            // History
            items(history.filter { it.title.contains(searchQuery, ignoreCase = true) || it.content.contains(searchQuery, ignoreCase = true) }) { article ->
                val isFav = viewModel.isFavorite(article.id)
                ExpandableCard(
                    title = article.title,
                    isFavorite = isFav,
                    onFavoriteClick = { viewModel.toggleFavorite(article.id) },
                    onShareClick = {
                        shareContent(context, "${article.title}\n\n${article.content}")
                    }
                ) {
                    Text(text = article.content, style = MaterialTheme.typography.bodyMedium)
                }
            }
            
            // Sunnahs
            if (sunnahs.isNotEmpty()) {
                item { SectionTitle("Sunetet gjatë Ramazanit") }
                items(sunnahs.filter { it.title.contains(searchQuery, ignoreCase = true) }) { sunnah ->
                    val isFav = viewModel.isFavorite(sunnah.id)
                    ExpandableCard(
                        title = sunnah.title,
                        isFavorite = isFav,
                        onFavoriteClick = { viewModel.toggleFavorite(sunnah.id) },
                        onShareClick = {
                            shareContent(context, "${sunnah.title}\n\n${sunnah.content}")
                        }
                    ) {
                        Text(text = sunnah.content, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            
            // Hadiths
            if (hadiths.isNotEmpty()) {
                item { SectionTitle("Hadithet rreth Ramazanit") }
                items(hadiths) { hadith ->
                    val isFav = viewModel.isFavorite(hadith.id)
                    HadithCard(
                        hadith = hadith,
                        isFavorite = isFav,
                        onFavoriteClick = { viewModel.toggleFavorite(hadith.id) },
                        onShareClick = { shareContent(context, "${hadith.arabic ?: ""}\n${hadith.translation}\n- ${hadith.narrator} (${hadith.reference})") }
                    )
                }
            }
            
            // Ayahs
            if (ayahs.isNotEmpty()) {
                item { SectionTitle("Ajetet e Kuranit") }
                items(ayahs) { ayah ->
                    val isFav = viewModel.isFavorite(ayah.id)
                    AyahCard(
                        ayah = ayah,
                        isFavorite = isFav,
                        onFavoriteClick = { viewModel.toggleFavorite(ayah.id) },
                        onShareClick = { shareContent(context, "${ayah.arabic ?: ""}\n${ayah.albanian}\n- ${ayah.reference}") }
                    )
                }
            }
            
            // Dhikrs
            if (dhikrs.isNotEmpty()) {
                item { SectionTitle("Dhikret më të mira") }
                items(dhikrs) { dhikr ->
                    val isFav = viewModel.isFavorite(dhikr.id)
                    DhikrCard(
                        dhikr = dhikr,
                        isFavorite = isFav,
                        onFavoriteClick = { viewModel.toggleFavorite(dhikr.id) },
                        onShareClick = { shareContent(context, "${dhikr.arabic}\n${dhikr.translation}") }
                    )
                }
            }
            
            // Duas
            if (duas.isNotEmpty()) {
                item { SectionTitle("Duatë e Ramazanit") }
                items(duas) { dua ->
                    val isFav = viewModel.isFavorite(dua.id)
                    DhikrCard(
                        dhikr = dua,
                        isFavorite = isFav,
                        onFavoriteClick = { viewModel.toggleFavorite(dua.id) },
                        onShareClick = { shareContent(context, "${dua.arabic}\n${dua.translation}") }
                    )
                }
            }
            
            // Timeline
            if (timeline.isNotEmpty()) {
                item { SectionTitle("Fazat e Ramazanit") }
                items(timeline) { t ->
                    val isFav = viewModel.isFavorite(t.id)
                    ExpandableCard(
                        title = "${t.period}: ${t.title}",
                        isFavorite = isFav,
                        onFavoriteClick = { viewModel.toggleFavorite(t.id) },
                        onShareClick = { shareContent(context, "${t.period}: ${t.title}\n\n${t.description}") }
                    ) {
                        Text(text = t.description, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            
            // Special Sections
            itikaf?.let {
                item { CustomSectionCard(it) }
            }
            zakat?.let {
                item { CustomSectionCard(it) }
            }
            laylatulQadr?.let {
                item { CustomSectionCard(it) }
            }
            
            // FAQs
            if (faqs.isNotEmpty()) {
                item { SectionTitle("Pyetje të Shpeshta (FAQ)") }
                items(faqs.filter { it.question.contains(searchQuery, ignoreCase = true) }) { faq ->
                    val isFav = viewModel.isFavorite(faq.id)
                    ExpandableCard(
                        title = faq.question,
                        isFavorite = isFav,
                        onFavoriteClick = { viewModel.toggleFavorite(faq.id) },
                        onShareClick = { shareContent(context, "Pyetje: ${faq.question}\n\nPërgjigje: ${faq.answer}") }
                    ) {
                        Text(text = faq.answer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

fun shareContent(context: android.content.Context, content: String) {
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, content)
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, "Ndaj")
    context.startActivity(shareIntent)
}

@Composable
fun RamadanHero() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🌙", style = MaterialTheme.typography.displayLarge)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Ramazani",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Muaji i Mëshirës, Faljes dhe Shpëtimit",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
fun ExpandableCard(
    title: String,
    isFavorite: Boolean = false,
    onFavoriteClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (onShareClick != null) {
                    IconButton(onClick = onShareClick) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Ndaj", modifier = Modifier.size(20.dp))
                    }
                }
                if (onFavoriteClick != null) {
                    IconButton(onClick = onFavoriteClick) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "E preferuar",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
fun HadithCard(hadith: KnowledgeHadith, isFavorite: Boolean, onFavoriteClick: () -> Unit, onShareClick: () -> Unit) {
    ExpandableCard(title = "Hadith: ${hadith.narrator ?: ""}", isFavorite = isFavorite, onFavoriteClick = onFavoriteClick, onShareClick = onShareClick) {
        Column {
            hadith.arabic?.let {
                Text(text = it, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
            }
            Text(text = hadith.translation, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = hadith.reference ?: "", style = MaterialTheme.typography.labelSmall)
                Text(text = hadith.authenticity ?: "", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun AyahCard(ayah: KnowledgeAyah, isFavorite: Boolean, onFavoriteClick: () -> Unit, onShareClick: () -> Unit) {
    ExpandableCard(title = "Ajet: ${ayah.reference ?: ""}", isFavorite = isFavorite, onFavoriteClick = onFavoriteClick, onShareClick = onShareClick) {
        Column {
            ayah.arabic?.let {
                Text(text = it, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
            }
            Text(text = ayah.albanian, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
            ayah.tafsir?.let {
                Text(text = "Tefsir: $it", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun DhikrCard(dhikr: KnowledgeDhikr, isFavorite: Boolean, onFavoriteClick: () -> Unit, onShareClick: () -> Unit) {
    ExpandableCard(title = dhikr.time ?: "Dhikr", isFavorite = isFavorite, onFavoriteClick = onFavoriteClick, onShareClick = onShareClick) {
        Column {
            Text(text = dhikr.arabic, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
            Text(text = dhikr.translation, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun CustomSectionCard(section: CustomSection) {
    ExpandableCard(title = section.title) {
        Column {
            Text(text = section.content, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
            if (section.rules.isNotEmpty()) {
                Text(text = "Rregullat:", fontWeight = FontWeight.Bold)
                section.rules.forEach { rule ->
                    Text(text = "• $rule", style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (section.signs.isNotEmpty()) {
                Text(text = "Shenjat:", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                section.signs.forEach { sign ->
                    Text(text = "• $sign", style = MaterialTheme.typography.bodyMedium)
                }
            }
            section.dua?.let {
                Text(text = "Lutja: $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}
