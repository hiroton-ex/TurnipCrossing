package com.example.turnipcrossing.ui.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.example.turnipcrossing.BuildConfig
import com.example.turnipcrossing.R
import com.example.turnipcrossing.TurnipApplication
import com.example.turnipcrossing.data.DataArchive
import com.example.turnipcrossing.data.SettingsStore
import com.example.turnipcrossing.data.ThemeMode
import com.example.turnipcrossing.ui.export.openLink
import com.example.turnipcrossing.ui.export.shareFile
import kotlinx.coroutines.launch
import com.example.turnipcrossing.ui.common.TurnipScreen
import com.example.turnipcrossing.ui.theme.AccentChoices
import com.example.turnipcrossing.ui.theme.dynamicAccentAvailable

@Composable
fun SettingsScreen(onManageGuide: () -> Unit, onDataReset: () -> Unit) {
    val context = LocalContext.current
    val container = (context.applicationContext as TurnipApplication).container
    val store = container.settings
    val settings by store.flow.collectAsState()
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    var resetOpen by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf(false) }
    var languageOpen by remember { mutableStateOf(false) }
    var customOpen by remember { mutableStateOf(false) }
    val languages = listOf(
        "" to stringResource(R.string.language_system),
        "ja" to stringResource(R.string.lang_ja),
        "en" to stringResource(R.string.lang_en),
        "es" to stringResource(R.string.lang_es),
        "ko" to stringResource(R.string.lang_ko),
        "zh-CN" to stringResource(R.string.lang_zh_cn),
        "zh-TW" to stringResource(R.string.lang_zh_tw),
    )
    TurnipScreen(title = stringResource(R.string.settings)) { padding ->
        Column(
            padding.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.theme))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip(stringResource(R.string.theme_system), settings.theme == ThemeMode.SYSTEM) {
                    store.setTheme(ThemeMode.SYSTEM)
                }
                ThemeChip(stringResource(R.string.theme_light), settings.theme == ThemeMode.LIGHT) {
                    store.setTheme(ThemeMode.LIGHT)
                }
                ThemeChip(stringResource(R.string.theme_dark), settings.theme == ThemeMode.DARK) {
                    store.setTheme(ThemeMode.DARK)
                }
            }
            Text(stringResource(R.string.accent_color))
            val dynamicSelected = dynamicAccentAvailable() && settings.accentId == SettingsStore.ACCENT_DYNAMIC
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (dynamicAccentAvailable()) {
                    ThemeChip(
                        stringResource(R.string.accent_dynamic),
                        dynamicSelected,
                    ) { store.setAccent(SettingsStore.ACCENT_DYNAMIC) }
                }
                ThemeChip(
                    stringResource(R.string.accent_custom),
                    settings.accentId == SettingsStore.ACCENT_CUSTOM,
                ) { customOpen = true }
            }
            if (!dynamicSelected) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AccentChoices.forEach { choice ->
                        AccentSwatch(
                            color = choice.color,
                            selected = settings.accentId == choice.id,
                            onClick = { store.setAccent(choice.id) },
                        )
                    }
                    AccentSwatch(
                        color = Color(settings.accentArgb),
                        selected = settings.accentId == SettingsStore.ACCENT_CUSTOM,
                        onClick = { customOpen = true },
                    )
                }
            }
            OutlinedButton(onClick = { languageOpen = true }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.language) + ": " +
                        (languages.firstOrNull { it.first == settings.language }?.second
                            ?: stringResource(R.string.language_system)),
                )
            }
            HorizontalDivider()
            Text(stringResource(R.string.features), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.features_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SettingSwitch(stringResource(R.string.show_visits), settings.showVisits, store::setShowVisits)
            SettingSwitch(stringResource(R.string.show_guide), settings.showGuide, store::setShowGuide)
            SettingSwitch(stringResource(R.string.show_location), settings.showLocation, store::setShowLocation)
            SettingSwitch(stringResource(R.string.show_memo), settings.showMemo, store::setShowMemo)
            SettingSwitch(stringResource(R.string.show_game_date), settings.showGameDate, store::setShowGameDate)
            SettingSwitch(stringResource(R.string.show_screenshots), settings.showScreenshots, store::setShowScreenshots)
            SettingSwitch(stringResource(R.string.show_island_player), settings.showIslandPlayer, store::setShowIslandPlayer)
            SettingSwitch(stringResource(R.string.show_x), settings.showX, store::setShowX)
            HorizontalDivider()
            OutlinedButton(onClick = onManageGuide, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.manage_guide))
            }
            HorizontalDivider()
            Text(stringResource(R.string.backup), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.backup_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = {
                    if (exporting) return@OutlinedButton
                    exporting = true
                    scope.launch {
                        val file = runCatching { DataArchive(container.context, container).export() }.getOrNull()
                        exporting = false
                        if (file == null) {
                            Toast.makeText(context, R.string.backup_failed, Toast.LENGTH_SHORT).show()
                        } else {
                            shareFile(context, file, "application/zip")
                        }
                    }
                },
                enabled = !exporting,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.export_backup)) }
            HorizontalDivider()
            Text(stringResource(R.string.reset_data), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.reset_data_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = { resetOpen = true },
                enabled = !resetting && !exporting,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.reset_data)) }
            HorizontalDivider()
            Text(stringResource(R.string.about), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.about_body))
            Text(stringResource(R.string.version_label, BuildConfig.VERSION_NAME))
            OutlinedButton(
                onClick = { openLink(context, "https://github.com/hiroton-ex/TurnipCrossing/releases") },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.check_updates)) }
            Text(
                stringResource(R.string.local_only),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            Text(stringResource(R.string.author), style = MaterialTheme.typography.titleMedium)
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.author_icon),
                    contentDescription = stringResource(R.string.author_name),
                    modifier = Modifier.size(96.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
                Text(stringResource(R.string.author_name), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { openLink(context, "https://x.com/hiroton_ex") }) {
                        Text(stringResource(R.string.author_x))
                    }
                    OutlinedButton(onClick = { openLink(context, "https://github.com/hiroton-ex") }) {
                        Text(stringResource(R.string.author_github))
                    }
                }
            }
        }
    }
    if (resetOpen) {
        AlertDialog(
            onDismissRequest = { if (!resetting) resetOpen = false },
            title = { Text(stringResource(R.string.reset_data)) },
            text = { Text(stringResource(R.string.reset_data_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (resetting) return@TextButton
                        resetting = true
                        scope.launch {
                            val ok = runCatching { container.clearUserData() }.isSuccess
                            resetting = false
                            resetOpen = false
                            if (ok) {
                                onDataReset()
                                store.reset()
                            } else {
                                Toast.makeText(context, R.string.reset_failed, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = !resetting,
                ) { Text(stringResource(R.string.reset_action)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { resetOpen = false },
                    enabled = !resetting,
                ) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (customOpen) {
        CustomAccentDialog(
            initial = Color(settings.accentArgb),
            onDismiss = { customOpen = false },
            onConfirm = { color ->
                store.setCustomAccent(color.toArgb())
                customOpen = false
            },
        )
    }
    if (languageOpen) {
        AlertDialog(
            onDismissRequest = { languageOpen = false },
            title = { Text(stringResource(R.string.language)) },
            text = {
                Column {
                    languages.forEach { (tag, label) ->
                        TextButton(onClick = {
                            store.setLanguage(tag)
                            languageOpen = false
                        }) { Text(label) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { languageOpen = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }
}

@Composable
private fun ThemeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun AccentSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize().padding(if (selected) 5.dp else 0.dp)) {
            drawCircle(color)
        }
    }
}

private val AccentPalette = listOf(
    0xFF2F7D4A, 0xFF1B5E20, 0xFF43A047, 0xFF7CB342, 0xFF00897B, 0xFF00695C,
    0xFF1F6F8B, 0xFF1565C0, 0xFF0277BD, 0xFF039BE5, 0xFF3949AB, 0xFF5E35B1,
    0xFF7B5EA7, 0xFF8E24AA, 0xFFC44B6A, 0xFFD81B60, 0xFFE53935, 0xFFC62828,
    0xFFE07A2F, 0xFFFB8C00, 0xFFF9A825, 0xFF8A5A3B, 0xFF6D4C41, 0xFF546E7A,
).map { Color(it) }

private fun formatHex(color: Color): String = "#%06X".format(color.toArgb() and 0xFFFFFF)

private fun parseHexColor(raw: String): Color? {
    val hex = raw.trim().removePrefix("#")
    val rgb = when (hex.length) {
        3 -> hex.map { "$it$it" }.joinToString("")
        6 -> hex
        8 -> hex.takeLast(6)
        else -> return null
    }
    if (rgb.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' }) return null
    return Color((0xFF000000L or rgb.toLong(16)).toInt())
}

private fun hsvOf(color: Color): FloatArray =
    FloatArray(3).also { android.graphics.Color.colorToHSV(color.toArgb(), it) }

@Composable
private fun CustomAccentDialog(initial: Color, onDismiss: () -> Unit, onConfirm: (Color) -> Unit) {
    val start = remember(initial) { hsvOf(initial) }
    var hue by remember { mutableStateOf(start[0]) }
    var saturation by remember { mutableStateOf(start[1]) }
    var value by remember { mutableStateOf(start[2]) }
    var hex by remember { mutableStateOf(formatHex(initial)) }
    val preview = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value)))
    val hexColor = parseHexColor(hex)
    fun applyColor(color: Color) {
        val hsv = hsvOf(color)
        hue = hsv[0]
        saturation = hsv[1]
        value = hsv[2]
        hex = formatHex(color)
    }
    fun applySliders(nextHue: Float = hue, nextSaturation: Float = saturation, nextValue: Float = value) {
        hue = nextHue
        saturation = nextSaturation
        value = nextValue
        hex = formatHex(Color(android.graphics.Color.HSVToColor(floatArrayOf(nextHue, nextSaturation, nextValue))))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.accent_custom_title)) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.size(48.dp)) { drawCircle(preview) }
                }
                Text(stringResource(R.string.accent_palette))
                AccentPalette.chunked(6).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        row.forEach { color ->
                            AccentSwatch(
                                color = color,
                                selected = formatHex(color) == formatHex(preview),
                                onClick = { applyColor(color) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = hex,
                    onValueChange = { typed ->
                        hex = typed
                        parseHexColor(typed)?.let { color ->
                            val hsv = hsvOf(color)
                            hue = hsv[0]
                            saturation = hsv[1]
                            value = hsv[2]
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = hexColor == null,
                    label = { Text(stringResource(R.string.accent_color_code)) },
                    placeholder = { Text("#2F7D4A") },
                    supportingText = {
                        if (hexColor == null) Text(stringResource(R.string.accent_color_code_invalid))
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii,
                    ),
                )
                Text(stringResource(R.string.accent_hue))
                androidx.compose.material3.Slider(
                    value = hue,
                    onValueChange = { applySliders(nextHue = it) },
                    valueRange = 0f..360f,
                )
                Text(stringResource(R.string.accent_saturation))
                androidx.compose.material3.Slider(
                    value = saturation,
                    onValueChange = { applySliders(nextSaturation = it) },
                    valueRange = 0f..1f,
                )
                Text(stringResource(R.string.accent_brightness))
                androidx.compose.material3.Slider(
                    value = value,
                    onValueChange = { applySliders(nextValue = it) },
                    valueRange = 0f..1f,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(hexColor ?: preview) },
                enabled = hexColor != null,
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
