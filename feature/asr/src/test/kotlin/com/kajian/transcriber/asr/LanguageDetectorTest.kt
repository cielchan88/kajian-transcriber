package com.kajian.transcriber.asr

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LanguageDetectorTest {

    @Test
    fun `pure indonesian text classifies as id`() {
        assertThat(LanguageDetector.detect("Assalamualaikum warahmatullah."))
            .isEqualTo("id")
        assertThat(LanguageDetector.detect("Saudara-saudara, marilah kita.")).isEqualTo("id")
    }

    @Test
    fun `pure arabic quranic verse classifies as ar`() {
        assertThat(LanguageDetector.detect("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ")).isEqualTo("ar")
        assertThat(LanguageDetector.detect("الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ")).isEqualTo("ar")
    }

    @Test
    fun `mixed indonesian with short arabic phrase classifies as mix`() {
        // ~5 Latin words + 3 Arabic words: Arabic letter share is well below 60%.
        val s = "Hari ini kita membahas surat الْحَمْدُ لِلَّهِ رَبِّ"
        assertThat(LanguageDetector.detect(s)).isEqualTo("mix")
    }

    @Test
    fun `empty and digit-only text defaults to id`() {
        assertThat(LanguageDetector.detect("")).isEqualTo("id")
        assertThat(LanguageDetector.detect("   ")).isEqualTo("id")
        assertThat(LanguageDetector.detect("12345 …")).isEqualTo("id")
    }

    @Test
    fun `arabic presentation forms also count as arabic`() {
        // U+FB50..U+FDFF presentation forms (e.g. ﷽ U+FDFD basmala ligature)
        assertThat(LanguageDetector.detect("﷽")).isEqualTo("ar")
    }

    @Test
    fun `arabic just over threshold classifies as ar`() {
        // 4 arabic letters, 2 latin letters -> ratio = 4/6 ≈ 0.667 > 0.60.
        val s = "ab بسما"
        assertThat(LanguageDetector.detect(s)).isEqualTo("ar")
    }

    @Test
    fun `arabic just under threshold classifies as mix`() {
        // 3 arabic, 3 latin -> ratio 0.5 -> mix.
        val s = "abc بسم"
        assertThat(LanguageDetector.detect(s)).isEqualTo("mix")
    }

    @Test
    fun `punctuation and digits are ignored from the ratio`() {
        // 4 arabic letters, 2 latin letters -> 4/6 ≈ 0.67 -> ar
        val s = "ab... 123!! بسم ا"
        assertThat(LanguageDetector.detect(s)).isEqualTo("ar")
    }
}
