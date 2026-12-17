package com.example.myapplication

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun X01SetupScreen(
    viewModel: GameViewModel,
    onContinueToPlayers: () -> Unit,
    onBack: () -> Unit
) {
    val x01Modes = listOf(DartMode.MODE_301, DartMode.MODE_501, DartMode.MODE_701, DartMode.MODE_1001)
    var selectedMode by remember { mutableStateOf(viewModel.currentTrackedMode.takeIf { it != DartMode.CRICKET } ?: DartMode.MODE_501) }
    var selectedOut by remember { mutableStateOf(viewModel.selectedOutMode) }
    var legs by remember { mutableStateOf(viewModel.targetLegs) }
    var sets by remember { mutableStateOf(viewModel.targetSets) }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.wallpaper),
            contentDescription = "Pozadina",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.35f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("POSTAVKE X01", fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 24.dp, bottom = 20.dp))

            Text("Početni rezultat:", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                x01Modes.forEach { mode ->
                    val isSelected = selectedMode == mode
                    Button(
                        onClick = { selectedMode = mode },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text(mode.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("Vrsta izlaza (Out):", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            OutMode.entries.forEach { outMode ->
                val isSelected = selectedOut == outMode
                Button(
                    onClick = { selectedOut = outMode },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(outMode.displayName, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            NumberStepperRow(
                label = "Broj legova za set:",
                value = legs,
                onDecrement = { if (legs > 1) legs-- },
                onIncrement = { if (legs < 9) legs++ }
            )

            Spacer(modifier = Modifier.height(12.dp))
            NumberStepperRow(
                label = "Broj setova za pobjedu:",
                value = sets,
                onDecrement = { if (sets > 1) sets-- },
                onIncrement = { if (sets < 9) sets++ }
            )

            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = {
                    viewModel.currentTrackedMode = selectedMode
                    viewModel.selectedOutMode = selectedOut
                    viewModel.targetLegs = legs
                    viewModel.targetSets = sets
                    onContinueToPlayers()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("NASTAVI NA IGRAČE", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onBack) {
                Text("Natrag", fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun NumberStepperRow(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onDecrement, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(40.dp)) {
                    Text("-", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = value.toString(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                OutlinedButton(onClick = onIncrement, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(40.dp)) {
                    Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
