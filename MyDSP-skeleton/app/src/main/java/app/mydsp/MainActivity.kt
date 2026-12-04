package app.mydsp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import app.mydsp.ui.AppBackground
import app.mydsp.ui.AppTheme
import app.mydsp.ui.Base
import app.mydsp.ui.EffectsScreen
import app.mydsp.ui.EqScreen
import app.mydsp.ui.GlassTabBar
import app.mydsp.ui.SettingsScreen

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
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var eqProfile by remember { mutableStateOf(prefs.eqProfile()) }
    var eqEnabled by remember { mutableStateOf(prefs.eqEnabled()) }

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
        AppBackground {
            Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                Box(modifier = Modifier.weight(1f)) {
                    when (tab) {
                        0 -> EqScreen(
                            profile = eqProfile,
                            enabled = eqEnabled,
                            onProfileChange = {
                                eqProfile = it
                                prefs.saveEq(it, eqEnabled)
                            },
                            onEnabledChange = {
                                eqEnabled = it
                                prefs.saveEq(eqProfile, it)
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        1 -> EffectsScreen(modifier = Modifier.fillMaxSize())
                        else -> SettingsScreen(
                            base = base,
                            accentId = accent.id,
                            onBase = {
                                base = it
                                prefs.saveDesign(base, accentId)
                            },
                            onAccent = {
                                accentId = it
                                prefs.saveDesign(base, accentId)
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                GlassTabBar(
                    labels = listOf(
                        stringResource(R.string.tab_eq),
                        stringResource(R.string.tab_effects),
                        stringResource(R.string.tab_settings),
                    ),
                    selected = tab,
                    onSelect = { tab = it },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}
