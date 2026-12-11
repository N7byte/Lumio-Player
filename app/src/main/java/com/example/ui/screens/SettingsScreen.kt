package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccentPreset
import com.example.data.model.AppLanguage
import com.example.data.model.BufferProfile
import com.example.data.model.LumioSettings
import com.example.data.model.LumioThemeMode
import com.example.ui.components.GlassSurface
import com.example.ui.components.LumioGlassSwitch
import com.example.ui.theme.LocalLumioTokens
import com.example.ui.theme.PoppinsFontFamily
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: LumioSettings,
    onUpdateSettings: ((LumioSettings) -> LumioSettings) -> Unit,
    onClearCache: () -> Unit,
    onExportBackup: suspend () -> String,
    onImportBackup: (String) -> Unit,
    onReplayIntro: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumioTokens.current
    val scope = rememberCoroutineScope()
    var backupJsonDialog by remember { mutableStateOf<String?>(null) }
    var pinDialog by remember { mutableStateOf(false) }
    var aboutDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        val isLandscape = maxWidth > maxHeight
        val bottomPad = if (isLandscape) 24.dp else 114.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = bottomPad),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Settings",
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    color = tokens.textPrimary
                )
            }

            item {
                SectionHeader("PLAYBACK")
                Spacer(modifier = Modifier.height(8.dp))
                GlassSurface(shape = RoundedCornerShape(26.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsToggleRow(
                            title = "Hardware decoding",
                            subtitle = "Smooth 4K/8K, HEVC, AV1",
                            checked = settings.hardwareDecoding,
                            reduceAnimations = settings.reduceAnimations,
                            tag = "toggle_hw_decoding",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(hardwareDecoding = v) } }
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Gesture controls",
                            subtitle = "Swipe seek, brightness, volume",
                            checked = settings.gestureControls,
                            reduceAnimations = settings.reduceAnimations,
                            tag = "toggle_gestures",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(gestureControls = v) } }
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Resume playback",
                            subtitle = "Continue where you stopped",
                            checked = settings.resumePlayback,
                            reduceAnimations = settings.reduceAnimations,
                            tag = "toggle_resume",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(resumePlayback = v) } }
                        )
                        GlassDivider()
                        SettingsCycleRow(
                            title = "Seek interval",
                            valueLabel = "${settings.seekIntervalSeconds}s",
                            onClick = {
                                val opts = listOf(5, 10, 15, 30)
                                val next = opts[(opts.indexOf(settings.seekIntervalSeconds) + 1) % opts.size]
                                onUpdateSettings { it.copy(seekIntervalSeconds = next) }
                            }
                        )
                        GlassDivider()
                        SettingsCycleRow(
                            title = "Buffer profile",
                            valueLabel = settings.bufferProfile.label,
                            onClick = {
                                val opts = BufferProfile.entries
                                val next = opts[(opts.indexOf(settings.bufferProfile) + 1) % opts.size]
                                onUpdateSettings { it.copy(bufferProfile = next) }
                            }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader("LOOK AND FEEL")
                Spacer(modifier = Modifier.height(8.dp))
                GlassSurface(shape = RoundedCornerShape(26.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsToggleRow(
                            title = "Ambient glow",
                            subtitle = "Frame colors light the glass UI",
                            checked = settings.ambientGlow,
                            reduceAnimations = settings.reduceAnimations,
                            tag = "toggle_ambient_glow",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(ambientGlow = v) } }
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Intro animation and sound",
                            subtitle = "Cinematic splash on launch",
                            checked = settings.introAnimationAndSound,
                            reduceAnimations = settings.reduceAnimations,
                            tag = "toggle_intro_sound",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(introAnimationAndSound = v) } }
                        )
                        GlassDivider()
                        SettingsCycleRow(
                            title = "App opening animation",
                            valueLabel = "Replay",
                            onClick = onReplayIntro
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Reduce animations",
                            subtitle = "For low-end phones",
                            checked = settings.reduceAnimations,
                            reduceAnimations = settings.reduceAnimations,
                            tag = "toggle_reduce_anim",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(reduceAnimations = v) } }
                        )
                        GlassDivider()
                        SettingsCycleRow(
                            title = "Theme",
                            valueLabel = settings.themeMode.label,
                            onClick = {
                                val opts = LumioThemeMode.entries
                                val next = opts[(opts.indexOf(settings.themeMode) + 1) % opts.size]
                                onUpdateSettings { it.copy(themeMode = next) }
                            }
                        )
                        GlassDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Accent color", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = tokens.textPrimary)
                                Text(settings.accentPreset.label, fontSize = 13.sp, color = tokens.textSecondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AccentPreset.entries.forEach { preset ->
                                    val selected = preset == settings.accentPreset
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.hex))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) tokens.textPrimary else tokens.glassBorder,
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                onUpdateSettings { it.copy(accentPreset = preset) }
                                            }
                                    )
                                }
                            }
                        }
                        GlassDivider()
                        SettingsCycleRow(
                            title = "Language",
                            valueLabel = settings.language.label,
                            onClick = {
                                val opts = AppLanguage.entries
                                val next = opts[(opts.indexOf(settings.language) + 1) % opts.size]
                                onUpdateSettings { it.copy(language = next) }
                            }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader("SYSTEM, VAULT & PRO")
                Spacer(modifier = Modifier.height(8.dp))
                GlassSurface(shape = RoundedCornerShape(26.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsToggleRow(
                            title = "Battery saver mode",
                            subtitle = "Lower blur and shader intensity",
                            checked = settings.batterySaverMode,
                            reduceAnimations = settings.reduceAnimations,
                            tag = "toggle_battery_saver",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(batterySaverMode = v) } }
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Kids mode",
                            subtitle = "Lock tools, vault, and deletion",
                            checked = settings.kidsModeEnabled,
                            reduceAnimations = settings.reduceAnimations,
                            tag = "toggle_kids_mode",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(kidsModeEnabled = v) } }
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Lumio Pro (Ad-free)",
                            subtitle = if (settings.proUnlocked) "Pro unlocked · No ads" else "Preview Pro unlock & extras",
                            checked = settings.proUnlocked,
                            reduceAnimations = settings.reduceAnimations,
                            tag = "toggle_pro_unlock",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(proUnlocked = v, showAdsBanner = !v) } }
                        )
                        GlassDivider()
                        SettingsCycleRow("Vault PIN", "••••") { pinDialog = true }
                        GlassDivider()
                        SettingsCycleRow("Backup / Restore settings", "JSON") {
                            scope.launch { backupJsonDialog = onExportBackup() }
                        }
                        GlassDivider()
                        SettingsCycleRow("Clear thumbnail & cache", "Clean", onClearCache)
                        GlassDivider()
                        SettingsCycleRow("About & Privacy Policy", "v1.0") { aboutDialog = true }
                    }
                }
            }
        }
    }

    val dialogBg = if (tokens.isLight) Color(0xFFF5F3FF) else Color(0xFF231D54)

    if (pinDialog) {
        var newPin by remember { mutableStateOf(settings.vaultPin) }
        AlertDialog(
            onDismissRequest = { pinDialog = false },
            containerColor = dialogBg,
            title = { Text("Update Vault PIN", color = tokens.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("4-6 digit PIN") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = tokens.textPrimary, unfocusedTextColor = tokens.textPrimary)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPin.length >= 4) onUpdateSettings { it.copy(vaultPin = newPin) }
                    pinDialog = false
                }) { Text("Save", color = tokens.accent) }
            },
            dismissButton = {
                TextButton(onClick = { pinDialog = false }) { Text("Cancel", color = tokens.textSecondary) }
            }
        )
    }

    backupJsonDialog?.let { exported ->
        var editableJson by remember { mutableStateOf(exported) }
        AlertDialog(
            onDismissRequest = { backupJsonDialog = null },
            containerColor = dialogBg,
            title = { Text("Settings JSON Backup", color = tokens.textPrimary) },
            text = {
                OutlinedTextField(
                    value = editableJson,
                    onValueChange = { editableJson = it },
                    maxLines = 8,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = tokens.textPrimary, unfocusedTextColor = tokens.textPrimary)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onImportBackup(editableJson)
                    backupJsonDialog = null
                }) { Text("Restore JSON", color = tokens.accent) }
            },
            dismissButton = {
                TextButton(onClick = { backupJsonDialog = null }) { Text("Close", color = tokens.textSecondary) }
            }
        )
    }

    if (aboutDialog) {
        AlertDialog(
            onDismissRequest = { aboutDialog = false },
            containerColor = dialogBg,
            title = { Text("About Lumio", color = tokens.textPrimary, fontFamily = PoppinsFontFamily) },
            text = {
                Text(
                    "Lumio Media Player v1.0\n\nEngine: Jetpack Media3 ExoPlayer & Transformer\nPrivacy: All library records, vault PIN, and local media stay strictly on your device. Photo Picker and Storage Access Framework are used without broad storage permissions.",
                    color = tokens.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { aboutDialog = false }) { Text("Done", color = tokens.accent) }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    val tokens = LocalLumioTokens.current
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp,
        color = tokens.textSecondary
    )
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    reduceAnimations: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalLumioTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = tokens.textPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 13.sp, color = tokens.textSecondary)
        }
        LumioGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            reduceAnimations = reduceAnimations
        )
    }
}

@Composable
private fun SettingsCycleRow(
    title: String,
    valueLabel: String,
    onClick: () -> Unit
) {
    val tokens = LocalLumioTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = tokens.textPrimary)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.accent.copy(alpha = 0.14f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(valueLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tokens.accent)
        }
    }
}

@Composable
private fun GlassDivider() {
    val tokens = LocalLumioTokens.current
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp),
        thickness = 1.dp,
        color = tokens.textMuted.copy(alpha = 0.18f)
    )
}
