package com.kajian.transcriber.core.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.kajian.transcriber.core.ui.theme.ArabicFontFamily

/**
 * Renders Arabic text right-to-left in the bundled Arabic typeface with
 * roomy line height for diacritic placement.
 */
@Composable
fun ArabicText(
    text: String,
    fontSizeSp: Float,
    modifier: Modifier = Modifier,
) {
    val size: TextUnit = fontSizeSp.sp
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = text,
            modifier = modifier.fillMaxWidth(),
            fontFamily = ArabicFontFamily,
            fontSize = size,
            lineHeight = size.value.times(1.8f).sp,
            textAlign = TextAlign.Right,
            style = LocalTextStyle.current,
        )
    }
}
