package com.rachana.pollvoteapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import com.rachana.pollvoteapp.utils.DateTimeMath
import java.text.DateFormat
import java.util.Date

/** "End automatically" switch with date and time chips that open Material pickers. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpiryPicker(
    expiresAt: Long?,
    onExpiryChange: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    val is24Hour = android.text.format.DateFormat.is24HourFormat(LocalContext.current)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = expiresAt != null,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = { on ->
                        onExpiryChange(if (on) DateTimeMath.defaultExpiry(System.currentTimeMillis()) else null)
                    }
                )
        ) {
            Column(Modifier.weight(1f)) {
                Text("End automatically", style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (expiresAt == null) "Stays open until you close it" else "Voting stops at the chosen time",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = expiresAt != null, onCheckedChange = null, enabled = enabled)
        }
        if (expiresAt != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = { showDatePicker = true },
                    enabled = enabled,
                    label = { Text(DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(expiresAt))) },
                    leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) }
                )
                AssistChip(
                    onClick = { showTimePicker = true },
                    enabled = enabled,
                    label = { Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(expiresAt))) },
                    leadingIcon = { Icon(Icons.Outlined.Schedule, contentDescription = null) }
                )
            }
        }
        if (error != null) {
            Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }

    if (showDatePicker && expiresAt != null) {
        val todayUtc = DateTimeMath.toPickerDate(System.currentTimeMillis())
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeMath.toPickerDate(expiresAt),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= todayUtc
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { date ->
                        val (hour, minute) = DateTimeMath.hourMinute(expiresAt)
                        onExpiryChange(DateTimeMath.combine(date, hour, minute))
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker && expiresAt != null) {
        val (hour, minute) = DateTimeMath.hourMinute(expiresAt)
        val timeState = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = is24Hour)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("End time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    onExpiryChange(
                        DateTimeMath.combine(DateTimeMath.toPickerDate(expiresAt), timeState.hour, timeState.minute)
                    )
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } }
        )
    }
}
