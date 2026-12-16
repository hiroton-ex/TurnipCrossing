package com.example.turnipcrossing.ui.export

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.turnipcrossing.R

@Composable
fun ExportOptionsDialog(
    onDismiss: () -> Unit,
    onConfirm: (ExportStyle) -> Unit,
) {
    var dark by rememberSaveable { mutableStateOf(false) }
    var landscape by rememberSaveable { mutableStateOf(false) }
    var aspect by rememberSaveable { mutableStateOf(CardAspect.FOUR_THREE) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.export_options)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.theme))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !dark,
                        onClick = { dark = false },
                        label = { Text(stringResource(R.string.theme_light)) },
                    )
                    FilterChip(
                        selected = dark,
                        onClick = { dark = true },
                        label = { Text(stringResource(R.string.theme_dark)) },
                    )
                }
                Text(stringResource(R.string.export_orientation))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !landscape,
                        onClick = { landscape = false },
                        label = { Text(stringResource(R.string.export_portrait)) },
                    )
                    FilterChip(
                        selected = landscape,
                        onClick = { landscape = true },
                        label = { Text(stringResource(R.string.export_landscape)) },
                    )
                }
                Text(stringResource(R.string.export_ratio))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = aspect == CardAspect.FOUR_THREE,
                        onClick = { aspect = CardAspect.FOUR_THREE },
                        label = {
                            Text(stringResource(if (landscape) R.string.ratio_4_3 else R.string.ratio_3_4))
                        },
                    )
                    FilterChip(
                        selected = aspect == CardAspect.SIXTEEN_NINE,
                        onClick = { aspect = CardAspect.SIXTEEN_NINE },
                        label = {
                            Text(stringResource(if (landscape) R.string.ratio_16_9 else R.string.ratio_9_16))
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(ExportStyle(dark, landscape, aspect)) }) {
                Text(stringResource(R.string.share))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
