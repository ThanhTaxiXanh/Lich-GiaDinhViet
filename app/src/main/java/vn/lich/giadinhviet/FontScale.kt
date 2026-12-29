package vn.lich.giadinhviet

import android.content.Context

/** App-wide text-size choices; each multiplies the system font scale. */
enum class FontScaleOption(val label: String, val multiplier: Float) {
    STANDARD("Chuẩn", 1f),
    LARGE("Lớn", 1.15f),
    XLARGE("Rất lớn", 1.3f)
}

/** Reading and validating the stored text-size choice. */
object FontScaleRules {
    const val PREFS = "display_settings_v1"
    const val KEY = "font_scale"

    val options: List<FontScaleOption> = FontScaleOption.entries

    fun fromName(name: String?): FontScaleOption =
        options.firstOrNull { it.name == name } ?: FontScaleOption.STANDARD

    fun multiplierFor(name: String?): Float = fromName(name).multiplier
}

/** Stores the chosen text size on this device. */
class FontScaleStore(context: Context) {
    private val preferences =
        context.applicationContext.getSharedPreferences(FontScaleRules.PREFS, Context.MODE_PRIVATE)

    fun option(): FontScaleOption = FontScaleRules.fromName(preferences.getString(FontScaleRules.KEY, null))

    fun multiplier(): Float = option().multiplier

    fun set(option: FontScaleOption) {
        preferences.edit().putString(FontScaleRules.KEY, option.name).apply()
    }
}
