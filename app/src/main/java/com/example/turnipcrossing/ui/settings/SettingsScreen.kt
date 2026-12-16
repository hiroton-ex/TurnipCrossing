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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.turnipcrossing.data.ThemeMode
import com.example.turnipcrossing.ui.export.openLink
import com.example.turnipcrossing.ui.export.shareFile
import kotlinx.coroutines.launch
import com.example.turnipcrossing.ui.common.TurnipScreen
import com.example.turnipcrossing.ui.theme.AccentChoices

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
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AccentChoices.forEach { choice ->
                    val selected = settings.accentId == choice.id
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape,
                            )
                            .clickable { store.setAccent(choice.id) },
                    ) {
                        Box(
                            Modifier
                                .padding(if (selected) 4.dp else 0.dp)
                                .fillMaxSize()
                                .clip(CircleShape)
                                .clickable { store.setAccent(choice.id) }
                                .then(Modifier),
                        )
                        androidx.compose.foundation.Canvas(Modifier.fillMaxSize().padding(if (selected) 5.dp else 0.dp)) {
                            drawCircle(choice.color)
                        }
                    }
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
