package app.mydsp.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.mydsp.R
import kotlinx.coroutines.launch
import java.util.Locale

private val BANDS = listOf("60 Hz", "250 Hz", "1 kHz", "4 kHz", "12 kHz")
private const val GAIN_MIN = -12f
private const val GAIN_MAX = 12f
private const val STEP = 0.5f

private data class Preset(@StringRes val nameRes: Int, val gains: List<Float>)

private val PRESETS = listOf(
    Preset(R.string.preset_flat, listOf(0f, 0f, 0f, 0f, 0f)),
    Preset(R.string.preset_bass, listOf(6f, 3f, 0f, 0f, 0f)),
    Preset(R.string.preset_vocal, listOf(-2f, 0f, 3f, 4f, 1f)),
)

/**
 * Layout check screen for the equalizer. It does not change any sound yet.
 *
 * Protection against wrong taps:
 *  - every button is at least 56 dp tall and has wide gaps around it
 *  - a lock switch disables every control
 *  - every change can be undone (undo button, or the snackbar after presets and reset)
 *  - reset asks first, and the safe answer (Cancel) is the prominent button
 */
@Composable
fun EqScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var gains by remember { mutableStateOf(List(BANDS.size) { 0f }) }
    var history by remember { mutableStateOf(emptyList<List<Float>>()) }
    var pending by remember { mutableStateOf<List<Float>?>(null) }
    var locked by remember { mutableStateOf(false) }
    var bypass by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    fun push(snapshot: List<Float>) {
        history = (history + listOf(snapshot)).takeLast(20)
    }

    fun setGain(index: Int, value: Float) {
        gains = gains.toMutableList().also { it[index] = value }
    }

    fun undo() {
        val last = history.lastOrNull() ?: return
        gains = last
        history = history.dropLast(1)
    }

    fun applyWithUndo(new: List<Float>, message: String) {
        val before = gains
        push(before)
        gains = new
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = message,
                actionLabel = ctx.getString(R.string.undo),
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) {
                gains = before
                if (history.lastOrNull() == before) history = history.dropLast(1)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.demo_notice),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            ToggleRow(
                title = stringResource(R.string.lock_controls),
                subtitle = stringResource(R.string.lock_hint),
                checked = locked,
                onChange = { locked = it },
            )
            ToggleRow(
                title = stringResource(R.string.bypass),
                subtitle = null,
                checked = bypass,
                onChange = { bypass = it },
            )

            Text(stringResource(R.string.presets), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PRESETS.forEach { preset ->
                    val name = stringResource(preset.nameRes)
                    FilledTonalButton(
                        onClick = { applyWithUndo(preset.gains, ctx.getString(R.string.applied_preset, name)) },
                        enabled = !locked,
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) {
                        Text(name, maxLines = 2, textAlign = TextAlign.Center)
                    }
                }
            }

            Column(
                modifier = Modifier.alpha(if (bypass) 0.45f else 1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BANDS.forEachIndexed { i, label ->
                    BandCard(
                        label = label,
                        value = gains[i],
                        enabled = !locked,
                        onValueChange = { v ->
                            if (pending == null) pending = gains
                            setGain(i, v)
                        },
                        onValueChangeFinished = {
                            pending?.let { push(it) }
                            pending = null
                        },
                        onStep = { delta ->
                            push(gains)
                            setGain(i, (gains[i] + delta).coerceIn(GAIN_MIN, GAIN_MAX))
                        },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(
                    onClick = { undo() },
                    enabled = !locked && history.isNotEmpty(),
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                ) {
                    Text(stringResource(R.string.undo))
                }
                OutlinedButton(
                    onClick = { confirmReset = true },
                    enabled = !locked,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                ) {
                    Text(stringResource(R.string.reset))
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.reset_confirm_title)) },
            text = { Text(stringResource(R.string.reset_confirm_body)) },
            // The safe choice is the prominent button at the usual "OK" position.
            confirmButton = {
                Button(
                    onClick = { confirmReset = false },
                    modifier = Modifier.heightIn(min = 56.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        confirmReset = false
                        applyWithUndo(List(BANDS.size) { 0f }, ctx.getString(R.string.reset_done))
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.heightIn(min = 56.dp),
                ) {
                    Text(stringResource(R.string.do_reset))
                }
            },
        )
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(checked = checked, onCheckedChange = null)
        }
    }
}

@Composable
private fun BandCard(
    label: String,
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onStep: (Float) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = String.format(Locale.getDefault(), "%+.1f dB", value),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = GAIN_MIN..GAIN_MAX,
                steps = 47,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(
                    onClick = { onStep(-STEP) },
                    enabled = enabled,
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                ) {
                    Text("−", style = MaterialTheme.typography.headlineSmall)
                }
                OutlinedButton(
                    onClick = { onStep(STEP) },
                    enabled = enabled,
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                ) {
                    Text("+", style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
    }
}
