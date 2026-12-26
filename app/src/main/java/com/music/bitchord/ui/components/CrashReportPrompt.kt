package com.music.bitchord.ui.components

import android.content.Intent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.music.bitchord.data.CrashNote

/** Offers the last crash's report, once, the next time the app opens. */
@Composable
fun CrashReportPrompt() {
    val context = LocalContext.current
    var note by remember { mutableStateOf(CrashNote.take(context)) }
    val report = note ?: return
    AlertDialog(
        onDismissRequest = { note = null },
        title = { Text("Audiomix closed unexpectedly") },
        text = { Text("The reason was saved on your phone. Share it so it can be fixed.") },
        confirmButton = {
            TextButton(onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report)
                runCatching { context.startActivity(Intent.createChooser(send, "Share crash report")) }
                note = null
            }) { Text("Share report") }
        },
        dismissButton = { TextButton(onClick = { note = null }) { Text("Not now") } },
    )
}
