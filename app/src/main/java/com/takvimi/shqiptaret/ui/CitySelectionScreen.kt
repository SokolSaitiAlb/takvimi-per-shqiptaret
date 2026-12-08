package com.takvimi.shqiptaret.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takvimi.shqiptaret.data.CitySelectionRepository
import com.takvimi.shqiptaret.data.PrayerRepository
import com.takvimi.shqiptaret.model.CityDataset
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySelectionScreen(
    prayerRepository: PrayerRepository,
    citySelectionRepository: CitySelectionRepository,
    onBack: () -> Unit,
    onCitySelected: (String) -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCountryFilter by remember { mutableStateOf<String?>(null) }
    
    val allCities by remember {
        mutableStateOf(
            try {
                prayerRepository.getAvailableCities()
            } catch (e: Exception) {
                emptyList()
            }
        )
    }

    val selectedCityId by citySelectionRepository.selectedCityIdFlow.collectAsState(initial = "")

    val countries = remember(allCities) {
        allCities.map { it.country }.distinct().sorted()
    }

    val filteredCities = remember(searchQuery, selectedCountryFilter, allCities) {
        allCities.filter { city ->
            val matchesQuery = searchQuery.isBlank() ||
                    city.name.contains(searchQuery, ignoreCase = true) ||
                    city.country.contains(searchQuery, ignoreCase = true) ||
                    city.id.contains(searchQuery, ignoreCase = true)

            val matchesCountry = selectedCountryFilter == null || city.country.equals(selectedCountryFilter, ignoreCase = true)

            matchesQuery && matchesCountry
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Zgjidh Qytetin", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("city_selection_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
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
            // Search field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("city_search_input"),
                placeholder = { Text("Kërko qytet ose shtet...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Pastro")
                        }
                    }
                },
                singleLine = true
            )

            // Country Filter Chips
            if (countries.size > 1) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCountryFilter == null,
                            onClick = { selectedCountryFilter = null },
                            label = { Text("Të gjitha (${allCities.size})") },
                            modifier = Modifier.testTag("filter_chip_all")
                        )
                    }
                    items(countries) { country ->
                        val count = allCities.count { it.country == country }
                        FilterChip(
                            selected = selectedCountryFilter == country,
                            onClick = {
                                selectedCountryFilter = if (selectedCountryFilter == country) null else country
                            },
                            label = { Text("$country ($count)") },
                            modifier = Modifier.testTag("filter_chip_$country")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Cities List
            if (filteredCities.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nuk u gjet asnjë qytet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredCities, key = { it.id }) { city ->
                        val isSelected = city.id.equals(selectedCityId, ignoreCase = true)
                        CityItemCard(
                            city = city,
                            isSelected = isSelected,
                            onSelect = {
                                coroutineScope.launch {
                                    citySelectionRepository.setSelectedCity(city.id)
                                    onCitySelected(city.id)
                                    onBack()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CityItemCard(
    city: CityDataset,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .testTag("city_item_${city.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationCity,
                    contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column {
                    Text(
                        text = city.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                    Text(
                        text = "${city.country} (${city.countryCode}) • ${city.timezone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Zgjedhur",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
