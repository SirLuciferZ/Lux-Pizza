package com.lux.app.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lux.app.R

val NewAmsterdam: FontFamily = FontFamily(
    Font(
        resId = R.font.new_amsterdam_regular,
        weight = FontWeight.Normal,
        style = androidx.compose.ui.text.font.FontStyle.Normal,
    ),
)

private val BaseStyle = TextStyle(
    fontFamily = NewAmsterdam,
    fontWeight = FontWeight.Normal,
)

/** Cook time text on grid cards. About 25% larger than labelMedium on row cards. */
val CardTimeGridStyle = BaseStyle.copy(
    fontSize = 14.sp,
    lineHeight = 17.sp,
    letterSpacing = 0.25.sp,
)

/** Old-theme Material typography in Vazirmatn for Persian (NewAmsterdam has no Persian glyphs). */
private val PersianBase = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium)

private val PersianDisplay = PersianBase.copy(fontWeight = FontWeight.ExtraBold)

val LuxTypographyPersian = Typography(
    displayLarge = PersianDisplay.copy(fontSize = 34.sp, lineHeight = 44.sp),
    displayMedium = PersianDisplay.copy(fontSize = 32.sp, lineHeight = 42.sp),
    displaySmall = PersianDisplay.copy(fontSize = 28.sp, lineHeight = 38.sp),
    headlineLarge = PersianDisplay.copy(fontSize = 28.sp, lineHeight = 38.sp),
    headlineMedium = PersianDisplay.copy(fontSize = 24.sp, lineHeight = 34.sp),
    headlineSmall = PersianDisplay.copy(fontSize = 20.sp, lineHeight = 30.sp),
    titleLarge = PersianDisplay.copy(fontSize = 18.sp, lineHeight = 28.sp),
    titleMedium = PersianBase.copy(fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = PersianBase.copy(fontSize = 13.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = PersianBase.copy(fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = PersianBase.copy(fontSize = 14.sp, lineHeight = 24.sp),
    bodySmall = PersianBase.copy(fontSize = 12.sp, lineHeight = 20.sp),
    labelLarge = PersianBase.copy(fontSize = 13.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = PersianBase.copy(fontSize = 11.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = PersianBase.copy(fontSize = 10.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
)

val LuxTypography = Typography(
    displayLarge = BaseStyle.copy(
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = 0.2.sp,
    ),
    displayMedium = BaseStyle.copy(
        fontSize = 32.sp,
        lineHeight = 34.sp,
        letterSpacing = 1.0.sp,
    ),
    displaySmall = BaseStyle.copy(
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.4.sp,
    ),
    headlineLarge = BaseStyle.copy(
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.4.sp,
    ),
    headlineMedium = BaseStyle.copy(
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.5.sp,
    ),
    headlineSmall = BaseStyle.copy(
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.4.sp,
    ),
    titleLarge = BaseStyle.copy(
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.3.sp,
    ),
    titleMedium = BaseStyle.copy(
        fontSize = 14.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    titleSmall = BaseStyle.copy(
        fontSize = 13.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp,
    ),
    bodyLarge = BaseStyle.copy(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.2.sp,
    ),
    bodyMedium = BaseStyle.copy(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp,
    ),
    bodySmall = BaseStyle.copy(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelLarge = BaseStyle.copy(
        fontSize = 13.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.3.sp,
    ),
    labelMedium = BaseStyle.copy(
        fontSize = 11.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = BaseStyle.copy(
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.2.sp,
    ),
)
