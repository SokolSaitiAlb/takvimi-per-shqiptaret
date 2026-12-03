package com.example.ui.screens.setup

import android.location.Address
import android.location.Geocoder
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OnboardingColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualLocationSearchScreen(
    onLocationSelected: (Address) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Address>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    val searchLocation = {
        if (searchQuery.isNotBlank()) {
            isSearching = true
            keyboardController?.hide()
            coroutineScope.launch {
                try {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    val addresses = withContext(Dispatchers.IO) {
                        geocoder.getFromLocationName(searchQuery, 10)
                    }
                    searchResults = addresses ?: emptyList()
                } catch (e: Exception) {
                    searchResults = emptyList()
                } finally {
                    isSearching = false
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search Location", color = OnboardingColors.TextGold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = OnboardingColors.PrimaryGold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color(0xFF03191D)
                )
            )
        },
        modifier = modifier
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OnboardingColors.BackgroundGradient)
                .padding(padding)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Enter city or town", color = OnboardingColors.TextMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { searchLocation() }),
                trailingIcon = {
                    IconButton(onClick = searchLocation) {
                        Icon(Icons.Default.Search, contentDescription = "Search", tint = OnboardingColors.PrimaryGold)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OnboardingColors.PrimaryGold,
                    unfocusedBorderColor = OnboardingColors.GoldBorder,
                    focusedTextColor = OnboardingColors.TextWhite,
                    unfocusedTextColor = OnboardingColors.TextLightGray,
                    cursorColor = OnboardingColors.PrimaryGold
                )
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            if (isSearching) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OnboardingColors.PrimaryGold)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(searchResults) { address ->
                        val addressText = listOfNotNull(
                            address.locality ?: address.subAdminArea,
                            address.adminArea,
                            address.countryName
                        ).joinToString(", ")
                        
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF03191D))
                                .clickable { onLocationSelected(address) }
                                .padding(16.dp)
                        ) {
                            Text(
                                text = addressText.ifEmpty { "Unknown Location" },
                                color = OnboardingColors.TextLightGray,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
