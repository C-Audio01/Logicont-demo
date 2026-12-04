package app.mydsp

import android.content.Context
import app.mydsp.eq.EqFormat
import app.mydsp.eq.EqParser
import app.mydsp.eq.EqProfile
import app.mydsp.ui.Base

/** Stores the user's design choices and the current EQ. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** If nothing is saved yet, the device's light/dark setting is used once. */
    fun base(systemDark: Boolean): Base = when (sp.getString("base", null)) {
        "LIGHT" -> Base.LIGHT
        "DARK" -> Base.DARK
        else -> if (systemDark) Base.DARK else Base.LIGHT
    }

    fun accentId(): String = sp.getString("accent", "blue") ?: "blue"

    fun saveDesign(base: Base, accentId: String) {
        sp.edit().putString("base", base.name).putString("accent", accentId).apply()
    }

    fun eqProfile(): EqProfile = EqParser.parse(sp.getString("eq_text", "") ?: "").profile

    fun eqEnabled(): Boolean = sp.getBoolean("eq_enabled", true)

    fun saveEq(profile: EqProfile, enabled: Boolean) {
        sp.edit().putString("eq_text", EqFormat.format(profile)).putBoolean("eq_enabled", enabled).apply()
    }
}
