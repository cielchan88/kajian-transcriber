package com.kajian.transcriber.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// To bundle the Amiri or Scheherazade New typeface, drop a TTF into
// core/ui/src/main/res/font/ and reference it here via androidx.compose.ui.text.font.Font.
// The transcript renderer falls back to system serif when no custom face is set.
val ArabicFontFamily: FontFamily = FontFamily.Serif

val KajianTypography = Typography(
    bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
)
