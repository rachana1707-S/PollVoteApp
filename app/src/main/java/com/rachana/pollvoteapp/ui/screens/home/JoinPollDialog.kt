package com.rachana.pollvoteapp.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.rachana.pollvoteapp.domain.PollLinks
import com.rachana.pollvoteapp.ui.components.AppTextField

/** Lets users open a shared poll by pasting its link (or the whole share message). */
@Composable
fun JoinPollDialog(
    onDismiss: () -> Unit,
    onJoin: (pollId: String, accessCode: String?) -> Unit
) {
    var text by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    fun submit() {
        val parsed = PollLinks.parse(text)
        if (parsed == null) {
            error = "Paste a link that starts with pollvote://poll/"
        } else {
            onDismiss()
            onJoin(parsed.pollId, parsed.accessCode)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { androidx.compose.material3.Icon(Icons.Outlined.Link, contentDescription = null) },
        title = { Text("Join with link") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Paste the poll link or the whole message you received.",
                    style = MaterialTheme.typography.bodyMedium
                )
                AppTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    label = "Poll link",
                    error = error,
                    singleLine = false,
                    imeAction = ImeAction.Done,
                    onImeAction = ::submit
                )
            }
        },
        confirmButton = { TextButton(onClick = ::submit) { Text("Open poll") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
