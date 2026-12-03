package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.viewmodels.KhairPartnersViewModel

// ==========================================
// Custom Theme Color Palette (Teal & Gold)
// ==========================================
val KhairDarkBg = Color(0xFF072127)        // Dark teal background
val KhairCardBg = Color(0xFF0E2C33)        // Slightly lighter dark teal for container cards
val KhairInputBg = Color(0xFF143B43)       // Input field background
val KhairGold = Color(0xFFE5C269)          // Main gold accent color
val KhairGoldDark = Color(0xFFBFA04F)      // Darker gold accent
val KhairTealMuted = Color(0xFF82A2A7)     // Subtitle / muted text color
val KhairTealIcon = Color(0xFF4C7B83)      // Inactive icon color
val KhairDangerRed = Color(0xFFDC3545)     // Danger zone button background
val KhairRedBorder = Color(0xFF5C2328)     // Danger zone border outline

/**
 * Main Khair Partners Screen Scaffold handling navigation between 4 Bottom Tabs
 * and the Connect With Partner sub-screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhairPartnersScreen(
    onNavigateBack: () -> Unit,
    viewModel: KhairPartnersViewModel = viewModel()
) {
    val context = LocalContext.current

    // Navigation State
    var selectedTab by remember { mutableIntStateOf(0) }
    var showConnectScreen by remember { mutableStateOf(false) }

    // App User Dynamic Data (Injectable)
    var userPartnerCode by remember { mutableStateOf("M4O6Y2XR") }
    var userName by remember { mutableStateOf("M4O6Y2XR") }
    var userJoinedDate by remember { mutableStateOf("02/08/2026 - 6:11 PM") }
    var searchQuery by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = KhairDarkBg
    ) {
        if (showConnectScreen) {
            ConnectWithPartnerScreen(
                onNavigateBack = { showConnectScreen = false },
                onConnect = { code ->
                    Toast.makeText(context, "Lidhur me me sukses me kodin: $code", Toast.LENGTH_SHORT).show()
                    showConnectScreen = false
                }
            )
        } else {
            Scaffold(
                containerColor = KhairDarkBg,
                topBar = {
                    KhairTopAppBar(
                        selectedTab = selectedTab,
                        onNavigateBack = onNavigateBack,
                        onOpenConnect = { showConnectScreen = true }
                    )
                },
                bottomBar = {
                    KhairBottomNavigationBar(
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (selectedTab) {
                        0 -> KhairPartnersMainView(
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            onOpenConnect = { showConnectScreen = true }
                        )
                        1 -> GroupsView(
                            onOpenConnect = { showConnectScreen = true }
                        )
                        2 -> PartnerCodeView(
                            partnerCode = userPartnerCode,
                            onShareCode = {
                                val sendIntent = android.content.Intent().apply {
                                    action = android.content.Intent.ACTION_SEND
                                    putExtra(android.content.Intent.EXTRA_TEXT, "Kodi im i Partnerëve të Mirësisë (Khair): $userPartnerCode")
                                    type = "text/plain"
                                }
                                context.startActivity(android.content.Intent.createChooser(sendIntent, "Ndaj Kodin"))
                            }
                        )
                        3 -> ProfileView(
                            userName = userName,
                            onNameChange = { userName = it },
                            joinedDate = userJoinedDate,
                            onDeleteAccount = {
                                Toast.makeText(context, "Llogaria u fshi", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// Top Bar Component
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhairTopAppBar(
    selectedTab: Int,
    onNavigateBack: () -> Unit,
    onOpenConnect: () -> Unit
) {
    val titleText = when (selectedTab) {
        0 -> "Khair Partners"
        1 -> "Groups"
        2 -> "Khair Partners Code"
        3 -> "Profile"
        else -> "Khair Partners"
    }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = KhairDarkBg,
            titleContentColor = Color.White,
            navigationIconContentColor = KhairGold,
            actionIconContentColor = KhairGold
        ),
        title = {
            Text(
                text = titleText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = Color.White
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Mbrapa",
                    tint = KhairGold
                )
            }
        },
        actions = {
            if (selectedTab == 0) {
                IconButton(onClick = { }) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = "Statistikat",
                        tint = KhairGold
                    )
                }
                IconButton(onClick = { }) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Njoftimet",
                        tint = KhairGold
                    )
                }
                IconButton(onClick = onOpenConnect) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = "Shto Partner",
                        tint = KhairGold
                    )
                }
            } else if (selectedTab == 1) {
                IconButton(onClick = { }) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Njoftimet",
                        tint = KhairGold
                    )
                }
            }
        }
    )
}

// ==========================================
// Bottom Navigation Bar Component
// ==========================================
@Composable
fun KhairBottomNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Surface(
        color = KhairDarkBg,
        tonalElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Icons.Default.People to 0,
                Icons.Default.Groups to 1,
                Icons.Default.QrCode to 2,
                Icons.Default.Person to 3
            )

            tabs.forEach { (icon, index) ->
                val isSelected = selectedTab == index
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) KhairGold else Color.Transparent)
                        .clickable { onTabSelected(index) }
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = "Tab $index",
                        tint = if (isSelected) KhairDarkBg else KhairTealMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

// ==========================================
// TAB 0: Khair Partners Main Empty/Connected View
// ==========================================
@Composable
fun KhairPartnersMainView(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenConnect: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp)),
                placeholder = { Text("Search", color = KhairTealMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = KhairTealMuted
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = KhairInputBg,
                    unfocusedContainerColor = KhairInputBg,
                    disabledContainerColor = KhairInputBg,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            // Main Central Empty State (Image 6)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.People,
                    contentDescription = null,
                    tint = KhairGold,
                    modifier = Modifier.size(64.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "No Khair Partners Connected Yet",
                    color = KhairGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Tap the + button to add a new partner",
                    color = KhairTealMuted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Floating Action Button (QR Scanner) bottom right
        FloatingActionButton(
            onClick = onOpenConnect,
            containerColor = KhairCardBg,
            contentColor = KhairGold,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .border(1.dp, KhairGold.copy(alpha = 0.3f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.QrCodeScanner,
                contentDescription = "Scan QR",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// ==========================================
// TAB 1: Groups Screen (Images 3 & 4)
// ==========================================
@Composable
fun GroupsView(
    onOpenConnect: () -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = My Groups, 1 = Discover
    var groupSearchQuery by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        // Tab Row ("My Groups" | "Discover")
        TabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = KhairDarkBg,
            contentColor = Color.White,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedSubTab]),
                    color = KhairGold,
                    height = 2.dp
                )
            },
            divider = {}
        ) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = {
                    Text(
                        text = "My Groups",
                        color = if (selectedSubTab == 0) Color.White else KhairTealMuted,
                        fontWeight = if (selectedSubTab == 0) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 15.sp
                    )
                }
            )

            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = {
                    Text(
                        text = "Discover",
                        color = if (selectedSubTab == 1) Color.White else KhairTealMuted,
                        fontWeight = if (selectedSubTab == 1) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 15.sp
                    )
                }
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (selectedSubTab == 0) {
                // My Groups Empty State (Image 3)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = KhairTealMuted,
                        modifier = Modifier.size(64.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "No Groups Yet",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Create or join a group to get started",
                        color = KhairTealMuted,
                        fontSize = 14.sp
                    )
                }
            } else {
                // Discover Groups List (Image 4)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    // Search Bar
                    OutlinedTextField(
                        value = groupSearchQuery,
                        onValueChange = { groupSearchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp)),
                        placeholder = { Text("Search public groups ...", color = KhairTealMuted) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = KhairTealMuted
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Filter",
                                tint = KhairGold
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = KhairInputBg,
                            unfocusedContainerColor = KhairInputBg,
                            disabledContainerColor = KhairInputBg,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Group Cards List
                    val sampleGroups = listOf(
                        GroupItemData(
                            id = 1,
                            title = "Bvoir Technologies",
                            description = "Created this group to test out the Khair Partner feature fully with all cases testing",
                            members = "24/50",
                            iconBg = Color(0xFF1E3A8A)
                        ),
                        GroupItemData(
                            id = 2,
                            title = "Let's follow the path of Islam.",
                            description = "Trying to be a believer",
                            members = "16/50",
                            iconBg = Color(0xFFB45309)
                        ),
                        GroupItemData(
                            id = 3,
                            title = "Tawakkul",
                            description = "Courage comes from Faith",
                            members = "14/50",
                            iconBg = Color(0xFF0F766E)
                        ),
                        GroupItemData(
                            id = 4,
                            title = "Umatii sisters",
                            description = "Rest your soul with imaan 💖❤️",
                            members = "13/20",
                            iconBg = Color(0xFF9333EA)
                        ),
                        GroupItemData(
                            id = 5,
                            title = "Salah and Sabr",
                            description = "We're here to guard our salah and build sabr through consistency. No perfection...",
                            members = "10/10",
                            iconBg = Color(0xFF15803D)
                        ),
                        GroupItemData(
                            id = 6,
                            title = "Return to Allah (SWT)",
                            description = "Allah first in all matters.",
                            members = "7/100",
                            iconBg = Color(0xFFBE185D)
                        ),
                        GroupItemData(
                            id = 7,
                            title = "Al Ain British Academy Year 8",
                            description = "Class group for daily prayer reminders",
                            members = "18/30",
                            iconBg = Color(0xFF374151)
                        )
                    )

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        items(sampleGroups) { group ->
                            GroupCardItem(group = group)
                        }
                    }
                }
            }

            // Stacked FABs on bottom right
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Small QR FAB
                FloatingActionButton(
                    onClick = onOpenConnect,
                    containerColor = KhairCardBg,
                    contentColor = KhairGold,
                    modifier = Modifier
                        .size(44.dp)
                        .border(1.dp, KhairGold.copy(alpha = 0.3f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = "Scan QR",
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Main Gold '+' FAB
                FloatingActionButton(
                    onClick = onOpenConnect,
                    containerColor = KhairCardBg,
                    contentColor = KhairGold,
                    modifier = Modifier
                        .size(56.dp)
                        .border(1.dp, KhairGold, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create Group",
                        tint = KhairGold,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

data class GroupItemData(
    val id: Int,
    val title: String,
    val description: String,
    val members: String,
    val iconBg: Color
)

@Composable
fun GroupCardItem(group: GroupItemData) {
    Card(
        colors = CardDefaults.cardColors(containerColor = KhairCardBg),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Group Avatar Icon
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(group.iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.title,
                        color = KhairGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = "Public",
                        tint = KhairTealMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = group.description,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Stats / Badges Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = null,
                            tint = KhairTealMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = group.members,
                            color = KhairTealMuted,
                            fontSize = 12.sp
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = KhairTealMuted,
                        modifier = Modifier.size(14.dp)
                    )

                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = KhairTealMuted,
                        modifier = Modifier.size(14.dp)
                    )

                    Text(
                        text = ":: +2",
                        color = KhairTealMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

// ==========================================
// TAB 2: Khair Partners Code Screen (Image 2)
// ==========================================
@Composable
fun PartnerCodeView(
    partnerCode: String,
    onShareCode: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Your Khair Partners Code",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Large Code Display + Copy Icon
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .clickable {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Partner Code", partnerCode))
                    Toast.makeText(context, "Kodi u kopjua: $partnerCode", Toast.LENGTH_SHORT).show()
                }
                .padding(8.dp)
        ) {
            Text(
                text = partnerCode,
                color = KhairGold,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.width(10.dp))

            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Kopjo Kodin",
                tint = KhairGold,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Custom Gold Stylized QR Code Component
        GoldQrCodeCanvas(
            modifier = Modifier
                .size(220.dp)
                .clip(RoundedCornerShape(12.dp))
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Instructional Text
        Text(
            text = "Your Khair Partners Code. You Can Share With Trustworthy Family And Friends If You Want To Support And Motivate Each Other By Sharing Prayer, And Dhikr Stats In A Privacy-Centric Way—In Order To Hold Each Other Accountable In Your Daily Ibadah",
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 13.5.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Gold Share Code Button
        Button(
            onClick = onShareCode,
            colors = ButtonDefaults.buttonColors(
                containerColor = KhairGold,
                contentColor = KhairDarkBg
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = "Share Code",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

/**
 * Custom Canvas drawing a Gold QR code with finder patterns matching Image 2
 */
@Composable
fun GoldQrCodeCanvas(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val matrixSize = 21
        val moduleWidth = width / matrixSize
        val moduleHeight = height / matrixSize

        // Draw Dark Background
        drawRect(color = KhairDarkBg, size = size)

        // Seeded QR modules representation
        val qrGrid = arrayOf(
            "11111110010101111111",
            "10000010110011000001",
            "10111010011101011101",
            "10111010100101011101",
            "10111010111001011101",
            "10000010101011000001",
            "11111110101011111111",
            "00000000110100000000",
            "10110101001110110101",
            "01001000100100100110",
            "11010111011011010101",
            "00000000100100000000",
            "11111110010111111111",
            "10000010111010000001",
            "10111010000101011101",
            "10111010110001011101",
            "10111010011101011101",
            "10000010100101000001",
            "11111110110101111111"
        )

        for (row in qrGrid.indices) {
            for (col in qrGrid[row].indices) {
                if (qrGrid[row][col] == '1') {
                    drawRect(
                        color = KhairGold,
                        topLeft = Offset(col * moduleWidth, row * moduleHeight),
                        size = Size(moduleWidth * 0.9f, moduleHeight * 0.9f)
                    )
                }
            }
        }
    }
}

// ==========================================
// TAB 3: Profile Screen (Images 0 & 1)
// ==========================================
@Composable
fun ProfileView(
    userName: String,
    onNameChange: (String) -> Unit,
    joinedDate: String,
    onDeleteAccount: () -> Unit
) {
    val context = LocalContext.current
    var editableName by remember { mutableStateOf(userName) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Main Profile Card (Image 0/1)
        Card(
            colors = CardDefaults.cardColors(containerColor = KhairCardBg),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Avatar Upload Circle with Camera Overlay Badge
                Box(
                    modifier = Modifier.size(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(1.dp, KhairGold.copy(alpha = 0.6f), CircleShape)
                            .background(KhairInputBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = KhairGold,
                            modifier = Modifier.size(56.dp)
                        )
                    }

                    // Camera Icon Overlay Badge
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(KhairGold)
                            .clickable {
                                Toast.makeText(context, "Shto fotografi profili", Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Upload Avatar",
                            tint = KhairDarkBg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Upload Avatar (Optional)",
                    color = KhairTealMuted,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Name TextField + Checkmark Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = editableName,
                        onValueChange = {
                            editableName = it
                            onNameChange(it)
                        },
                        label = { Text("Name", color = KhairGold) },
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp)),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = KhairInputBg,
                            unfocusedContainerColor = KhairInputBg,
                            disabledContainerColor = KhairInputBg,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KhairGoldDark)
                            .clickable {
                                Toast.makeText(context, "Emri u ruajt!", Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Save Name",
                            tint = KhairDarkBg,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Joined Date Row
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = KhairTealMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Joined: $joinedDate",
                        color = KhairTealMuted,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(16.dp))

                // Help Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = null,
                        tint = KhairGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Help",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Feature Guide Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = KhairInputBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            Toast.makeText(context, "Uhap udhëzuesi i veçorive", Toast.LENGTH_SHORT).show()
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(KhairCardBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = KhairGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Feature Guide",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Learn how to use Khair Partners",
                                color = KhairTealMuted,
                                fontSize = 12.sp
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = KhairTealMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Danger Zone Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFE57373),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Danger zone",
                        color = Color(0xFFE57373),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Delete Account Container Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, KhairRedBorder, RoundedCornerShape(12.dp))
                        .background(KhairInputBg)
                        .padding(12.dp)
                ) {
                    Button(
                        onClick = onDeleteAccount,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KhairDangerRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Delete Account",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Words of Inspiration Section (Image 1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = KhairGold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Words of inspiration",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quoted Inspiration Card
        Card(
            colors = CardDefaults.cardColors(containerColor = KhairCardBg),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "True goodness is when your [good] deeds are plenty and when you compete to worship your Lord.",
                    color = Color.White,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Ali ibn Abi Talib (RA)",
                    color = KhairGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quote Pagination Dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(5) { index ->
                if (index == 2) {
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(KhairGold)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(KhairTealMuted.copy(alpha = 0.4f))
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ==========================================
// SUB-SCREEN: Connect With Partner Screen (Image 5)
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectWithPartnerScreen(
    onNavigateBack: () -> Unit,
    onConnect: (String) -> Unit
) {
    var codeInput by remember { mutableStateOf("") }

    Scaffold(
        containerColor = KhairDarkBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = KhairDarkBg,
                    titleContentColor = Color.White,
                    navigationIconContentColor = KhairGold
                ),
                title = {
                    Text(
                        text = "Connect With Partner",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Mbrapa",
                            tint = KhairGold
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // Central Graphic Person Add Icon in Gold
            Icon(
                imageVector = Icons.Default.PersonAdd,
                contentDescription = null,
                tint = KhairGold,
                modifier = Modifier.size(80.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Enter Partner Code",
                color = KhairGold,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Enter The 8-Character Code To Connect With Your Partner",
                color = KhairTealMuted,
                fontSize = 13.sp,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            // 8-Character Code Input Field
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { if (it.length <= 8) codeInput = it.uppercase() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)),
                    placeholder = {
                        Text(
                            text = "e . g .  A B 1 2 C D 3 4",
                            color = KhairTealMuted.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = KhairInputBg,
                        unfocusedContainerColor = KhairInputBg,
                        disabledContainerColor = KhairInputBg,
                        focusedBorderColor = KhairGold,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${codeInput.length}/8",
                    color = KhairTealMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.End)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Gold Connect Button
            Button(
                onClick = { if (codeInput.isNotEmpty()) onConnect(codeInput) },
                enabled = codeInput.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KhairGold,
                    contentColor = KhairDarkBg,
                    disabledContainerColor = KhairGold.copy(alpha = 0.4f),
                    disabledContentColor = KhairDarkBg.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "Connect",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Secondary Outlined "Scan QR Code" Button
            OutlinedButton(
                onClick = { /* Simulated QR Code Scanner */ },
                border = androidx.compose.foundation.BorderStroke(1.dp, KhairGold),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = KhairGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Scan QR Code",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            }
        }
    }
}
