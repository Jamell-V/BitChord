package com.music.bitchord.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

private const val PREFS = "audiomix_support"
private const val KEY = "coffee_url"

/** The link people support Audiomix through. Saved on the phone; empty until it is set. */
private fun coffeeUrl(context: Context): String =
    runCatching { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: "" }.getOrDefault("")

/** The very last thing on the main Settings page: Buy me a coffee. */
@Composable
internal fun BuyMeCoffeeGroup(context: Context) {
    var url by remember { mutableStateOf(coffeeUrl(context)) }
    var editing by remember { mutableStateOf(false) }
    SettingsGroup(header = "Support") {
        SettingsRow(
            icon = Icons.Rounded.LocalCafe,
            title = "Buy me a coffee",
            subtitle = if (url.isBlank()) "Tap to add your Buy Me a Coffee link" else "Support Audiomix",
            onClick = {
                if (url.isBlank()) {
                    editing = true
                } else {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }.onFailure { Toast.makeText(context, "Couldn’t open that link", Toast.LENGTH_SHORT).show() }
                }
            },
        )
        SettingsRow(
            icon = Icons.Rounded.Edit,
            title = "Change coffee link",
            subtitle = url.ifBlank { "Not set yet" },
            onClick = { editing = true },
        )
    }
    if (editing) {
        var draft by remember { mutableStateOf(url) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Your Buy Me a Coffee link") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    placeholder = { Text("https://buymeacoffee.com/yourname") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    var link = draft.trim()
                    if (link.isNotEmpty() && !link.startsWith("http")) link = "https://$link"
                    runCatching { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, link).apply() }
                    url = link
                    editing = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } },
        )
    }
}
