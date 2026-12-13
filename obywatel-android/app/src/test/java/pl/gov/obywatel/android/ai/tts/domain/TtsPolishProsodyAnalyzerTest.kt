// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.tts.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TtsPolishProsodyAnalyzerTest {
    @Test
    fun normalizerAttachesProsodyPlanAndKeepsSourceOffsets() {
        val source = "Ważne: dawka 5 mg. Kontrola jutro."
        val normalized = TtsPolishTextNormalizer.normalize(source)
        val plan = normalized.prosodyPlan

        assertEquals(normalized.text.length, plan.normalizedTextLengthUtf16)
        assertEquals(source.length, plan.sourceLengthUtf16)
        assertTrue(plan.segments.isNotEmpty())
        val dose = plan.segments.first { it.text.contains("miligramów") }
        assertEquals(source.indexOf("dawka"), dose.sourceStartUtf16)
        assertEquals(source.indexOf('.') + 1, dose.sourceEndUtf16)
    }

    @Test
    fun sourceRangesMapUnchangedSubstringsPreciselyAndKeepExpandedTokensWhole() {
        val source = "prefix dawka 5 mg. np."
        val normalized = TtsPolishTextNormalizer.normalize(source)
        val wordStart = normalized.text.indexOf("dawka")
        assertEquals(
            source.indexOf("dawka") until source.indexOf("dawka") + "dawka".length,
            normalized.sourceRangeForOutput(wordStart, wordStart + "dawka".length)
        )

        val expandedStart = normalized.text.indexOf("na przykład")
        assertEquals(
            source.indexOf("np.") until source.indexOf("np.") + "np.".length,
            normalized.sourceRangeForOutput(expandedStart + 1, expandedStart + 3)
        )
    }

    @Test
    fun insertsNaturalPauseDurationsAtPunctuationBoundaries() {
        val plan = TtsPolishTextNormalizer.normalize(
            "Pierwsza część, druga część; trzecia część. Ostatnia?"
        ).prosodyPlan

        assertEquals(4, plan.segments.size)
        assertEquals(140, plan.segments[0].pauseAfterMs)
        assertEquals(260, plan.segments[1].pauseAfterMs)
        assertEquals(320, plan.segments[2].pauseAfterMs)
        assertEquals(420, plan.segments[3].pauseAfterMs)
    }

    @Test
    fun doesNotSplitDecimalCommasOrClockTimes() {
        val labelled = TtsPolishTextNormalizer.normalize(
            "Wynik 12,5 mg o godzinie 08:30 jest prawidłowy."
        )
        val unlabelled = TtsPolishTextNormalizer.normalize(
            "Spotkanie rozpoczyna się 08:30 i kończy o 09:30."
        )

        assertEquals(1, labelled.prosodyPlan.segments.size)
        assertTrue(labelled.prosodyPlan.segments.single().text.contains("12,5"))
        assertTrue(labelled.prosodyPlan.segments.single().text.contains("ósmej trzydzieści"))
        assertEquals(1, unlabelled.prosodyPlan.segments.size)
        assertTrue(unlabelled.prosodyPlan.segments.single().text.contains("08:30"))
        assertTrue(unlabelled.prosodyPlan.segments.single().text.contains("09:30"))
    }

    @Test
    fun doesNotTreatCommonPolishAbbreviationsAsSentenceEnds() {
        val plan = TtsPolishTextNormalizer.normalize(
            "dr. Nowak oraz prof. Kowalski omawiają wynik."
        ).prosodyPlan

        assertEquals(1, plan.segments.size)
        assertTrue(plan.segments.single().text.startsWith("dr. Nowak"))
    }

    @Test
    fun paragraphBreaksCreateLongerPauseAndDoNotEnterSpokenText() {
        val plan = TtsPolishTextNormalizer.normalize("Akapit pierwszy.\n\nAkapit drugi.")
            .prosodyPlan

        assertEquals(2, plan.segments.size)
        assertTrue(plan.segments[0].pauseAfterMs >= 600)
        assertFalse(plan.segments[1].text.contains('\n'))
    }

    @Test
    fun logicalLineBreaksHaveEquivalentPausesAndPreserveSourceOffsets() {
        for (ending in listOf("\n", "\r", "\r\n")) {
            for (count in 1..2) {
                for (first in listOf("Pierwszy wiersz", "Pierwszy wiersz.")) {
                    val second = "Drugi wiersz."
                    val separator = ending.repeat(count)
                    val source = first + separator + second
                    val normalized = TtsPolishTextNormalizer.normalize(source)
                    val segments = normalized.prosodyPlan.segments
                    assertEquals(source, normalized.text)
                    assertEquals(listOf(first, second), segments.map { it.text })
                    assertEquals(if (count == 1) 360 else 620, segments.first().pauseAfterMs)
                    assertEquals(first.length, segments.first().sourceEndUtf16)
                    assertEquals(first.length + separator.length, segments.last().sourceStartUtf16)
                    segments.forEach { segment ->
                        assertEquals(segment.text, source.substring(segment.sourceStartUtf16, segment.sourceEndUtf16))
                        assertEquals(segment.text, normalized.text.substring(segment.outputStartUtf16, segment.outputEndUtf16))
                    }
                }
            }
        }
    }

    @Test
    fun paragraphBreakAfterPunctuationKeepsLongerPauseAndQuestionStyle() {
        val cases = listOf(
            "Pierwsza część," to 140,
            "Pierwsza część;" to 260,
            "Pierwsza część:" to 190,
            "Pierwsza część." to 320,
            "Pierwsza część!" to 340,
            "Czy to działa?!" to 420
        )
        for ((first, punctuationPause) in cases) {
            for (ending in listOf("\n", "\r", "\r\n")) {
                for (count in 0..2) {
                    val separator = if (count == 0) " " else ending.repeat(count)
                    val source = first + separator + "Druga część."
                    val normalized = TtsPolishTextNormalizer.normalize(source)
                    val segments = normalized.prosodyPlan.segments
                    assertEquals(listOf(first, "Druga część."), segments.map { it.text })
                    val expected = when (count) {
                        0 -> punctuationPause
                        1 -> maxOf(punctuationPause, 360)
                        else -> 620
                    }
                    assertEquals(expected, segments.first().pauseAfterMs)
                    assertEquals(first.length, segments.first().sourceEndUtf16)
                    assertEquals(first.length + separator.length, segments.last().sourceStartUtf16)
                    if (first.endsWith("?!")) {
                        assertEquals(TtsProsodyStyle.QUESTION_RISING, segments.first().style)
                    }
                }
            }
        }
    }

    @Test
    fun paddedLineBreaksPreserveStructuralPausesAndExcludeLayoutWhitespace() {
        for (first in listOf("Pierwsza część", "Pierwsza część.", "Czy to działa?")) {
            for (ending in listOf("\n", "\r", "\r\n")) {
                for (count in 1..2) {
                    val separator = " \t" + List(count) { ending }.joinToString(" \t") + "\t "
                    val second = "Druga część"
                    val source = first + separator + second + " \t"
                    val normalized = TtsPolishTextNormalizer.normalize(source)
                    val segments = normalized.prosodyPlan.segments
                    assertEquals(source, normalized.text)
                    assertEquals(listOf(first, second), segments.map { it.text })
                    val expected = if (count == 2) 620 else if (first.endsWith("?")) 420 else 360
                    assertEquals(expected, segments.first().pauseAfterMs)
                    assertEquals(first.length, segments.first().sourceEndUtf16)
                    assertEquals(first.length + separator.length, segments.last().sourceStartUtf16)
                    segments.forEach { segment ->
                        assertEquals(segment.text, normalized.text.substring(segment.outputStartUtf16, segment.outputEndUtf16))
                        assertEquals(segment.text, source.substring(segment.sourceStartUtf16, segment.sourceEndUtf16))
                    }
                }
            }
        }
        val singleLine = TtsPolishTextNormalizer.normalize("Pierwsza część. \tDruga część.")
        assertEquals(320, singleLine.prosodyPlan.segments.first().pauseAfterMs)
    }

    @Test
    fun importantMedicalAndSafetyPhrasesAreSlowerAndEnunciated() {
        val plan = TtsProsodyAnalyzer.analyze(
            TtsPolishTextNormalizer.normalize("Uwaga: należy sprawdzić dawkę przed podaniem."),
            TtsProsodyProfile.MEDICAL
        )
        val important = plan.segments.first()

        assertEquals(TtsSpeechRate.SLOW, important.rate)
        assertEquals(TtsProsodyStyle.ENUNCIATED, important.style)
        assertEquals(TtsPitchRange.WIDE, important.pitchRange)
        assertTrue(important.emphasis.isNotEmpty())
    }

    @Test
    fun medicalMeasurementPhrasesAreSlowerInMedicalProfile() {
        val general = TtsPolishTextNormalizer.normalize(
            "Wynik wynosi 12,5 mg na kilogram.", TtsProsodyProfile.GENERAL
        )
        val medical = TtsPolishTextNormalizer.normalize(
            "Wynik wynosi 12,5 mg na kilogram.", TtsProsodyProfile.MEDICAL
        )

        assertEquals(TtsSpeechRate.NORMAL, general.prosodyPlan.segments.single().rate)
        assertEquals(TtsSpeechRate.SLOW, medical.prosodyPlan.segments.single().rate)
    }

    @Test
    fun longLowPriorityClausesAreReadSlightlyFaster() {
        val text = "To jest zwykły opis przebiegu czynności który zawiera wiele neutralnych informacji i nie zawiera żadnego ostrzeżenia ani szczególnego terminu wymagającego zwolnienia tempa czy wyraźniejszej artykulacji oraz przedstawia spokojny przebieg bez dodatkowych ostrzeżeń."
        val segment = TtsPolishTextNormalizer.normalize(text).prosodyPlan.segments.single()

        assertEquals(TtsSpeechRate.FAST, segment.rate)
        assertEquals(1.08f, segment.rate.multiplier, 0.0001f)
    }

    @Test
    fun onlyExplicitYesNoCzyQuestionsReceiveRisingQuestionStyle() {
        val yesNo = TtsPolishTextNormalizer.normalize("Czy przyjął Pan lek?").prosodyPlan.segments.single()
        val open = TtsPolishTextNormalizer.normalize("Kiedy przyjął Pan lek?").prosodyPlan.segments.single()

        assertEquals(TtsProsodyStyle.QUESTION_RISING, yesNo.style)
        assertEquals(TtsProsodyStyle.NEUTRAL, open.style)
    }

    @Test
    fun legalAndMedicalProfilesPreferFlatClearDeliveryForNeutralClauses() {
        val result = TtsPolishTextNormalizer.normalize("Dokument zawiera opis procedury.")
        val medical = TtsProsodyAnalyzer.analyze(result, TtsProsodyProfile.MEDICAL).segments.single()
        val legal = TtsProsodyAnalyzer.analyze(result, TtsProsodyProfile.LEGAL).segments.single()

        assertEquals(TtsProsodyStyle.CALM, medical.style)
        assertEquals(TtsPitchRange.FLAT, medical.pitchRange)
        assertEquals(TtsProsodyStyle.CALM, legal.style)
    }

    @Test
    fun matchaStyleTokenMappingUsesDocumentedPitchRateQuestionAxes() {
        val plan = TtsPolishTextNormalizer.normalize(
            "Dokument zawiera opis procedury. Czy należy sprawdzić dawkę?"
        ).prosodyPlan
        val neutral = plan.segments.first()
        val question = plan.segments.last()

        assertEquals(8, TtsMatchaStyleTokenMapper.tokenFor(neutral))
        assertEquals(13, TtsMatchaStyleTokenMapper.tokenFor(question))
    }

    @Test
    fun emptyInputHasAnEmptyDimensionallyValidPlan() {
        val result = TtsPolishTextNormalizer.normalize("")

        assertTrue(result.prosodyPlan.segments.isEmpty())
        assertEquals(0, result.prosodyPlan.normalizedTextLengthUtf16)
        assertEquals(0, result.prosodyPlan.sourceLengthUtf16)
    }
}
