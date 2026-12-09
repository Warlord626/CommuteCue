package com.yourco.commutecue.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yourco.commutecue.data.local.entity.CueReminder
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddCue: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("CommuteCue") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddCue) {
                Icon(Icons.Default.Add, contentDescription = "Add cue")
            }
        }
    ) { paddingValues ->
        if (reminders.isEmpty()) {
            EmptyState(modifier = Modifier.padding(paddingValues))
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                items(reminders, key = { it.id }) { reminder ->
                    CueReminderRow(
                        reminder = reminder,
                        onToggleActive = { viewModel.onToggleActive(reminder) },
                        onDelete = { viewModel.onDelete(reminder) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = "No cues yet — tap + to add your first reminder.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(32.dp)
        )
    }
}

@Composable
private fun CueReminderRow(
    reminder: CueReminder,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    ListItem(
        headlineContent = { Text(reminder.title) },
        supportingContent = {
            val radiusText = "${reminder.radiusMeters.roundToInt()} m radius"
            Text(if (reminder.note.isBlank()) radiusText else "$radiusText \u00B7 ${reminder.note}")
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = reminder.isActive, onCheckedChange = { onToggleActive() })
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete ${reminder.title}")
                }
            }
        }
    )
}
