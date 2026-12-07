package com.example.motonav.ui.screens.bike

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.motonav.data.model.Bike
import com.example.motonav.di.AppModule
import com.example.motonav.navigation.Screen
import com.example.motonav.ui.components.MotoEnvironment
import com.example.motonav.ui.components.MotoNavEnvironmentBackground
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.CardBorderColor
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.ErrorRed
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoBlueAccent
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoOrange
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoSurfaceVariant
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.ScenicGreen
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.TextSecondary
import com.example.motonav.viewmodel.ProfileViewModel
import kotlinx.coroutines.delay

@Composable
fun BikeGarageScreen(
    navController: NavController,
    viewModel: ProfileViewModel
) {
    val bikes by viewModel.bikes.collectAsState()
    val isLoadingBikes by viewModel.isLoadingBikes.collectAsState()
    val garageMessage by viewModel.garageMessage.collectAsState()
    val garageError by viewModel.garageError.collectAsState()

    var bikePendingDelete by remember { mutableStateOf<Bike?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    LaunchedEffect(garageMessage, garageError) {
        if (garageMessage != null || garageError != null) {
            delay(3000)
            viewModel.clearGarageFeedback()
        }
    }

    // Delete Confirmation Dialog
    bikePendingDelete?.let { targetBike ->
        AlertDialog(
            onDismissRequest = { bikePendingDelete = null },
            containerColor = MotoCardBackground,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = "Delete ${targetBike.make} ${targetBike.model}?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = "This will permanently remove this motorcycle from your garage.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteBike(targetBike.id)
                        bikePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { bikePendingDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    MotoNavEnvironmentBackground(
        environment = MotoEnvironment.UNKNOWN,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Cockpit Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MotoSurfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Motorcycle Garage",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (bikes.isEmpty()) "No bikes added yet" else "${bikes.size} saved bike${if (bikes.size == 1) "" else "s"}",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .motoLightGlow(RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(MotoBlueAccent)
                        .clickable {
                            viewModel.prepareAddBike()
                            navController.navigate(Screen.AddEditBike.route)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Bike",
                            tint = MotoOnAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Add Bike",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MotoOnAccent
                        )
                    }
                }
            }

            // Success / Error Feedback Banners
            garageMessage?.let { msg ->
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ScenicGreen.copy(alpha = 0.15f))
                        .border(1.dp, ScenicGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(text = msg, color = ScenicGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            garageError?.let { err ->
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ErrorRed.copy(alpha = 0.15f))
                        .border(1.dp, ErrorRed.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(text = err, color = ErrorRed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                isLoadingBikes && bikes.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MotoBlueAccent)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Loading garage...",
                                fontSize = 14.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }

                bikes.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, CardBorderColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(MotoSurfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.TwoWheeler,
                                        contentDescription = null,
                                        tint = MotoBlueAccent,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Your Garage is empty",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "No bikes added yet. Add your motorcycle to unlock Fuel System AI range & cost predictions.",
                                    fontSize = 13.sp,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = {
                                        viewModel.prepareAddBike()
                                        navController.navigate(Screen.AddEditBike.route)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MotoBlueAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .motoLightGlow(RoundedCornerShape(12.dp))
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = MotoOnAccent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Add Bike", color = MotoOnAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(bikes, key = { it.id }) { bike ->
                            BikeCard(
                                bike = bike,
                                onEdit = {
                                    viewModel.prepareEditBike(bike)
                                    navController.navigate(Screen.AddEditBike.route)
                                },
                                onDelete = { bikePendingDelete = bike },
                                onSelectForFuelAi = {
                                    viewModel.setDefaultBike(bike.id)
                                    AppModule.provideFuelViewModel().selectBike(bike)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BikeCard(
    bike: Bike,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSelectForFuelAi: () -> Unit
) {
    val estimatedRangeKm = (bike.mileageKmpl * bike.fuelTankCapacityLitres).toInt()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (bike.isDefault) 1.5.dp else 1.dp,
            color = if (bike.isDefault) MotoBlueAccent else CardBorderColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MotoSurfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bike.imageUri.isNotBlank()) {
                            AsyncImage(
                                model = bike.imageUri,
                                contentDescription = "${bike.make} ${bike.model}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                Icons.Default.TwoWheeler,
                                contentDescription = null,
                                tint = MotoOrange,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${bike.make} ${bike.model}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            if (bike.isDefault) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ScenicGreen.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "PRIMARY",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ScenicGreen
                                    )
                                }
                            }
                        }
                        val yearText = bike.year?.let { "$it Model • " } ?: ""
                        val regText = if (bike.registrationNumber.isNotBlank()) " • ${bike.registrationNumber}" else ""
                        Text(
                            text = "$yearText${bike.engineCc} cc$regText",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Bike",
                            tint = MotoBlueAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete Bike",
                            tint = ErrorRed.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Telemetry Spec Badges Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BikeSpecBadge(
                    icon = Icons.Default.Speed,
                    iconTint = MotoOrange,
                    label = "Mileage",
                    value = "${bike.mileageKmpl} km/L",
                    valueColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                BikeSpecBadge(
                    icon = Icons.Default.LocalGasStation,
                    iconTint = MotoOrange,
                    label = "Tank",
                    value = "${bike.fuelTankCapacityLitres} L",
                    valueColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                BikeSpecBadge(
                    icon = Icons.Default.CheckCircle,
                    iconTint = ScenicGreen,
                    label = "Est. Range",
                    value = "$estimatedRangeKm km",
                    valueColor = ScenicGreen,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!bike.isDefault) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onSelectForFuelAi,
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MotoBlueAccent.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "Use as Primary & Fuel AI Bike",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MotoBlueAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun BikeSpecBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MotoSurfaceVariant)
            .border(1.dp, CardBorderColor, RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 10.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(label, fontSize = 9.sp, color = TextSecondary)
            }
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}
