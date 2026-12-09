package com.youtubelearningtracker.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var groqApiKey by remember { mutableStateOf("") }
    var openaiApiKey by remember { mutableStateOf("") }
    var anthropicApiKey by remember { mutableStateOf("") }
    var aiProvider by remember { mutableStateOf("groq") }
    var isDarkTheme by remember { mutableStateOf(false) }
    var showKeys by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(com.youtubelearningtracker.R.string.settings), fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(androidx.compose.material.icons.filled.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                items(1) {
                    // API Keys Section
                    SettingsSection("AI Provider & API Keys") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Provider selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(text = "Provider:", fontSize = 16.sp, modifier = Modifier.padding(top = 4.dp))
                                androidx.compose.material3.DropdownMenuButton(
                                    text = aiProvider.uppercase(),
                                    onClick = { /* show menu */ },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    // Menu items would go here
                                }
                            }

                            // API Key fields
                            ApiKeyField("Groq API Key", groqApiKey, { groqApiKey = it }, showKeys)
                            ApiKeyField("OpenAI API Key", openaiApiKey, { openaiApiKey = it }, showKeys)
                            ApiKeyField("Anthropic API Key", anthropicApiKey, { anthropicApiKey = it }, showKeys)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Checkbox(checked = showKeys, onCheckedChange = { showKeys = it })
                                Text("Show keys", fontSize = 14.sp)
                            }
                        }
                    }
                }

                items(1) {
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

                items(1) {
                    // Data Section
                    SettingsSection("Data & Storage") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SettingsActionRow(
                                title = "Export All Data (JSON)",
                                subtitle = "Backup videos, collections, and settings",
                                icon = androidx.compose.material.icons.filled.Download,
                                onClick = { /* export */ }
                            )
                            SettingsActionRow(
                                title = "Import Data (JSON)",
                                subtitle = "Restore from a previous backup",
                                icon = androidx.compose.material.icons.filled.Upload,
                                onClick = { /* import */ }
                            )
                            SettingsActionRow(
                                title = "Clear All Data",
                                subtitle = "Delete all videos, collections, and settings",
                                icon = androidx.compose.material.icons.filled.DeleteForever,
                                iconColor = MaterialTheme.colorScheme.error,
                                onClick = { /* show confirm dialog */ }
                            )
                        }
                    }
                }

                items(1) {
                    // About Section
                    SettingsSection("About") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SettingsActionRow(
                                title = "Version",
                                subtitle = "0.12.0",
                                icon = androidx.compose.material.icons.filled.Info
                            )
                            SettingsActionRow(
                                title = "Open Source Licenses",
                                subtitle = "View third-party licenses",
                                icon = androidx.compose.material.icons.filled.Description
                            )
                            SettingsActionRow(
                                title = "Privacy Policy",
                                subtitle = "How your data is handled",
                                icon = androidx.compose.material.icons.filled.Shield
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(top = 12.dp))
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
        androidx.compose.material.icons.filled.ChevronRight(Icons.Default, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ApiKeyField(label: String, value: String, onChange: (String) -> Unit, show: Boolean) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        TextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Enter API key") },
            visualTransformation = if (show) androidx.compose.material3.VisualTransformation.None else androidx.compose.material3.PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { /* copy to clipboard */ }) {
                    Icon(androidx.compose.material.icons.filled.ContentCopy, contentDescription = "Copy")
                }
            },
            singleLine = true,
            colors = androidx.compose.material3.TextFieldDefaults.textFieldColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}
