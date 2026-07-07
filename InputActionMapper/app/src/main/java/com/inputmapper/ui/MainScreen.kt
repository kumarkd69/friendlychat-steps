package com.inputmapper.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import com.inputmapper.data.ActionMapping
import com.inputmapper.data.TriggerType
import com.inputmapper.viewmodel.ActionMappingViewModel
import com.inputmapper.viewmodel.UiEvent
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: ActionMappingViewModel) {
    val mappings by viewModel.mappings.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var editing by remember { mutableStateOf<ActionMapping?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    // Surface success as a snackbar and errors as a snackbar too (toast-like behaviour is
    // handled in the dialog for immediate save feedback).
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is UiEvent.Success -> event.message
                is UiEvent.Error -> event.message
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Action Mappings") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editing = null
                showDialog = true
            }) {
                Icon(Icons.Filled.Add, contentDescription = "Add mapping")
            }
        },
    ) { padding ->
        if (mappings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "No mappings yet. Tap + to add one.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp),
            ) {
                items(mappings, key = { it.id }) { mapping ->
                    MappingCard(
                        mapping = mapping,
                        onEdit = {
                            editing = mapping
                            showDialog = true
                        },
                        onDelete = { viewModel.deleteMapping(mapping) },
                        onToggle = { viewModel.toggleEnabled(mapping) },
                    )
                }
            }
        }
    }

    if (showDialog) {
        AddActionDialog(
            existing = editing,
            onDismiss = { showDialog = false },
            onSave = { trigger, x, y ->
                viewModel.saveMapping(
                    triggerType = trigger,
                    xText = x,
                    yText = y,
                    existingId = editing?.id ?: 0L,
                    isEnabled = editing?.isEnabled ?: true,
                )
                showDialog = false
            },
        )
    }
}

@Composable
private fun MappingCard(
    mapping: ActionMapping,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggle: () -> Unit,
) {
    val context = LocalContext.current
    val triggerLabel = when (TriggerType.fromStorage(mapping.triggerType)) {
        TriggerType.LEFT_CLICK -> "Left Click"
        TriggerType.RIGHT_CLICK -> "Right Click"
        TriggerType.MIDDLE_CLICK -> "Middle Click"
    }
    val timestamp = DateFormat.getDateFormat(context).format(Date(mapping.createdAt)) +
        " " + DateFormat.getTimeFormat(context).format(Date(mapping.createdAt))

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(triggerLabel, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("(${mapping.coordinateX}, ${mapping.coordinateY})", style = MaterialTheme.typography.bodyMedium)
                Text(timestamp, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = mapping.isEnabled, onCheckedChange = { onToggle() })
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete")
            }
        }
    }
}
