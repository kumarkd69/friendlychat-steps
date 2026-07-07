package com.inputmapper.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.inputmapper.data.ActionMapping
import com.inputmapper.data.TriggerType
import com.inputmapper.utils.CoordinateMapper

/**
 * Two-step add/edit dialog.
 *  Step 1: choose a trigger type.
 *  Step 2: enter coordinates with a live visual preview of where the tap lands.
 */
@Composable
fun AddActionDialog(
    existing: ActionMapping?,
    onDismiss: () -> Unit,
    onSave: (TriggerType, String, String) -> Unit,
) {
    var step by remember { mutableStateOf(1) }
    var trigger by remember {
        mutableStateOf(existing?.let { TriggerType.fromStorage(it.triggerType) } ?: TriggerType.LEFT_CLICK)
    }
    var xText by remember { mutableStateOf(existing?.coordinateX?.toString() ?: "") }
    var yText by remember { mutableStateOf(existing?.coordinateY?.toString() ?: "") }

    val parsed = CoordinateMapper.parse(xText, yText)
    val coordsValid = parsed != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (step == 1) "Step 1 of 2 · Choose trigger"
                else "Step 2 of 2 · Choose coordinates"
            )
        },
        text = {
            if (step == 1) {
                TriggerPicker(selected = trigger, onSelect = { trigger = it })
            } else {
                CoordinateEntry(
                    xText = xText,
                    yText = yText,
                    onXChange = { xText = it },
                    onYChange = { yText = it },
                    preview = parsed,
                )
            }
        },
        confirmButton = {
            if (step == 1) {
                TextButton(onClick = { step = 2 }) { Text("Next") }
            } else {
                TextButton(
                    enabled = coordsValid,
                    onClick = { onSave(trigger, xText, yText) },
                ) { Text("Save") }
            }
        },
        dismissButton = {
            if (step == 1) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            } else {
                TextButton(onClick = { step = 1 }) { Text("Back") }
            }
        },
    )
}

@Composable
private fun TriggerPicker(selected: TriggerType, onSelect: (TriggerType) -> Unit) {
    val options = listOf(
        TriggerType.LEFT_CLICK to "Left Click",
        TriggerType.RIGHT_CLICK to "Right Click",
        TriggerType.MIDDLE_CLICK to "Middle Click",
    )
    Column(Modifier.selectableGroup()) {
        options.forEach { (type, label) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selected == type,
                        onClick = { onSelect(type) },
                        role = Role.RadioButton,
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected == type, onClick = null)
                Text(label, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}

@Composable
private fun CoordinateEntry(
    xText: String,
    yText: String,
    onXChange: (String) -> Unit,
    onYChange: (String) -> Unit,
    preview: CoordinateMapper.Point?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = xText,
                onValueChange = { onXChange(it.filter(Char::isDigit)) },
                label = { Text("X (0–2560)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = yText,
                onValueChange = { onYChange(it.filter(Char::isDigit)) },
                label = { Text("Y (0–1440)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }

        Text("Preview", style = MaterialTheme.typography.labelMedium)
        val markerColor = MaterialTheme.colorScheme.primary
        val frameColor = MaterialTheme.colorScheme.outline
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CoordinateMapper.MAX_X.toFloat() / CoordinateMapper.MAX_Y),
        ) {
            drawRect(color = frameColor.copy(alpha = 0.4f), size = size)
            preview?.let { p ->
                val cx = p.x.toFloat() / CoordinateMapper.MAX_X * size.width
                val cy = p.y.toFloat() / CoordinateMapper.MAX_Y * size.height
                drawCircle(color = markerColor, radius = 14f, center = Offset(cx, cy))
                drawCircle(
                    color = Color.White,
                    radius = 5f,
                    center = Offset(cx, cy),
                )
            }
        }
        if (preview == null && (xText.isNotEmpty() || yText.isNotEmpty())) {
            Text(
                "Coordinates must be within 0–2560 (x) and 0–1440 (y)",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
