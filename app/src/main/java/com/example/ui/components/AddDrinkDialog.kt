package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.BeverageType
import com.example.model.VolumeUnit
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddOrEditDrinkDialog(
    initialAmountMl: Long = 250L,
    initialBeverage: BeverageType = BeverageType.WATER,
    initialNote: String = "",
    unit: VolumeUnit,
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (amountMl: Long, beverageType: BeverageType, note: String?) -> Unit
) {
    val initialDisplay = if (unit == VolumeUnit.OZ) {
        (initialAmountMl / 29.5735).roundToInt().coerceAtLeast(1).toString()
    } else {
        initialAmountMl.toString()
    }
    var amountText by remember { mutableStateOf(initialDisplay) }
    var selectedBeverage by remember { mutableStateOf(initialBeverage) }
    var noteText by remember { mutableStateOf(initialNote) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (isEditing) "Edit Drink Entry" else "Log Custom Drink",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.length <= 5 && input.all { it.isDigit() }) {
                            amountText = input
                            errorText = null
                        }
                    },
                    label = { Text("Amount (${unit.shortLabel})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = errorText != null,
                    supportingText = errorText?.let { { Text(it) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_amount_input")
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Beverage Type",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BeverageType.entries.forEach { beverage ->
                        FilterChip(
                            selected = selectedBeverage == beverage,
                            onClick = { selectedBeverage = beverage },
                            label = { Text(beverage.label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 100) noteText = it },
                    label = { Text("Optional note (e.g. Morning workout)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drink_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rawNum = amountText.toLongOrNull()
                    if (rawNum == null || rawNum <= 0L) {
                        errorText = "Enter a positive amount"
                        return@Button
                    }
                    val amountMl = if (unit == VolumeUnit.OZ) {
                        (rawNum * 29.5735).roundToInt().toLong()
                    } else {
                        rawNum
                    }
                    if (amountMl !in 1L..5000L) {
                        errorText = "Amount must be between 1 ml and 5,000 ml"
                        return@Button
                    }
                    onConfirm(amountMl, selectedBeverage, noteText.trim().ifEmpty { null })
                },
                modifier = Modifier.testTag("confirm_drink_button")
            ) {
                Text(if (isEditing) "Save" else "Add Drink")
            }
        },
        dismissButton = {
            Row(modifier = Modifier.padding(end = 4.dp)) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
