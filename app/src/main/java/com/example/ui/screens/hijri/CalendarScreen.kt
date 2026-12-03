package com.example.ui.screens.hijri

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.DayPrayerTimes
import java.time.LocalDate
import java.time.YearMonth

// ============================================================================
// COLOR PALETTE & STYLING CONSTANTS (Dark / Coral-Red Design)
// ============================================================================
private val CoralRed = Color(0xFFFF5C5C)
private val CoralRedDark = Color(0xFFD32F2F)
private val CoralRedLight = Color(0xFFFF8E8E)
private val DarkBackground = Color(0xFF0A0E17)
private val DarkCardBackground = Color(0xFF121824)
private val DarkSurfaceContainer = Color(0xFF1A2232)
private val DarkPillBackground = Color(0xFF161C28)
private val DarkPillSelected = Color(0xFFFF5C5C)
private val DarkCellBackground = Color(0xFF1A202E)
private val DarkBorderColor = Color(0xFF242E42)
private val SparkleYellow = Color(0xFFFFD54F)

// ============================================================================
// DATA MODELS
// ============================================================================

/**
 * Data model representing a day cell in the custom calendar grid.
 */
data class CalendarDay(
    val dayNumber: Int,
    val isSelected: Boolean = false,
    val isSpecialEvent: Boolean = false,
    val isFaded: Boolean = false,
    val hijriDayNumber: Int? = null,
    val hijriDayText: String? = null,
    val date: LocalDate? = null
)

/**
 * Data model representing an Islamic event.
 */
data class IslamicEvent(
    val id: String = "",
    val title: String,
    val gregorianDate: String,
    val hijriDate: String,
    val isMajorEvent: Boolean = false,
    val category: String = "events",
    val dayOfWeekText: String? = null
)

/**
 * Data model representing a prayer time entry for the selected date.
 */
data class PrayerTimeInfo(
    val name: String,
    val time: String,
    val isNext: Boolean = false
)

// ============================================================================
// EVENT DATA
// ============================================================================

val defaultIslamicEvents2026: List<IslamicEvent> = listOf(
    IslamicEvent(
        id = "mevlud",
        title = "Nata e Mevludit",
        gregorianDate = "24 Gusht 2026",
        hijriDate = "11 Rebiul-evvel 1448 H",
        isMajorEvent = false,
        dayOfWeekText = "E Hënë"
    ),
    IslamicEvent(
        id = "ashura",
        title = "Dita e Ashurës",
        gregorianDate = "25 Qershor 2026",
        hijriDate = "10 Muharrem 1448 H",
        isMajorEvent = false,
        dayOfWeekText = "E Enjte"
    ),
    IslamicEvent(
        id = "muharrem",
        title = "Viti i Ri Hixhri (1448)",
        gregorianDate = "16 Qershor 2026",
        hijriDate = "1 Muharrem 1448 H",
        isMajorEvent = false,
        dayOfWeekText = "E Martë"
    ),
    IslamicEvent(
        id = "kurban_bajram",
        title = "Dita e Kurban Bajramit",
        gregorianDate = "27 Maj 2026",
        hijriDate = "10 Dhul-hixhxe 1447 H",
        isMajorEvent = true,
        dayOfWeekText = "E Mërkurë"
    ),
    IslamicEvent(
        id = "fiter_bajram",
        title = "Dita e Fitër Bajramit",
        gregorianDate = "20 Mars 2026",
        hijriDate = "1 Shevval 1447 H",
        isMajorEvent = true,
        dayOfWeekText = "E Premte"
    ),
    IslamicEvent(
        id = "ramazani",
        title = "Dita e parë e Ramazanit",
        gregorianDate = "19 Shkurt 2026",
        hijriDate = "1 Ramazan 1447 H",
        isMajorEvent = true,
        dayOfWeekText = "E Enjte"
    )
)

// ============================================================================
// COMPONENT 1: TOP APP BAR
// ============================================================================

/**
 * Top App Bar with hamburger menu icon on left, title "Kalendari",
 * and action icons (Calendar & Refresh) on the right in Coral-Red.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarTopAppBar(
    title: String = "Kalendari",
    onMenuClick: () -> Unit = {},
    onCalendarIconClick: () -> Unit = {},
    onRefreshClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    TopAppBar(
        modifier = modifier.testTag("calendar_top_app_bar"),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.testTag("top_bar_menu_icon")
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = Color.White
                )
            }
        },
        actions = {
            IconButton(
                onClick = onCalendarIconClick,
                modifier = Modifier.testTag("top_bar_calendar_icon")
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = "Sot",
                    tint = CoralRed
                )
            }
            IconButton(
                onClick = onRefreshClick,
                modifier = Modifier.testTag("top_bar_refresh_icon")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Rifresko",
                    tint = CoralRed
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = DarkBackground,
            titleContentColor = Color.White
        )
    )
}

// ============================================================================
// COMPONENT 2: SEGMENTED CONTROL / TAB SELECTOR
// ============================================================================

/**
 * Custom segmented control pill with 3 tabs: "Ditët", "Mujor", "Ngjarjet".
 */
@Composable
fun CalendarTabSelector(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf("Ditët", "Mujor", "Ngjarjet")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("calendar_tab_selector"),
        shape = RoundedCornerShape(26.dp),
        color = DarkPillBackground,
        border = BorderStroke(1.dp, DarkBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = index == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (isSelected) CoralRed else Color.Transparent)
                        .clickable { onTabSelected(index) }
                        .testTag("calendar_tab_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

// ============================================================================
// COMPONENT 3: MONTH PAGER HEADER
// ============================================================================

/**
 * Month navigation header with left/right arrows and month title in Coral-Red.
 * e.g., "<- Gusht 2026 ->"
 */
@Composable
fun MonthPagerHeader(
    monthYearText: String = "Gusht 2026",
    onPrevMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("month_pager_header"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPrevMonth,
            modifier = Modifier.testTag("prev_month_chevron")
        ) {
            Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = "Muaji i mëparshëm",
                tint = CoralRed,
                modifier = Modifier.size(28.dp)
            )
        }

        Text(
            text = monthYearText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = CoralRed,
            letterSpacing = 0.5.sp
        )

        IconButton(
            onClick = onNextMonth,
            modifier = Modifier.testTag("next_month_chevron")
        ) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Muaji i ardhshëm",
                tint = CoralRed,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

// ============================================================================
// COMPONENT 4: MONTHLY CALENDAR GRID
// ============================================================================

/**
 * 7-column calendar grid for the "Mujor" tab.
 */
@Composable
fun MonthlyCalendarGrid(
    days: List<CalendarDay> = emptyList(),
    onDayClick: (CalendarDay) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val weekDays = listOf("Hën", "Mar", "Mër", "Enj", "Pre", "Sht", "Die")

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_calendar_grid"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, DarkBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Days of Week Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weekDays.forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Grid Rows (7 Columns)
            val rows = days.chunked(7)
            rows.forEach { rowDays ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    rowDays.forEach { calendarDay ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            MonthlyDayCell(
                                day = calendarDay,
                                onClick = { onDayClick(calendarDay) }
                            )
                        }
                    }
                    if (rowDays.size < 7) {
                        repeat(7 - rowDays.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Day cell component for Monthly Grid.
 * Selected day gets solid CoralRed circle background with dark/white text.
 */
@Composable
fun MonthlyDayCell(
    day: CalendarDay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = CircleShape

    val (bgColor, textColor, border) = when {
        day.isSelected -> Triple(
            CoralRed,
            DarkBackground,
            null
        )
        day.isSpecialEvent -> Triple(
            DarkCellBackground,
            CoralRed,
            BorderStroke(1.5.dp, CoralRed)
        )
        day.isFaded -> Triple(
            Color.Transparent,
            Color.White.copy(alpha = 0.25f),
            null
        )
        else -> Triple(
            DarkCellBackground,
            Color.White,
            null
        )
    }

    Box(
        modifier = modifier
            .size(40.dp)
            .clip(shape)
            .background(bgColor)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(enabled = !day.isFaded, onClick = onClick)
            .testTag("day_cell_${day.dayNumber}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${day.dayNumber}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (day.isSelected || day.isSpecialEvent) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                fontSize = 14.sp
            )
            if (day.hijriDayNumber != null && !day.isFaded) {
                Text(
                    text = "${day.hijriDayNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 8.sp,
                    color = if (day.isSelected) DarkBackground.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.4f)
                )
            }
        }
    }
}

// ============================================================================
// COMPONENT 5: PRAYER TIMES SECTION
// ============================================================================

/**
 * Section displaying prayer times for the selected date underneath the calendar grid.
 */
@Composable
fun PrayerTimesSection(
    selectedDateText: String = "",
    prayerTimes: List<PrayerTimeInfo> = emptyList(),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("prayer_times_section")
    ) {
        Text(
            text = "Kohët për: $selectedDateText",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = CoralRed,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (prayerTimes.isEmpty()) {
            Text(
                text = "Nuk ka të dhëna për këtë datë",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prayer_times_missing")
            )
        } else {
            // 3x2 Grid of Prayer Times Cards
            val rows = prayerTimes.chunked(3)
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { prayer ->
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("prayer_card_${prayer.name}"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (prayer.isNext) DarkSurfaceContainer else DarkCardBackground
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (prayer.isNext) CoralRed else DarkBorderColor
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = prayer.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = prayer.time,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CoralRed
                                )
                            }
                        }
                    }
                    if (rowItems.size < 3) {
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// COMPONENT 6: VIEW A — "MUJOR" TAB VIEW
// ============================================================================

@Composable
fun MonthlyCalendarView(
    monthYearText: String = "",
    selectedDateText: String = "",
    days: List<CalendarDay> = emptyList(),
    prayerTimes: List<PrayerTimeInfo> = emptyList(),
    onPrevMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onDayClick: (CalendarDay) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_calendar_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Month Pager Header
        MonthPagerHeader(
            monthYearText = monthYearText,
            onPrevMonth = onPrevMonth,
            onNextMonth = onNextMonth
        )

        // Calendar Grid
        MonthlyCalendarGrid(
            days = days,
            onDayClick = onDayClick
        )

        // Prayer Times Section
        PrayerTimesSection(
            selectedDateText = selectedDateText,
            prayerTimes = prayerTimes
        )
    }
}

// ============================================================================
// COMPONENT 7: VIEW B — "NGJARJET" TAB VIEW
// ============================================================================

@Composable
fun EventsListView(
    monthYearText: String = "",
    events: List<IslamicEvent> = defaultIslamicEvents2026,
    onPrevMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onEventClick: (IslamicEvent) -> Unit = {},
    onCommunityClick: (IslamicEvent) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("events_list_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Month Pager Header
        MonthPagerHeader(
            monthYearText = monthYearText,
            onPrevMonth = onPrevMonth,
            onNextMonth = onNextMonth
        )

        // Events Items
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            events.forEach { event ->
                EventCardItem(
                    event = event,
                    onClick = { onEventClick(event) },
                    onCommunityClick = { onCommunityClick(event) }
                )
            }
        }
    }
}

/**
 * Event card item with sparkle icon, Coral-Red title, white dates, and "Diskuto me komunitetin" button.
 */
@Composable
fun EventCardItem(
    event: IslamicEvent,
    onClick: () -> Unit = {},
    onCommunityClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("event_card_${event.id.ifEmpty { event.title }}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, DarkBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular sparkle/star icon container
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(DarkSurfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = SparkleYellow,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CoralRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${event.gregorianDate} • ${event.hijriDate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.08f),
                thickness = 1.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // "Diskuto me komunitetin" action row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onCommunityClick)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ChatBubbleOutline,
                    contentDescription = null,
                    tint = CoralRed,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Diskuto me komunitetin",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = CoralRed
                )
            }
        }
    }
}

// ============================================================================
// COMPONENT 8: VIEW C — "DITËT" TAB VIEW
// ============================================================================

@Composable
fun DailyCalendarView(
    hijriDateText: String = "",
    gregorianDateText: String = "",
    prayerTimes: List<PrayerTimeInfo> = emptyList(),
    onPrevDay: () -> Unit = {},
    onNextDay: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_calendar_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Day Header Pager
        MonthPagerHeader(
            monthYearText = gregorianDateText,
            onPrevMonth = onPrevDay,
            onNextMonth = onNextDay
        )

        // Hijri Date Banner Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
            border = BorderStroke(1.dp, CoralRed.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "DATA HIXHRI",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f),
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = hijriDateText,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = CoralRed
                )
            }
        }

        // Full Detailed Prayer Times List
        PrayerTimesSection(
            selectedDateText = gregorianDateText,
            prayerTimes = prayerTimes
        )
    }
}

// ============================================================================
// MAIN SCREEN ASSEMBLY
// ============================================================================

/**
 * Main CalendarScreen assembling the top app bar, segmented tab selector,
 * and switching between "Ditët", "Mujor", and "Ngjarjet" tabs.
 */
@Composable
fun CalendarScreen(
    selectedDate: LocalDate,
    displayedMonth: YearMonth,
    hijriTodayText: String,
    gregorianTodayText: String,
    monthPrayerTimes: Map<LocalDate, DayPrayerTimes>,
    selectedDayPrayerTimes: DayPrayerTimes?,
    events: List<IslamicEvent> = emptyList(),
    onPrevMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onDaySelected: (LocalDate) -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onEventClick: (IslamicEvent) -> Unit = {},
    onTodayResetClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // State variable switching between 0: "Ditët", 1: "Mujor", 2: "Ngjarjet"
    var selectedTab by remember { mutableIntStateOf(1) } // Default Tab: "Mujor"

    val monthDays = remember(displayedMonth, selectedDate, events) {
        buildCalendarMonthDays(
            month = displayedMonth,
            selectedDate = selectedDate,
            eventDates = eventDatesForMonth(events, displayedMonth)
        )
    }
    val monthYearText = remember(displayedMonth) { formatMonthYear(displayedMonth) }
    val selectedDateText = remember(selectedDate) { formatGregorianDate(selectedDate) }
    val resolvedDayPrayerTimes = resolveDayPrayerTimes(
        selectedDate = selectedDate,
        monthPrayerTimes = monthPrayerTimes,
        fallback = selectedDayPrayerTimes
    )
    val prayerTimeInfos = remember(resolvedDayPrayerTimes) {
        toPrayerTimeInfos(resolvedDayPrayerTimes)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            CalendarTopAppBar(
                title = "Kalendari",
                onMenuClick = onSettingsClick,
                onCalendarIconClick = onTodayResetClick,
                onRefreshClick = onTodayResetClick
            )
        },
        containerColor = DarkBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(DarkBackground),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Segmented Control / Tab Row
            item {
                CalendarTabSelector(
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it }
                )
            }

            // 2. Tab Views (Animated transition or conditional switch)
            item {
                when (selectedTab) {
                    0 -> DailyCalendarView(
                        hijriDateText = hijriTodayText,
                        gregorianDateText = gregorianTodayText,
                        prayerTimes = prayerTimeInfos,
                        onPrevDay = { onDaySelected(selectedDate.minusDays(1)) },
                        onNextDay = { onDaySelected(selectedDate.plusDays(1)) }
                    )
                    1 -> MonthlyCalendarView(
                        monthYearText = monthYearText,
                        selectedDateText = selectedDateText,
                        days = monthDays,
                        prayerTimes = prayerTimeInfos,
                        onPrevMonth = onPrevMonth,
                        onNextMonth = onNextMonth,
                        onDayClick = { day ->
                            day.date?.let(onDaySelected)
                        }
                    )
                    2 -> EventsListView(
                        monthYearText = monthYearText,
                        events = events,
                        onEventClick = onEventClick
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
