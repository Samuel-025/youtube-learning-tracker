package com.youtubelearningtracker.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import com.youtubelearningtracker.viewmodel.VideoViewModel
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youtubelearningtracker.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: VideoViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var groqApiKey by remember { mutableStateOf("") }
    var isDarkTheme by remember {
        mutableStateOf(
            (context.resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        )
    }
    var showKeys by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { groqApiKey = viewModel.getGroqApiKey() }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(com.youtubelearningtracker.R.string.settings), fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                contentPadding = PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item {
                    // API Keys Section
                    SettingsSection("AI Provider & API Keys") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // API Key fields (Groq only; OpenAI/Anthropic have no REST client)
                            ApiKeyField("Groq API Key", groqApiKey, { groqApiKey = it; scope.launch { viewModel.saveGroqApiKey(it) } }, showKeys)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Checkbox(checked = showKeys, onCheckedChange = { showKeys = it })
                                Text(text = "Show keys", fontSize = 14.sp, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                item {
                    // Theme Section
                    SettingsSection("Appearance") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Dark Theme", fontSize = 16.sp)
                                Text(text = "Use dark mode", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = isDarkTheme, onCheckedChange = { isDarkTheme = it })
                        }
                    }
                }

                item {
                    // Data Section
                    SettingsSection("Data & Storage") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SettingsActionRow(
                                title = "Export All Data (JSON)",
                                subtitle = "Backup videos, collections, and settings (placeholder)",
                                icon = Icons.Filled.Download,
                                onClick = { /* export */ }
                            )
                            SettingsActionRow(
                                title = "Import Data (JSON)",
                                subtitle = "Restore from a previous backup (placeholder)",
                                icon = Icons.Filled.Upload,
                                onClick = { /* import */ }
                            )
                            SettingsActionRow(
                                title = "Clear All Data",
                                subtitle = "Delete all videos, collections, and settings",
                                icon = Icons.Filled.DeleteForever,
                                iconColor = MaterialTheme.colorScheme.error,
                                onClick = { showClearConfirm = true }
                            )
                        }
                    }
                }

                item {
                    // About Section
                    SettingsSection("About") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SettingsActionRow(
                                title = "Version",
                                subtitle = "0.12.0",
                                icon = Icons.Filled.Info,
                                onClick = { }
                            )
                            SettingsActionRow(
                                title = "Open Source Licenses",
                                subtitle = "View third-party licenses (placeholder)",
                                icon = Icons.Filled.Description,
                                onClick = { }
                            )
                            SettingsActionRow(
                                title = "Privacy Policy",
                                subtitle = "How your data is handled (placeholder)",
                                icon = Icons.Filled.Shield,
                                onClick = { }
                            )
                        }
                    }
                }
            }
        }
    }
    ClearAllConfirmDialog(
        visible = showClearConfirm,
        onDismiss = { showClearConfirm = false },
        onConfirm = { /* actual clear not implemented in this UI fix */ }
    )
}

@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun SettingsActionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
            Column {
                Text(text = title, fontSize = 16.sp)
                Text(text = subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ClearAllConfirmDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    if (visible) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Clear All Data", fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently delete all videos, collections, and settings. Continue?") },
            confirmButton = {
                Button(onClick = {
                    onConfirm()
                    onDismiss()
                }) {
                    Text("Clear")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onDismiss) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiKeyField(label: String, value: String, onChange: (String) -> Unit, show: Boolean) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        TextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Enter API key") },
            visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { /* copy to clipboard */ }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy")
                }
            },
            singleLine = true,
            colors = androidx.compose.material3.TextFieldDefaults.textFieldColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}
