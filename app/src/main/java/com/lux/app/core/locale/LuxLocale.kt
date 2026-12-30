package com.lux.app.core.locale

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import com.lux.app.domain.model.AppLanguage
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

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

/** Language of the running composition, for pure formatters that run outside Compose. */
object LuxLocaleState {
    private val composeState = mutableStateOf(LuxLanguage.ENGLISH)
    private val languageState = MutableStateFlow(LuxLanguage.ENGLISH)

    /** Flow form for repositories and other non-Compose code. */
    val languageFlow: StateFlow<LuxLanguage> get() = languageState

    var language: LuxLanguage
        get() = composeState.value
        set(value) {
            composeState.value = value
            languageState.value = value
        }
}

/**
 * String lookup for formatters that are not composables. The application context is set once in
 * LuxApplication; without it (plain JVM tests) callers fall back to English defaults.
 */
object LuxStrings {
    @Volatile
    private var appContext: Context? = null
    @Volatile
    private var cachedLanguage: LuxLanguage? = null
    @Volatile
    private var cachedContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun localizedContext(): Context? {
        val app = appContext ?: return null
        val language = LuxLocaleState.language
        val cached = cachedContext
        if (cached != null && cachedLanguage == language) return cached
        val localized = app.localized(language)
        cachedContext = localized
        cachedLanguage = language
        return localized
    }

    fun get(@StringRes id: Int, vararg args: Any): String? =
        localizedContext()?.getString(id, *args)

    fun quantity(@PluralsRes id: Int, quantity: Int, vararg args: Any): String? =
        localizedContext()?.resources?.getQuantityString(id, quantity, *args)
}

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

/** Digits of a number shown in the UI: Persian digits in Persian, plain digits in English. */
fun Int.luxDigits(): String = localizeDigits(toString())

/** ASCII digits become Persian digits when [language] is Persian; everything else is untouched. */
fun localizeDigits(text: String, language: LuxLanguage = LuxLocaleState.language): String {
    if (language != LuxLanguage.PERSIAN) return text
    var changed = false
    val chars = CharArray(text.length)
    for (index in text.indices) {
        val c = text[index]
        if (c in '0'..'9') {
            chars[index] = PERSIAN_DIGITS[c - '0']
            changed = true
        } else {
            chars[index] = c
        }
    }
    return if (changed) String(chars) else text
}

/** Formatted numbers get Persian digits and separators (٫ ٬ ٪); English is untouched. */
fun localizeNumber(text: String, language: LuxLanguage = LuxLocaleState.language): String {
    if (language != LuxLanguage.PERSIAN) return text
    return buildString(text.length) {
        for (c in text) {
            when (c) {
                in '0'..'9' -> append(PERSIAN_DIGITS[c - '0'])
                '.' -> append('٫')
                ',' -> append('٬')
                '%' -> append('٪')
                else -> append(c)
            }
        }
    }
}

/** Persian and Arabic-Indic digits and the Persian decimal separator become plain ASCII for parsing. */
fun normalizeDigits(text: String): String {
    val out = StringBuilder(text.length)
    for (c in text) {
        val digit = when (c) {
            in '۰'..'۹' -> c - '۰'
            in '٠'..'٩' -> c - '٠'
            else -> -1
        }
        when {
            digit >= 0 -> out.append(('0' + digit))
            c == '٫' || c == '٬' || c == ',' -> out.append('.')
            else -> out.append(c)
        }
    }
    return out.toString()
}
