package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.TakvimiLargeTopAppBar
import com.example.ui.components.MosqueHeader
import com.example.ui.screens.hijri.holidayEventsForMonth
import com.example.ui.theme.LocalSpacing
import com.example.ui.theme.Shapes
import com.example.ui.viewmodels.AppViewModel
import com.example.data.models.DayPrayerTimes
import com.example.data.models.HolidayEvent
import com.example.R
import com.example.util.displayPrayerTime
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TakvimiScreen(
    viewModel: AppViewModel,
    onNavigateToMore: () -> Unit = {},
    onNavigateToCommunityEvent: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(1) } // Default 1 = Monthly/Mujor Grid, matching Calendar mockup!
    var showCommunityHub by remember { mutableStateOf(false) }
    val selectedYearMonth by viewModel.selectedYearMonth.collectAsState()
    val monthPrayers by viewModel.monthPrayers.collectAsState()
    val monthTakvimiDays by viewModel.monthTakvimiDays.collectAsState()
    val events by viewModel.holidayYearEvents.collectAsState()
    val eventDefs = viewModel.eventDefinitions
    if (showCommunityHub) {
        com.example.ui.components.CommunityHub(onDismiss = { showCommunityHub = false })
    }

    val monthNames = listOf(
        "Janar", "Shkurt", "Mars", "Prill", "Maj", "Qershor",
        "Korrik", "Gusht", "Shtator", "Tetor", "Nëntor", "Dhjetor"
    )

    val canonicalZoneId = viewModel.prayerEngine.getEffectiveZoneId()
    val todayDateStr = LocalDate.now(canonicalZoneId).toString()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var selectedGridDateStr by remember { mutableStateOf(todayDateStr) }

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text("Kalendari") },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateToMore,
                        modifier = Modifier.testTag("calendar_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Menu"
                        )
                    }
                },
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val today = LocalDate.now(viewModel.prayerEngine.getEffectiveZoneId())
                                viewModel.loadMonthData(YearMonth.from(today))
                                selectedGridDateStr = today.toString()
                            },
                            modifier = Modifier.testTag("jump_to_today_button")
                        ) {
                            Text(text = "🗓️", fontSize = 20.sp)
                        }
                        IconButton(onClick = { viewModel.loadMonthData(selectedYearMonth) }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Rifresko",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // THE BEAUTIFUL CAPSULE SEGMENTED SELECTOR FROM THE DESIGN GUIDELINES
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .background(Color(0xFFF2F4F0), RoundedCornerShape(24.dp))
                    .padding(4.dp)
            ) {
                val tabTitles = listOf("Ditët", "Mujor", "Ngjarjet")
                tabTitles.forEachIndexed { index, title ->
                    val isSelected = (selectedTab == index)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                color = if (isSelected) MaterialTheme.colorScheme.secondary else Color.Transparent,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable { selectedTab = index }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // MONTH PICKER (Maj 2026) with beautiful back/forward arrow toggles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(vertical = LocalSpacing.current.small, horizontal = LocalSpacing.current.medium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        viewModel.loadMonthData(selectedYearMonth.minusMonths(1))
                    }
                ) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Muaji i kaluar", tint = MaterialTheme.colorScheme.secondary)
                }

                val currentYear = selectedYearMonth.year
                Text(
                    text = "${monthNames[selectedYearMonth.monthValue - 1]} ${selectedYearMonth.year}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.testTag("month_label")
                )

                IconButton(
                    onClick = {
                        viewModel.loadMonthData(selectedYearMonth.plusMonths(1))
                    }
                ) {
                    Icon(imageVector = Icons.Default.ArrowForward, contentDescription = "Muaji i ardhshëm", tint = MaterialTheme.colorScheme.secondary)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = LocalSpacing.current.medium, vertical = LocalSpacing.current.small)
            ) {
                when (selectedTab) {
                    0 -> DaysListView(monthPrayers, monthTakvimiDays, eventDefs, todayDateStr)
                    1 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 90.dp)
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        CalendarMonthlyGrid(
                            prayers = monthPrayers,
                            takvimiDays = monthTakvimiDays,
                            todayStr = todayDateStr,
                            currentMonthName = monthNames[selectedYearMonth.monthValue - 1],
                            yearMonth = selectedYearMonth,
                            activeGridDateStr = selectedGridDateStr,
                            onDaySelected = { date -> selectedGridDateStr = date }
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Dynamic prayer details inside a beautiful cards right below the calendar grid selector!
                        val targetedPrayer = monthPrayers.find { it.date == selectedGridDateStr }
                        targetedPrayer?.let { pr ->
                            val formattedDateLabel = try {
                                LocalDate.parse(selectedGridDateStr)
                                    .format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("sq")))
                            } catch (e: Exception) {
                                selectedGridDateStr
                            }

                            Text(
                                text = "Kohët për: $formattedDateLabel",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                            )

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val rowItems = listOf(
                                        "Imsaku" to displayPrayerTime(pr.imsak),
                                        "Sabahu" to displayPrayerTime(pr.fajr),
                                        "Dreka" to displayPrayerTime(pr.dhuhr),
                                        "Ikindia" to displayPrayerTime(pr.asr),
                                        "Akshami" to displayPrayerTime(pr.maghrib),
                                        "Jacia" to displayPrayerTime(pr.isha)
                                    )
                                    rowItems.chunked(3).forEach { chunk ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            chunk.forEach { (name, time) ->
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = name,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = time,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.secondary,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> HolidaysListView(holidayEventsForMonth(events, selectedYearMonth), eventDefs, onNavigateToCommunityEvent, onOpenCommunityHub = { showCommunityHub = true })
                }
            }
        }
    }
}

@Composable
fun DaysListView(
    prayers: List<DayPrayerTimes>,
    takvimiDays: List<com.example.data.models.TakvimiDayData>,
    eventDefs: Map<String, com.example.data.models.EventDefinition>,
    todayStr: String
) {
    if (prayers.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
        }
        return
    }

    val initialIndex = prayers.indexOfFirst { it.date == todayStr }.takeIf { it >= 0 } ?: 0
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = initialIndex,
        pageCount = { prayers.size }
    )

    androidx.compose.foundation.pager.HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize()
    ) { page ->
        val day = prayers[page]
        val isToday = (day.date == todayStr)
        val tkDay = takvimiDays.find { it.date == day.date }
        val hijriDayNum = tkDay?.hijriDay?.takeIf { it > 0 }?.toString() ?: ""
        val events = tkDay?.events?.mapNotNull { eventDefs[it] } ?: emptyList()

        val parsedDate = try {
            LocalDate.parse(day.date).format(DateTimeFormatter.ofPattern("d MMMM yyyy\nEEEE", Locale("sq")))
        } catch (ex: Exception) {
            day.date
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(LocalSpacing.current.small)
                .padding(bottom = 90.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isToday) MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
                    else MaterialTheme.colorScheme.surface
                ),
                border = if (isToday) androidx.compose.foundation.BorderStroke(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                ) else null,
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .testTag("day_card_${day.date}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(LocalSpacing.current.medium),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isToday) {
                        Text(
                            text = "SOT",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Text(
                        text = parsedDate,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    val formattedHijri = try {
                        val localDate = java.time.LocalDate.parse(day.date)
                        com.example.data.hijri.HijriConverter.formatHijri(com.example.data.hijri.HijriConverter.toHijri(localDate))
                    } catch (e: Exception) {
                        if (hijriDayNum.isNotEmpty()) "Data Hixhri: $hijriDayNum" else ""
                    }
                    if (formattedHijri.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formattedHijri,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (events.isNotEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            events.forEach { ev ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .background(
                                            if (ev.type == "ramadan") Color(0xFFD4AF37).copy(alpha = 0.12f)
                                            else MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (ev.type == "ramadan") "🌙" else "✨",
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = ev.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Prayers Vertical View
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("Imsaku", displayPrayerTime(day.imsak), "☁️"),
                            Triple("Sabahu", displayPrayerTime(day.fajr), "🌅"),
                            Triple("Lindja Diellit", displayPrayerTime(day.sunrise), "☀️"),
                            Triple("Dreka", displayPrayerTime(day.dhuhr), "🕌"),
                            Triple("Ikindia", displayPrayerTime(day.asr), "🌤️"),
                            Triple("Akshami", displayPrayerTime(day.maghrib), "🌆"),
                            Triple("Jacia", displayPrayerTime(day.isha), "🌃")
                        ).forEach { (label, value, icon) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF9FAF8), RoundedCornerShape(12.dp))
                                    .padding(vertical = 10.dp, horizontal = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = icon, fontSize = 18.sp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarMonthlyGrid(
    prayers: List<DayPrayerTimes>,
    takvimiDays: List<com.example.data.models.TakvimiDayData>,
    todayStr: String,
    currentMonthName: String,
    yearMonth: YearMonth,
    activeGridDateStr: String,
    onDaySelected: (String) -> Unit
) {
    if (prayers.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
        }
        return
    }

    val currentYear = yearMonth.year
    val currentMonthIndex = yearMonth.monthValue
    val firstDayOfWeek = LocalDate.of(yearMonth.year, yearMonth.monthValue, 1).dayOfWeek
    val startPadding = firstDayOfWeek.value - 1
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = startPadding + daysInMonth
    val rowsCount = (totalCells + 6) / 7

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header representation
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("Hën", "Mar", "Mër", "Enj", "Pre", "Sht", "Die").forEach { name ->
                    Text(
                        text = name,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            for (r in 0 until rowsCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - startPadding + 1

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            if (dayNum in 1..daysInMonth) {
                                val dateString = String.format(Locale.ROOT, "%04d-%02d-%02d", currentYear, currentMonthIndex, dayNum)
                                val isToday = (dateString == todayStr)
                                val isSelected = (dateString == activeGridDateStr)

                                val tkDay = takvimiDays.find { it.date == dateString }
                                val leavesIndicator = !tkDay?.events.isNullOrEmpty()

                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            color = when {
                                                isSelected -> MaterialTheme.colorScheme.secondary
                                                isToday -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                                                else -> Color.Transparent
                                            },
                                            shape = CircleShape
                                        )
                                        .clickable { onDaySelected(dateString) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isSelected -> MaterialTheme.colorScheme.onSecondary
                                                isToday -> MaterialTheme.colorScheme.secondary
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        if (leavesIndicator && !isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .background(Color(0xFFD4AF37), CircleShape)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HolidaysListView(
    events: List<HolidayEvent>,
    eventDefs: Map<String, com.example.data.models.EventDefinition>,
    onNavigateToCommunityEvent: (String) -> Unit = {},
    onOpenCommunityHub: () -> Unit = {}
) {
    if (events.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Nuk u gjet asnjë ngjarje islame për këtë vit.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            )
        }
        return
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 90.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(events) { ev ->
            val def = eventDefs[ev.eventId]
            val title = def?.title ?: ev.label
            val type = def?.type ?: "holiday"

            val formattedEventDate = try {
                LocalDate.parse(ev.date).format(DateTimeFormatter.ofPattern("d MMMM yyyy (EEEE)", Locale("sq")))
            } catch (ex: Exception) {
                ev.date
            }

            val emojiIcon = when {
                title.contains("Flamurit") || title.contains("Pavarsise") || title.contains("Pavand") || title.contains("Pavarësisë") -> "🇦🇱"
                title.contains("Ramazan") || title.contains("Kadrit") -> "🌙"
                title.contains("Bajrami") -> "🕌"
                else -> "✨"
            }

            val iconBg = when {
                emojiIcon == "🇦🇱" -> Color(0xFFFFEBEE)
                emojiIcon == "🌙" -> Color(0xFFE8F5E9)
                emojiIcon == "🕌" -> Color(0xFFF3E5F5)
                else -> Color(0xFFFFFDE7)
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("holiday_card_${ev.eventId}"),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(iconBg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emojiIcon, fontSize = 20.sp)
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formattedEventDate,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { onOpenCommunityHub() },
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("discuss_event_button_${ev.eventId}")
                    ) {
                        Text(
                            text = stringResource(R.string.community_discuss_button),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
