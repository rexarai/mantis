package com.mantis.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.mantis.ui.MantisTopBar
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(onMenuClick: () -> Unit = {}, vm: SettingsViewModel = viewModel()) {
    val name by vm.name.collectAsStateWithLifecycle()
    val maxSteps by vm.maxSteps.collectAsStateWithLifecycle()
    val isLockEnabled by vm.isLockEnabled.collectAsStateWithLifecycle()
    val isBiometricEnabled by vm.isBiometricEnabled.collectAsStateWithLifecycle()
    val memoryContent by vm.memoryContent.collectAsStateWithLifecycle()
    val memoryWordCount by vm.memoryWordCount.collectAsStateWithLifecycle()

    // Dialog visibility states.
    var showApiKeyDialog by rememberSaveable { mutableStateOf(false) }
    var showChangePinDialog by rememberSaveable { mutableStateOf(false) }
    var showClearMemoryDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        MantisTopBar(title = "Settings", onMenuClick = onMenuClick)
        HorizontalDivider()

        LazyColumn(modifier = Modifier.fillMaxSize()) {

            // ── Profile ───────────────────────────────────────────────────────

            item { SectionHeader("Profile") }
            item {
                var nameField by rememberSaveable(name) { mutableStateOf(name) }
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    OutlinedTextField(
                        value = nameField,
                        onValueChange = { nameField = it },
                        label = { Text("Your name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (nameField.trim() != name) {
                        TextButton(
                            onClick = { vm.saveName(nameField.trim()) },
                            modifier = Modifier.align(Alignment.End),
                        ) { Text("Save") }
                    }
                }
            }

            // ── AI Provider ───────────────────────────────────────────────────

            item { SectionHeader("AI Provider") }
            item {
                SettingsRow(
                    title = "Provider",
                    subtitle = vm.llmChoice.replaceFirstChar { it.uppercase() },
                )
            }
            item {
                SettingsRow(
                    title = "API Key",
                    subtitle = if (vm.hasApiKey) "Configured  ✓" else "Not set",
                    action = {
                        TextButton(onClick = { showApiKeyDialog = true }) {
                            Text("Change")
                        }
                    },
                )
            }

            // ── Agent ─────────────────────────────────────────────────────────

            item { SectionHeader("Agent") }
            item {
                var sliderValue by remember(maxSteps) { mutableFloatStateOf(maxSteps.toFloat()) }
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Max steps per task",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = sliderValue.roundToInt().toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = sliderValue,
                        onValueChange = { sliderValue = it },
                        onValueChangeFinished = { vm.saveMaxSteps(sliderValue.roundToInt()) },
                        valueRange = 10f..100f,
                        steps = 17, // steps between 10 and 100 in increments of 5
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("10", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("100", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // ── Security ──────────────────────────────────────────────────────

            item { SectionHeader("Security") }
            item {
                SettingsRow(
                    title = "App lock",
                    subtitle = if (isLockEnabled) "PIN required on open" else "Disabled",
                    action = {
                        Switch(
                            checked = isLockEnabled,
                            onCheckedChange = { vm.setLockEnabled(it) },
                        )
                    },
                )
            }
            if (isLockEnabled) {
                item {
                    SettingsRow(
                        title = "Change PIN",
                        subtitle = "Update your unlock PIN",
                        action = {
                            TextButton(onClick = { showChangePinDialog = true }) {
                                Text("Change")
                            }
                        },
                    )
                }
                item {
                    SettingsRow(
                        title = "Biometric unlock",
                        subtitle = if (isBiometricEnabled) "Fingerprint / face enabled" else "Disabled",
                        action = {
                            Switch(
                                checked = isBiometricEnabled,
                                onCheckedChange = { vm.setBiometricEnabled(it) },
                            )
                        },
                    )
                }
            }

            // ── Memory ────────────────────────────────────────────────────────

            item { SectionHeader("Memory") }
            item {
                var memoryField by rememberSaveable(memoryContent) { mutableStateOf(memoryContent) }
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$memoryWordCount / ${com.mantis.memory.MemoryManager.MAX_WORDS} words",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { showClearMemoryDialog = true }) {
                            Text("Clear", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    OutlinedTextField(
                        value = memoryField,
                        onValueChange = { memoryField = it },
                        label = { Text("User memory") },
                        minLines = 5,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (memoryField != memoryContent) {
                        TextButton(
                            onClick = { vm.saveMemory(memoryField) },
                            modifier = Modifier.align(Alignment.End),
                        ) { Text("Save") }
                    }
                }
            }

            // ── About ─────────────────────────────────────────────────────────

            item { SectionHeader("About") }
            item { SettingsRow(title = "Version", subtitle = "0.1.0") }
            item {
                SettingsRow(
                    title = "Accessibility layer",
                    subtitle = "Adapted from DroidRun (MIT)\ngithub.com/droidrun/droidrun-portal",
                )
            }
            item {
                SettingsRow(
                    title = "License",
                    subtitle = "MANTIS is open-source — MIT License",
                )
            }
            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    // ── Dialogs ───────────────────────────────────────────────────────────────

    if (showApiKeyDialog) {
        ApiKeyDialog(
            onDismiss = { showApiKeyDialog = false },
            onSave = { key ->
                vm.saveApiKey(key)
                showApiKeyDialog = false
            },
        )
    }

    if (showClearMemoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearMemoryDialog = false },
            title = { Text("Clear memory?") },
            text = { Text("All learned preferences and history will be permanently deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearMemory()
                    showClearMemoryDialog = false
                }) { Text("Clear", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearMemoryDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showChangePinDialog) {
        ChangePinDialog(
            requireOldPin = vm.hasPinSet,
            onDismiss = { showChangePinDialog = false },
            onVerifyOldPin = { vm.verifyPin(it) },
            onSave = { newPin ->
                vm.changePin(newPin)
                showChangePinDialog = false
            },
        )
    }
}

// ── Section header ────────────────────────────────────────────────────────────

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
    )
}

// ── Generic settings row ──────────────────────────────────────────────────────

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    action: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        action?.invoke()
    }
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
}

// ── API key dialog ────────────────────────────────────────────────────────────

@Composable
private fun ApiKeyDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var key by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change API Key") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste your new API key. The existing key will be replaced.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("API Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(key.trim()) },
                enabled = key.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

// ── Change PIN dialog ─────────────────────────────────────────────────────────

@Composable
private fun ChangePinDialog(
    requireOldPin: Boolean,
    onDismiss: () -> Unit,
    onVerifyOldPin: (String) -> Boolean,
    onSave: (String) -> Unit,
) {
    var oldPin by rememberSaveable { mutableStateOf("") }
    var newPin by rememberSaveable { mutableStateOf("") }
    var confirmPin by rememberSaveable { mutableStateOf("") }
    var errorMessage by rememberSaveable { mutableStateOf("") }

    val pinOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (requireOldPin) {
                    OutlinedTextField(
                        value = oldPin,
                        onValueChange = { oldPin = it; errorMessage = "" },
                        label = { Text("Current PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = pinOptions,
                        singleLine = true,
                        isError = errorMessage.contains("current", ignoreCase = true),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it; errorMessage = "" },
                    label = { Text("New PIN (4+ digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = pinOptions,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it; errorMessage = "" },
                    label = { Text("Confirm new PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = pinOptions,
                    singleLine = true,
                    isError = errorMessage.contains("match", ignoreCase = true),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMessage.isNotBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFF44336),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        requireOldPin && !onVerifyOldPin(oldPin) ->
                            errorMessage = "Incorrect current PIN"
                        newPin.length < 4 ->
                            errorMessage = "PIN must be at least 4 digits"
                        newPin != confirmPin ->
                            errorMessage = "PINs don't match"
                        else -> onSave(newPin)
                    }
                },
                enabled = newPin.isNotBlank() && confirmPin.isNotBlank() &&
                        (!requireOldPin || oldPin.isNotBlank()),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
