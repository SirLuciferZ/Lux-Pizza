package com.lux.app.core.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf
import com.lux.app.domain.model.AppSettings

/** The saved app settings, provided once at the top of the app. */
val LocalAppSettings = staticCompositionLocalOf { AppSettings() }
