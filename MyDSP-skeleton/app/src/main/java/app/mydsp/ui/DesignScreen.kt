package app.mydsp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.mydsp.R

/** Choose the base (white or black) and an accent color. Changes apply instantly and can be changed back at once. */
@Composable
fun DesignScreen(
    base: Base,
    accentId: String,
    onBase: (Base) -> Unit,
    onAccent: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(stringResource(R.string.theme_base), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BaseOption(
                target = Base.LIGHT,
                labelRes = R.string.base_white,
                selected = base == Base.LIGHT,
                onClick = { onBase(Base.LIGHT) },
                modifier = Modifier.weight(1f),
            )
            BaseOption(
                target = Base.DARK,
                labelRes = R.string.base_black,
                selected = base == Base.DARK,
                onClick = { onBase(Base.DARK) },
                modifier = Modifier.weight(1f),
            )
        }

        Text(stringResource(R.string.accent_color), style = MaterialTheme.typography.titleMedium)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ACCENTS.chunked(4).forEach { rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    rowItems.forEach { accent ->
                        AccentSwatch(
                            accent = accent,
                            base = base,
                            selected = accent.id == accentId,
                            onClick = { onAccent(accent.id) },
                        )
                    }
                }
            }
        }

        Text(stringResource(R.string.preview), style = MaterialTheme.typography.titleMedium)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                var sample by remember { mutableFloatStateOf(0.6f) }
                Slider(
                    value = sample,
                    onValueChange = { sample = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                )
                Button(onClick = {}, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.tab_eq))
                }
                OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.tab_design))
                }
            }
        }

        Text(
            text = stringResource(R.string.language_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BaseOption(
    target: Base,
    labelRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (target == Base.LIGHT) Color.White else Color.Black
    val fg = if (target == Base.LIGHT) Color(0xFF111114) else Color(0xFFF2F2F5)
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .height(96.dp)
            .clip(shape)
            .background(bg)
            .border(
                width = if (selected) 4.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = shape,
            )
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = (if (selected) "✓ " else "") + stringResource(labelRes),
            color = fg,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun AccentSwatch(accent: Accent, base: Base, selected: Boolean, onClick: () -> Unit) {
    val color = if (base == Base.LIGHT) accent.light else accent.dark
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 4.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Text(
                    text = "✓",
                    color = if (color.luminance() > 0.45f) Color(0xFF101114) else Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(accent.nameRes),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
