package com.lux.app.core.locale

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.compose.runtime.staticCompositionLocalOf
import com.lux.app.domain.model.AppLanguage
import java.util.Locale

/** Languages the app ships translations for. */
enum class LuxLanguage(val languageTag: String, val isRtl: Boolean) {
    ENGLISH("en", false),
    PERSIAN("fa", true),
    ;

    val locale: Locale get() = Locale.forLanguageTag(languageTag)

    companion object {
        /** Languages with bundled translations, in the order they are offered in Settings. */
        val supported: List<LuxLanguage> = listOf(ENGLISH, PERSIAN)

        fun fromTag(tag: String?): LuxLanguage? =
            supported.firstOrNull { it.languageTag.equals(tag, ignoreCase = true) }
    }
}

/**
 * The language the app runs in. An explicit choice wins; MATCH_PHONE follows the phone when its
 * language is one the app ships translations for, and falls back to English otherwise.
 */
fun resolveLanguage(choice: AppLanguage, phoneLanguages: List<String>): LuxLanguage = when (choice) {
    AppLanguage.ENGLISH -> LuxLanguage.ENGLISH
    AppLanguage.PERSIAN -> LuxLanguage.PERSIAN
    AppLanguage.MATCH_PHONE ->
        phoneLanguages.firstNotNullOfOrNull { LuxLanguage.fromTag(it) } ?: LuxLanguage.ENGLISH
}

/** Language of the composition, provided at the root next to the localized context and layout direction. */
val LocalLuxLanguage = staticCompositionLocalOf { LuxLanguage.ENGLISH }

/**
 * Context with string resources in [language] that still delegates everything else (theme,
 * startActivity, system services) to the base context, so it can replace the Activity context
 * in the composition without breaking code that starts activities or reads the window.
 */
private class LocalizedContext(base: Context, private val localized: Context) : ContextWrapper(base) {
    override fun getResources(): Resources = localized.resources
}

/** Context whose resources are in [language] (strings, plurals, arrays, layout direction). */
fun Context.localized(language: LuxLanguage): Context {
    val configuration = Configuration(resources.configuration)
    val locale = language.locale
    configuration.setLocales(LocaleList(locale))
    configuration.setLayoutDirection(locale)
    return LocalizedContext(this, createConfigurationContext(configuration))
}

/** The Activity behind a context, unwrapping the localized wrapper. */
fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

/**
 * The app language for text that is built outside Compose (notifications, alarms). The choice is
 * mirrored into SharedPreferences when Settings saves it, so a background process can read it
 * before the app has composed anything; without a stored choice it follows the phone.
 */
object AppLocaleState {
    private const val PREFS = "lux_locale"
    private const val KEY_CHOICE = "language_choice"

    fun save(context: Context, choice: AppLanguage) {
        preferences(context).edit().putString(KEY_CHOICE, choice.name).apply()
    }

    fun clear(context: Context) {
        preferences(context).edit().remove(KEY_CHOICE).apply()
    }

    fun choice(context: Context): AppLanguage {
        val stored = preferences(context).getString(KEY_CHOICE, null)
        return AppLanguage.entries.firstOrNull { it.name == stored } ?: AppLanguage.MATCH_PHONE
    }

    fun language(context: Context): LuxLanguage {
        val locales = context.resources.configuration.locales
        val tags = (0 until locales.size()).map { locales.get(it).language }
        return resolveLanguage(choice(context), tags)
    }

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

/** Context with string resources in the app language, for notifications and other non-Compose text. */
fun Context.localizedForApp(): Context = localized(AppLocaleState.language(this))
