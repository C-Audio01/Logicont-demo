package app.mydsp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Soft colored light on a deep base. The cards on top look like frosted glass over it. */
@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val dark = LocalBase.current == Base.DARK
    val accent = MaterialTheme.colorScheme.primary
    val top = if (dark) Color(0xFF07070C) else Color(0xFFF3F5FF)
    val bottom = if (dark) Color.Black else Color(0xFFFFFFFF)
    val glowA = accent.copy(alpha = if (dark) 0.32f else 0.24f)
    val glowB = lerp(accent, Color(0xFF8A5CFF), 0.6f).copy(alpha = if (dark) 0.22f else 0.18f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(top, bottom)))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(glowA, Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.06f),
                        radius = size.width * 0.95f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(glowB, Color.Transparent),
                        center = Offset(size.width * 0.95f, size.height * 0.72f),
                        radius = size.width * 0.9f,
                    ),
                )
            },
    ) {
        content()
    }
}

/** A translucent panel with a bright, thin edge. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    corner: Dp = 24.dp,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = LocalBase.current == Base.DARK
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(corner)
    val fill = if (dark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.11f), Color.White.copy(alpha = 0.04f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.62f)))
    }
    val edge = if (dark) {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.04f), accent.copy(alpha = 0.30f)),
        )
    } else {
        Brush.linearGradient(
            listOf(Color.Black.copy(alpha = 0.10f), accent.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.06f)),
        )
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .border(1.dp, edge, shape)
            .padding(padding),
        content = content,
    )
}

/** Big, widely spaced tabs at the bottom, where the thumb rests. */
@Composable
fun GlassTabBar(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val pill = RoundedCornerShape(22.dp)
    GlassCard(modifier = modifier, corner = 28.dp, padding = 6.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            labels.forEachIndexed { index, label ->
                val isSelected = index == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(pill)
                        .background(if (isSelected) primary.copy(alpha = 0.22f) else Color.Transparent)
                        .then(
                            if (isSelected) Modifier.border(1.dp, primary.copy(alpha = 0.6f), pill) else Modifier,
                        )
                        .selectable(selected = isSelected, onClick = { onSelect(index) }, role = Role.Tab),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
