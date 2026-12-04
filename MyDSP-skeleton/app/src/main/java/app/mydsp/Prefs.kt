package app.mydsp

import android.content.Context
import app.mydsp.ui.Base

/** Stores the user's design choices. If nothing is saved yet, the device's light/dark setting is used once. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun base(systemDark: Boolean): Base = when (sp.getString("base", null)) {
        "LIGHT" -> Base.LIGHT
        "DARK" -> Base.DARK
        else -> if (systemDark) Base.DARK else Base.LIGHT
    }

    fun accentId(): String = sp.getString("accent", "blue") ?: "blue"

    fun save(base: Base, accentId: String) {
        sp.edit().putString("base", base.name).putString("accent", accentId).apply()
    }
}
