package app.mydsp.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.mydsp.R
import app.mydsp.eq.EqFilter
import app.mydsp.eq.EqFormat
import app.mydsp.eq.EqParser
import app.mydsp.eq.EqProfile
import app.mydsp.eq.FilterType
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * EQ tab. The EQ is meant to be imported (Squiglink, PEQdb, AutoEq: Equalizer APO text),
 * so manual editing is tucked into a small, collapsed card.
 *
 * Protection against wrong taps: big buttons with wide gaps, a lock switch, undo after every
 * import or delete, and a confirmation for "delete all" whose safe answer is the prominent button.
 */
@Composable
fun EqScreen(
    profile: EqProfile,
    enabled: Boolean,
    onProfileChange: (EqProfile) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var locked by remember { mutableStateOf(false) }
    var manualOpen by remember { mutableStateOf(false) }
    var pasteOpen by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Int?>(null) } // -1 means "new filter"
    var confirmClear by remember { mutableStateOf(false) }

    fun say(message: String, undoTo: EqProfile? = null) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = message,
                actionLabel = if (undoTo != null) ctx.getString(R.string.undo) else null,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed && undoTo != null) onProfileChange(undoTo)
        }
    }

    fun change(new: EqProfile, message: String) {
        val before = profile
        onProfileChange(new)
        say(message, before)
    }

    fun importText(text: String) {
        val result = EqParser.parse(text)
        val n = result.profile.filters.size
        if (n == 0) {
            say(ctx.getString(R.string.eq_import_fail))
            return
        }
        val message = if (result.skipped > 0) {
            ctx.getString(R.string.eq_import_ok_skipped, n, result.skipped)
        } else {
            ctx.getString(R.string.eq_import_ok, n)
        }
        change(result.profile, message)
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val text = readTextFromUri(ctx, uri)
            if (text == null) say(ctx.getString(R.string.eq_file_fail)) else importText(text)
        }
    }

    fun setPreamp(value: Double) {
        val rounded = Math.round(value.coerceIn(-30.0, 12.0) * 10.0) / 10.0
        onProfileChange(profile.copy(preampDb = rounded))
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // --- Graph and on/off ---
            GlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = enabled,
                            enabled = !locked,
                            role = Role.Switch,
                            onValueChange = onEnabledChange,
                        )
                        .heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.eq_on),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (profile.filters.isEmpty()) {
                                stringResource(R.string.eq_profile_empty_title)
                            } else {
                                stringResource(
                                    R.string.eq_summary,
                                    profile.filters.size,
                                    EqFormat.num(profile.preampDb, 1),
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = enabled, onCheckedChange = null, enabled = !locked)
                }
                Spacer(Modifier.height(8.dp))
                EqGraph(
                    profile = profile,
                    active = enabled,
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(value = locked, role = Role.Switch, onValueChange = { locked = it })
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.lock_controls),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Switch(checked = locked, onCheckedChange = null)
                }
                Text(
                    stringResource(R.string.eq_demo_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // --- Import ---
            GlassCard {
                Text(
                    stringResource(R.string.eq_import_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.eq_import_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {
                            pasteText = ""
                            pasteOpen = true
                        },
                        enabled = !locked,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) {
                        Text(stringResource(R.string.eq_import_paste), textAlign = TextAlign.Center)
                    }
                    OutlinedButton(
                        onClick = { picker.launch("*/*") },
                        enabled = !locked,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) {
                        Text(stringResource(R.string.eq_import_file), textAlign = TextAlign.Center)
                    }
                }
            }

            // --- Manual adjustment (collapsed by default) ---
            GlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { manualOpen = !manualOpen }
                        .heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.eq_manual_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            stringResource(R.string.eq_filters_count, profile.filters.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(if (manualOpen) R.string.collapse else R.string.expand),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (manualOpen) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.eq_preamp),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        OutlinedButton(
                            onClick = { setPreamp(profile.preampDb - 0.5) },
                            enabled = !locked,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(width = 56.dp, height = 48.dp),
                        ) {
                            Text("−", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = String.format(Locale.getDefault(), "%+.1f dB", profile.preampDb),
                            modifier = Modifier.width(88.dp),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        OutlinedButton(
                            onClick = { setPreamp(profile.preampDb + 0.5) },
                            enabled = !locked,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(width = 56.dp, height = 48.dp),
                        ) {
                            Text("+", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    profile.filters.forEachIndexed { i, f ->
                        FilterRow(
                            f = f,
                            interactive = !locked,
                            onToggle = { on ->
                                val list = profile.filters.toMutableList()
                                list[i] = f.copy(enabled = on)
                                onProfileChange(profile.copy(filters = list))
                            },
                            onEdit = { editing = i },
                        )
                        if (i < profile.filters.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { editing = -1 },
                            enabled = !locked && profile.filters.size < EqParser.MAX_FILTERS,
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                        ) {
                            Text(stringResource(R.string.eq_add_filter), textAlign = TextAlign.Center)
                        }
                        OutlinedButton(
                            onClick = { confirmClear = true },
                            enabled = !locked && profile.filters.isNotEmpty(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                        ) {
                            Text(stringResource(R.string.eq_clear_all), textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }

    // --- Dialogs ---
    if (pasteOpen) {
        AlertDialog(
            onDismissRequest = { pasteOpen = false },
            title = { Text(stringResource(R.string.eq_import_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = { pasteText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 5,
                        maxLines = 8,
                        placeholder = {
                            Text(
                                stringResource(R.string.eq_import_dialog_hint),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                    )
                    OutlinedButton(
                        onClick = { pasteText = clipboard.getText()?.text ?: "" },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.eq_import_paste_clip))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pasteOpen = false
                        importText(pasteText)
                    },
                    enabled = pasteText.isNotBlank(),
                    modifier = Modifier.heightIn(min = 56.dp),
                ) {
                    Text(stringResource(R.string.eq_import_do))
                }
            },
            dismissButton = {
                TextButton(onClick = { pasteOpen = false }, modifier = Modifier.heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    val idx = editing
    if (idx != null) {
        val initial = profile.filters.getOrNull(idx)
        val doDelete = {
            editing = null
            change(
                profile.copy(filters = profile.filters.filterIndexed { i, _ -> i != idx }),
                ctx.getString(R.string.eq_filter_deleted),
            )
        }
        FilterEditDialog(
            initial = initial,
            onDismiss = { editing = null },
            onSave = { f ->
                editing = null
                val list = profile.filters.toMutableList()
                if (initial == null) list.add(f) else list[idx] = f
                onProfileChange(profile.copy(filters = list))
            },
            onDelete = if (initial != null) doDelete else null,
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.eq_clear_confirm_title)) },
            text = { Text(stringResource(R.string.eq_clear_confirm_body)) },
            // The safe choice is the prominent button at the usual "OK" position.
            confirmButton = {
                Button(onClick = { confirmClear = false }, modifier = Modifier.heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.cancel))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        change(profile.copy(filters = emptyList()), ctx.getString(R.string.eq_cleared))
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.heightIn(min = 56.dp),
                ) {
                    Text(stringResource(R.string.eq_clear_all))
                }
            },
        )
    }
}

@Composable
private fun FilterRow(f: EqFilter, interactive: Boolean, onToggle: (Boolean) -> Unit, onEdit: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Switch(checked = f.enabled, onCheckedChange = onToggle, enabled = interactive)
        Column(modifier = Modifier.weight(1f).alpha(if (f.enabled) 1f else 0.5f)) {
            Text(
                text = f.type.code + "  " + formatFreq(f.freq),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = String.format(Locale.getDefault(), "%+.1f dB · Q %s", f.gainDb, EqFormat.num(f.q, 2)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(onClick = onEdit, enabled = interactive, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.eq_edit))
        }
    }
}

@StringRes
private fun typeNameRes(t: FilterType): Int = when (t) {
    FilterType.PEAK -> R.string.eq_filter_peak
    FilterType.LOW_SHELF -> R.string.eq_filter_low_shelf
    FilterType.HIGH_SHELF -> R.string.eq_filter_high_shelf
}

private fun formatFreq(f: Double): String =
    if (f >= 1000.0) EqFormat.num(f / 1000.0, 2) + " kHz" else EqFormat.num(f, 1) + " Hz"

private fun parseField(s: String): Double? =
    s.trim().replace('−', '-').replace(',', '.').toDoubleOrNull()

@Composable
private fun FilterEditDialog(
    initial: EqFilter?,
    onDismiss: () -> Unit,
    onSave: (EqFilter) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var type by remember { mutableStateOf(initial?.type ?: FilterType.PEAK) }
    var freq by remember { mutableStateOf(if (initial != null) EqFormat.num(initial.freq, 1) else "1000") }
    var gain by remember { mutableStateOf(if (initial != null) EqFormat.num(initial.gainDb, 1) else "0") }
    var q by remember { mutableStateOf(if (initial != null) EqFormat.num(initial.q, 2) else "1") }

    val fv = parseField(freq)
    val gv = parseField(gain)
    val qv = parseField(q)
    val valid = fv != null && fv in 10.0..24000.0 &&
        gv != null && gv in -30.0..30.0 &&
        qv != null && qv in 0.05..30.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.eq_edit)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterType.values().forEach { t ->
                        val label = stringResource(typeNameRes(t))
                        val m = Modifier.weight(1f).heightIn(min = 48.dp)
                        if (t == type) {
                            Button(onClick = { type = t }, modifier = m, contentPadding = PaddingValues(4.dp)) {
                                Text(label, maxLines = 2, textAlign = TextAlign.Center)
                            }
                        } else {
                            OutlinedButton(onClick = { type = t }, modifier = m, contentPadding = PaddingValues(4.dp)) {
                                Text(label, maxLines = 2, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
                NumberField(freq, { freq = it }, R.string.eq_field_freq)
                NumberField(gain, { gain = it }, R.string.eq_field_gain)
                NumberField(q, { q = it }, R.string.eq_field_q)
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.eq_delete_filter))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fv != null && gv != null && qv != null) {
                        onSave(EqFilter(initial?.enabled ?: true, type, fv, gv, qv))
                    }
                },
                enabled = valid,
                modifier = Modifier.heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.eq_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 56.dp)) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, @StringRes labelRes: Int) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(labelRes)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun readTextFromUri(ctx: Context, uri: Uri): String? = try {
    ctx.contentResolver.openInputStream(uri)?.use { stream ->
        val bytes = stream.readBytes()
        if (bytes.size > 512 * 1024) null else String(bytes, Charsets.UTF_8)
    }
} catch (e: Exception) {
    null
}
