// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: CC0-1.0
package pl.gov.obywatel.android

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PreviewReducedMotionControlsTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun systemDisabledMotionShowsDisabledControlAndExplanation() {
        composeRule.setContent {
            MaterialTheme { PreviewMotionControls(false, false, {}, motionAllowed = false) }
        }
        composeRule.onNodeWithText("Animuj").assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Animacja niedostępna"))
        composeRule.onNodeWithText("Animacja niedostępna: system ogranicza ruch.").assertIsDisplayed()
        composeRule.onNodeWithText("Podgląd bez czujnika ruchu").assertDoesNotExist()
    }

    @Test fun blockedMotionOffersHelpWithoutEnablingMotion() {
        var calls = 0
        composeRule.setContent {
            MaterialTheme { PreviewMotionControls(false, false, { calls++ }, motionAllowed = false) }
        }
        composeRule.onNodeWithText("Dlaczego animacja jest niedostępna?").assertIsEnabled().performClick()
        composeRule.onNodeWithText("Ograniczenia animacji").assertIsDisplayed()
        composeRule.onNodeWithText("Zamknij").performClick()
        composeRule.onNodeWithText("Ograniczenia animacji").assertDoesNotExist()
        composeRule.onNodeWithText("Animuj").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(0, calls) }
    }

    @Test fun pausedPreviewOffersHelpWithoutInvokingMotion() {
        var calls = 0
        composeRule.setContent {
            MaterialTheme {
                PreviewMotionControls(false, false, { calls++ }, motionAllowed = true,
                    readAvailable = true, resumed = false)
            }
        }
        composeRule.onNodeWithText("Animuj").assertIsNotEnabled()
        composeRule.onNodeWithText("Dlaczego animacja jest niedostępna?").performClick()
        composeRule.onNodeWithText("Ograniczenia animacji").assertIsDisplayed()
        composeRule.onNodeWithText("Zamknij").performClick()
        composeRule.onNodeWithText("Animuj").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(0, calls) }
    }

    @Test fun unavailablePreferenceReadOffersHelpWithoutInvokingMotion() {
        var calls = 0
        composeRule.setContent {
            MaterialTheme {
                PreviewMotionControls(false, false, { calls++ }, motionAllowed = true,
                    readAvailable = false, resumed = true)
            }
        }
        composeRule.onNodeWithText("Animuj").assertIsNotEnabled()
        composeRule.onNodeWithText("Dlaczego animacja jest niedostępna?").performClick()
        composeRule.onNodeWithText("Ograniczenia animacji").assertIsDisplayed()
        composeRule.onNodeWithText("Zamknij").performClick()
        composeRule.onNodeWithText("Animuj").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(0, calls) }
    }

    @Test fun restoringPreferenceRestoresControlWithoutClaimingActiveMotion() {
        val allowed = mutableStateOf(false)
        composeRule.setContent {
            MaterialTheme { PreviewMotionControls(false, false, {}, motionAllowed = allowed.value) }
        }
        composeRule.runOnIdle { allowed.value = true }
        composeRule.onNodeWithText("Animuj").assertIsEnabled()
        composeRule.onNodeWithText("Animacja niedostępna: system ogranicza ruch.").assertDoesNotExist()
    }

    @Test fun restoredPreferenceRequiresExplicitActionAndDoesNotTriggerCallback() {
        val allowed = mutableStateOf(false)
        var calls = 0
        composeRule.setContent {
            MaterialTheme { PreviewMotionControls(false, false, { calls++ }, motionAllowed = allowed.value) }
        }
        composeRule.onNodeWithText("Animuj").assertIsNotEnabled()
        composeRule.runOnIdle { allowed.value = true }
        composeRule.onNodeWithText("Animuj").assertIsEnabled()
        composeRule.runOnIdle { assertEquals(0, calls) }
        composeRule.onNodeWithText("Animuj").performClick()
        composeRule.runOnIdle { assertEquals(1, calls) }
        composeRule.runOnIdle { allowed.value = false }
        composeRule.onNodeWithText("Animuj").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(1, calls) }
    }
    @Test fun failedReadShowsDifferentMessageAndRecoversControl() {
        val available = mutableStateOf(false)
        composeRule.setContent {
            MaterialTheme {
                PreviewMotionControls(false, false, {}, motionAllowed = available.value,
                    readAvailable = available.value)
            }
        }
        composeRule.onNodeWithText("Animuj").assertIsNotEnabled()
        composeRule.onNodeWithText("Nie można odczytać ustawienia animacji Androida. Odczyt zostanie ponowiony automatycznie.").assertIsDisplayed()
        composeRule.onNodeWithText("Animacja niedostępna: system ogranicza ruch.").assertDoesNotExist()
        composeRule.runOnIdle { available.value = true }
        composeRule.onNodeWithText("Animuj").assertIsEnabled()
        composeRule.onNodeWithText("Nie można odczytać ustawienia animacji Androida. Odczyt zostanie ponowiony automatycznie.").assertDoesNotExist()
    }
}
