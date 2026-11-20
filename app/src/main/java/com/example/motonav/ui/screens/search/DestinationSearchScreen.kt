package com.example.motonav.ui.screens.search

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.motonav.navigation.Screen
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.MotoOrange
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.TextSecondary
import com.example.motonav.viewmodel.MapViewModel

@Composable
fun DestinationSearchScreen(
    navController: NavController,
    mapViewModel: MapViewModel = viewModel()
) {
    val state by mapViewModel.uiState.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current

    val executeSearch = { query: String ->
        Log.d("MotoNav", "========== MOTO NAV SEARCH ==========")
        Log.d("MotoNav", "BUTTON CLICKED")
        Log.d("MotoNav", "QUERY = $query")
        Log.d("MotoNav", "STARTING API REQUEST")
        Log.d("MotoNav", "=====================================")
        keyboardController?.hide()
        mapViewModel.performSearch(query)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MotoDarkBackground)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.navigateUp() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Search Destination", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Input Box with Actionable Search Icon Button & Enter Key Support
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { mapViewModel.onSearchQueryChanged(it) },
            placeholder = { Text("Search Chennai, Anna Nagar, Koyambedu...", color = TextSecondary) },
            leadingIcon = {
                IconButton(onClick = { executeSearch(state.searchQuery) }) {
                    Icon(Icons.Default.Search, contentDescription = "Search Button", tint = MotoOrange)
                }
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.isSearching) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MotoOrange)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { mapViewModel.onSearchQueryChanged("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary)
                        }
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { executeSearch(state.searchQuery) }),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MotoCardBackground,
                unfocusedContainerColor = MotoCardBackground,
                focusedBorderColor = MotoOrange,
                unfocusedBorderColor = MotoCardBackground,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (state.searchResults.isNotEmpty()) {
            Text(text = "Search Results (${state.searchResults.size})", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.searchResults) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                Log.d("MotoNav", "========== MOTO NAV DESTINATION ==========")
                                Log.d("MotoNav", "NAME = ${item.display_name}")
                                Log.d("MotoNav", "LAT = ${item.lat}")
                                Log.d("MotoNav", "LNG = ${item.lon}")
                                Log.d("MotoNav", "MOVING MAP CAMERA")
                                Log.d("MotoNav", "ADDING DESTINATION MARKER")
                                Log.d("MotoNav", "STARTING ROUTE")
                                Log.d("MotoNav", "==========================================")

                                mapViewModel.selectSearchResult(item)
                                navController.navigate(Screen.Map.route) {
                                    popUpTo(Screen.Map.route) { inclusive = true }
                                }
                            },
                        colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = MotoOrange)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(text = item.display_name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 2)
                                Text(text = "Lat: ${item.lat} • Lon: ${item.lon}", fontSize = 11.sp, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        } else if (!state.isSearching && state.searchQuery.length >= 3) {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(text = "No places found for '${state.searchQuery}'", fontSize = 14.sp, color = TextSecondary)
            }
        }
    }
}
