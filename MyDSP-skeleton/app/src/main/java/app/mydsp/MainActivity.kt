package app.mydsp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.mydsp.ui.ACCENTS
import app.mydsp.ui.AppTheme
import app.mydsp.ui.Base
import app.mydsp.ui.DesignScreen
import app.mydsp.ui.EqScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = Prefs(applicationContext)
        setContent { MyDspApp(prefs) }
    }
}

@Composable
fun MyDspApp(prefs: Prefs) {
    val systemDark = isSystemInDarkTheme()
    var base by remember { mutableStateOf(prefs.base(systemDark)) }
    var accentId by remember { mutableStateOf(prefs.accentId()) }
    val accent = ACCENTS.firstOrNull { it.id == accentId } ?: ACCENTS.first()
    var screen by rememberSaveable { mutableIntStateOf(0) }

    // Status and navigation bar icons follow the chosen base, not the device setting.
    val activity = LocalContext.current as ComponentActivity
    LaunchedEffect(base) {
        val style = if (base == Base.DARK) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    AppTheme(base = base, accent = accent) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                TabBar(selected = screen, onSelect = { screen = it })
                if (screen == 0) {
                    EqScreen(modifier = Modifier.weight(1f))
                } else {
                    DesignScreen(
                        base = base,
                        accentId = accent.id,
                        onBase = {
                            base = it
                            prefs.save(base, accentId)
                        },
                        onAccent = {
                            accentId = it
                            prefs.save(base, accentId)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabBar(selected: Int, onSelect: (Int) -> Unit) {
    val labels = listOf(R.string.tab_eq, R.string.tab_design)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        labels.forEachIndexed { index, res ->
            val modifier = Modifier.weight(1f).heightIn(min = 56.dp)
            if (index == selected) {
                Button(onClick = { onSelect(index) }, modifier = modifier) { Text(stringResource(res)) }
            } else {
                OutlinedButton(onClick = { onSelect(index) }, modifier = modifier) { Text(stringResource(res)) }
            }
        }
    }
}
