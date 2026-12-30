package com.lux.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.locale.LocalLuxLanguage
import com.lux.app.core.locale.LuxLocaleState
import com.lux.app.core.locale.localized
import com.lux.app.core.locale.resolveLanguage
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.model.ThemeMode
import com.lux.app.feature.MainViewModel
import com.lux.app.feature.navigation.LuxApp
import com.lux.app.timer.DoughStepOpener
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    @Inject
    lateinit var doughStepOpener: DoughStepOpener

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleDoughStepIntent(intent)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            val baseContext = LocalContext.current
            val baseConfiguration = LocalConfiguration.current
            val language = remember(settings.language, baseConfiguration) {
                val locales = baseConfiguration.locales
                resolveLanguage(settings.language, (0 until locales.size()).map { locales.get(it).language })
            }
            val localizedContext = remember(language, baseConfiguration, baseContext) {
                baseContext.localized(language)
            }
            LuxLocaleState.language = language

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalLayoutDirection provides if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                LocalLuxLanguage provides language,
                LocalAppSettings provides settings,
            ) {
                LuxTheme(darkTheme = darkTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = LuxTheme.colors.background,
                    ) {
                        LuxApp(stepOpener = doughStepOpener)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDoughStepIntent(intent)
    }

    /** A tapped timer notification carries a step number. Read it once, then remove it. */
    private fun handleDoughStepIntent(intent: Intent?) {
        val step = intent?.getIntExtra(DoughStepOpener.EXTRA_STEP, -1) ?: -1
        if (step > 0) {
            doughStepOpener.request(step)
        }
        intent?.removeExtra(DoughStepOpener.EXTRA_STEP)
    }
}
