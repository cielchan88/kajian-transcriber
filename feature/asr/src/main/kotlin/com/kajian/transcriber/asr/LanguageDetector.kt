package com.kajian.transcriber.asr

/**
 * Heuristic per-segment language tagger. Whisper handles code-switching with
 * `language=auto` at the audio level; this classifier inspects the rendered
 * text to decide how to display each segment.
 *
 * Rule (per spec): if Arabic-script characters dominate (> 60% of letters),
 * tag as "ar". If there are no Arabic letters, tag as "id". Otherwise "mix".
 *
 * Punctuation, whitespace, and digits are ignored so that an Indonesian
 * sentence ending with a single Arabic phrase is still classified by the
 * dominant script of letters, not by the count of spaces.
 */
object LanguageDetector {
    private const val ARABIC_DOMINANCE_THRESHOLD = 0.60

    fun detect(text: String): String {
        var arabic = 0
        var latin = 0
        for (cp in text.codePoints()) {
            when {
                isArabicLetter(cp) -> arabic++
                Character.isLetter(cp) -> latin++
            }
        }
        val total = arabic + latin
        if (total == 0) return "id"
        if (arabic == 0) return "id"
        val ratio = arabic.toDouble() / total
        return when {
            ratio > ARABIC_DOMINANCE_THRESHOLD -> "ar"
            else -> "mix"
        }
    }

    private fun isArabicLetter(cp: Int): Boolean {
        // Core Arabic block U+0600..U+06FF plus the supplement and presentation
        // forms commonly emitted by Whisper for Quranic text.
        return cp in 0x0600..0x06FF ||
            cp in 0x0750..0x077F ||
            cp in 0xFB50..0xFDFF ||
            cp in 0xFE70..0xFEFF
    }
}
