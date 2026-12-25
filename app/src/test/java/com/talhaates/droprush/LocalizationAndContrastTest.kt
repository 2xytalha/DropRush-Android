package com.talhaates.droprush

import androidx.compose.ui.graphics.Color
import com.talhaates.droprush.core.CareerBadge
import com.talhaates.droprush.core.CareerCopy
import com.talhaates.droprush.core.CareerTitle
import com.talhaates.droprush.core.CloudCopy
import com.talhaates.droprush.core.CollectionCopy
import com.talhaates.droprush.core.Cosmetic
import com.talhaates.droprush.core.CosmeticCategory
import com.talhaates.droprush.core.DailyChallenge
import com.talhaates.droprush.core.DailyMission
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.LocalStatsCopy
import com.talhaates.droprush.core.WeeklyCopy
import com.talhaates.droprush.core.WeeklyEvent
import com.talhaates.droprush.core.compactTitle
import com.talhaates.droprush.core.dateLabel
import com.talhaates.droprush.core.detail
import com.talhaates.droprush.core.name
import com.talhaates.droprush.core.rules
import com.talhaates.droprush.core.text
import com.talhaates.droprush.core.title
import com.talhaates.droprush.ui.theme.TiltFuseColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class LocalizationAndContrastTest {

    @Test
    fun allSevenLanguagesCompleteAndFreeOfAppleTerminology() {
        assertEquals(7, GameLanguage.entries.size)
        val forbiddenAppleTerms = listOf("Game Center", "iCloud", "Apple")
        val sampleDay = DailyChallenge(Instant.parse("2026-06-15T12:00:00Z"))
        val missions = DailyMission.list(sampleDay.dayUTC)

        for (lang in GameLanguage.entries) {
            assertTrue(lang.nativeName.isNotBlank())
            assertTrue(sampleDay.dateLabel(lang).isNotBlank())
            assertTrue(lang.streakLength(1).isNotBlank())
            assertTrue(lang.streakLength(7).isNotBlank())

            for (key in GameText.entries) {
                val rendered = lang(key, "10", "100")
                assertTrue("Blank GameText.$key in $lang", rendered.isNotBlank())
                assertFalse("Unreplaced placeholder in GameText.$key ($lang): $rendered", "{0}" in rendered || "{1}" in rendered)
                for (bad in forbiddenAppleTerms) {
                    assertFalse(
                        "Apple term '$bad' found in GameText.$key ($lang): $rendered",
                        rendered.contains(bad, ignoreCase = true)
                    )
                }
            }

            for (key in CareerCopy.entries) {
                val text = key.text(lang)
                assertTrue("Blank CareerCopy.$key in $lang", text.isNotBlank())
                for (bad in forbiddenAppleTerms) {
                    assertFalse("Apple term '$bad' in CareerCopy.$key ($lang): $text", text.contains(bad, ignoreCase = true))
                }
            }

            for (t in CareerTitle.entries) {
                assertTrue("Blank CareerTitle.$t in $lang", t.text(lang).isNotBlank())
            }
            for (b in CareerBadge.entries) {
                assertTrue("Blank badge title $b in $lang", b.title(lang).isNotBlank())
                assertTrue("Blank badge detail $b in $lang", b.detail(lang).isNotBlank())
            }
            for (c in CollectionCopy.entries) {
                val text = c.text(lang)
                assertTrue("Blank CollectionCopy.$c in $lang", text.isNotBlank())
                for (bad in forbiddenAppleTerms) {
                    assertFalse("Apple term '$bad' in CollectionCopy.$c ($lang): $text", text.contains(bad, ignoreCase = true))
                }
            }
            for (cat in CosmeticCategory.entries) {
                assertTrue("Blank category $cat in $lang", cat.name(lang).isNotBlank())
            }
            for (item in Cosmetic.all) {
                assertTrue("Blank cosmetic $item in $lang", item.name(lang).isNotBlank())
            }
            for (w in WeeklyCopy.entries) {
                assertTrue("Blank WeeklyCopy.$w in $lang", w.text(lang).isNotBlank())
            }
            for (e in WeeklyEvent.entries) {
                assertTrue("Blank event title $e in $lang", e.title(lang).isNotBlank())
                assertTrue("Blank event compact $e in $lang", e.compactTitle(lang).isNotBlank())
                assertTrue("Blank event rules $e in $lang", e.rules(lang).isNotBlank())
            }
            for (s in LocalStatsCopy.entries) {
                val text = s.text(lang)
                assertTrue("Blank LocalStatsCopy.$s in $lang", text.isNotBlank())
                for (bad in forbiddenAppleTerms) {
                    assertFalse("Apple term '$bad' in LocalStatsCopy.$s ($lang): $text", text.contains(bad, ignoreCase = true))
                }
            }
            for (c in CloudCopy.entries) {
                val text = c.text(lang)
                assertTrue("Blank CloudCopy.$c in $lang", text.isNotBlank())
                for (bad in forbiddenAppleTerms) {
                    assertFalse("Apple term '$bad' in CloudCopy.$c ($lang): $text", text.contains(bad, ignoreCase = true))
                }
            }
            for (m in missions) {
                assertTrue("Blank mission title $m in $lang", m.title(lang).isNotBlank())
            }
        }
    }

    @Test
    fun languagePreferenceResolutionHandlesRegionTags() {
        assertEquals(GameLanguage.TR, GameLanguage.preferred(listOf("tr-TR", "en-US")))
        assertEquals(GameLanguage.PT, GameLanguage.preferred(listOf("pt-BR")))
        assertEquals(GameLanguage.JA, GameLanguage.preferred(listOf("ja-JP")))
        assertEquals(GameLanguage.EN, GameLanguage.preferred(listOf("ko-KR")))
    }

    @Test
    fun arcadePaletteMeetsWcagContrastThresholds() {
        // Mirror iOS ci/check-dashboard-contrast.py WCAG AA verification
        val normalTextPairs: List<Triple<String, Color, Color>> = listOf(
            Triple("ink on white", TiltFuseColors.ink, Color.White),
            Triple("ink on sky", TiltFuseColors.ink, TiltFuseColors.sky),
            Triple("ink on rose", TiltFuseColors.ink, TiltFuseColors.rose),
            Triple("ink on cream", TiltFuseColors.ink, TiltFuseColors.cream),
            Triple("ink on canvas blue", TiltFuseColors.ink, Color(0.73f, 0.93f, 1.00f)),
            Triple("ink on gold", TiltFuseColors.ink, TiltFuseColors.gold),
            Triple("ink on gold ramp base", TiltFuseColors.ink, Color(0xFFFFB524)),
            Triple("ink on mintWash", TiltFuseColors.ink, TiltFuseColors.mintWash),
            Triple("ink on iris", TiltFuseColors.ink, TiltFuseColors.iris),
            Triple("mutedInk on white", TiltFuseColors.mutedInk, Color.White),
            Triple("mutedInk on sky", TiltFuseColors.mutedInk, TiltFuseColors.sky),
            Triple("white on endlessMenu top", Color.White, Color(0xFF1370E0)),
            Triple("white on blitzMenu top", Color.White, Color(0xFFC54A06)),
            Triple("white on dailyMenu top", Color.White, Color(0xFF7946E0)),
            Triple("white on rushBlue", Color.White, TiltFuseColors.rushBlue),
            Triple("white on pink", Color.White, TiltFuseColors.pink),
            Triple("white on dailyInk", Color.White, TiltFuseColors.dailyInk),
            Triple("white on ink", Color.White, TiltFuseColors.ink),
            Triple("dailyInk on iris", TiltFuseColors.dailyInk, TiltFuseColors.iris),
            Triple("mint on white", TiltFuseColors.mint, Color.White),
            Triple("rushOrange on white", TiltFuseColors.rushOrange, Color.White)
        )
        for ((label, fg, bg) in normalTextPairs) {
            val ratio = contrastRatio(fg, bg)
            assertTrue("Contrast too low for $label: $ratio (< 4.5)", ratio >= 4.5)
        }
        // Large/bold accent labels (star counters & badges on cream cards): WCAG AA large text >= 3.0
        val rushOrangeOnCream = contrastRatio(TiltFuseColors.rushOrange, TiltFuseColors.cream)
        assertTrue("Contrast too low for rushOrange on cream: $rushOrangeOnCream (< 3.0)", rushOrangeOnCream >= 3.0)

        // Light translucent header (0.17) and secondary action (0.16) surfaces over white (iOS 8fb9d60)
        val menuAccents = listOf(
            "rushBlue" to TiltFuseColors.rushBlue,
            "rushOrange" to TiltFuseColors.rushOrange,
            "dailyInk" to TiltFuseColors.dailyInk,
            "mint" to TiltFuseColors.mint,
            "blackWorstCase" to Color.Black
        )
        for ((name, accent) in menuAccents) {
            for (alpha in listOf(0.16f, 0.17f)) {
                val surface = Color(
                    red = 1f - alpha + accent.red * alpha,
                    green = 1f - alpha + accent.green * alpha,
                    blue = 1f - alpha + accent.blue * alpha,
                    alpha = 1f
                )
                val ratio = contrastRatio(TiltFuseColors.ink, surface)
                assertTrue("Contrast too low for ink on $name@$alpha surface: $ratio (< 4.5)", ratio >= 4.5)
            }
        }
    }

    private fun linearize(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double =
        0.2126 * linearize(color.red) + 0.7152 * linearize(color.green) + 0.0722 * linearize(color.blue)

    private fun contrastRatio(a: Color, b: Color): Double {
        val l1 = luminance(a)
        val l2 = luminance(b)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }
}
