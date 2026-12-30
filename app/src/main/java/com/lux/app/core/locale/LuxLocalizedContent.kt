package com.lux.app.core.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * Restores the app language for content composed in its own window (dialogs, bottom sheets,
 * popups): Compose replaces LocalContext there with the window's context, whose resources follow
 * the phone language instead of the app language.
 */
@Composable
fun LuxLocalizedContent(content: @Composable () -> Unit) {
    val language = LocalLuxLanguage.current
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val localizedContext = remember(language, baseContext, baseConfiguration) {
        baseContext.localized(language)
    }
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        LocalLayoutDirection provides if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        content()
    }
}
