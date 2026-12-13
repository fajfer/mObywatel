// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import pl.gov.obywatel.android.ai.tts.domain.TtsReadingPlanner
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

class AiReadingPlanPreviewTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun manualProfileAndTextChangesInvalidateTheOldReadingPlan() {
        composeRule.setContent { MaterialTheme { Column { AiReadingPlanPreview {} } } }
        composeRule.onNode(hasSetTextAction()).performTextInput("Pacjent ma objawy.")
        composeRule.onNodeWithText("Przygotuj tekst do czytania").performClick()
        awaitProfile("Medyczny")
        composeRule.onNodeWithText("Profil planu: Medyczny").assertIsDisplayed()
        composeRule.onNodeWithText("Profil: Automatyczny").performClick()
        composeRule.onNodeWithText("Edukacyjny").performClick()
        composeRule.onNodeWithText("Profil planu: Medyczny").assertDoesNotExist()
        composeRule.onNodeWithText("Przygotuj tekst do czytania").performClick()
        awaitProfile("Edukacyjny")
        composeRule.onNodeWithText("Profil planu: Edukacyjny").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextInput(" Następne zdanie.")
        composeRule.onNodeWithText("Profil planu: Edukacyjny").assertDoesNotExist()
        composeRule.onNodeWithText("Tekst po normalizacji").assertDoesNotExist()
    }

    private fun awaitProfile(label: String) {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Profil planu: $label").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test fun changingTextCancelsInFlightPreviewAndAllowsNewPreparation() {
        val entered = CompletableDeferred<Unit>()
        val stopped = CompletableDeferred<Unit>()
        composeRule.setContent {
            MaterialTheme {
                Column {
                    AiReadingPlanPreview(prepare = { text, profile ->
                        if (text == "Pierwszy tekst") {
                            entered.complete(Unit)
                            try { awaitCancellation() } finally { stopped.complete(Unit) }
                        } else TtsReadingPlanner.plan(text, prosodyProfileOverride = profile)
                    }) {}
                }
            }
        }
        val field = composeRule.onNode(hasSetTextAction())
        field.performTextInput("Pierwszy tekst")
        composeRule.onNodeWithText("Przygotuj tekst do czytania").performClick()
        composeRule.waitUntil(5_000) { entered.isCompleted }
        composeRule.onNodeWithText("Anuluj przygotowanie").assertIsDisplayed()
        field.performTextInput(" kolejna część")
        composeRule.waitUntil(5_000) { stopped.isCompleted }
        composeRule.onNodeWithText("Anuluj przygotowanie").assertDoesNotExist()
        composeRule.onNodeWithText("Tekst po normalizacji").assertDoesNotExist()
        composeRule.onNodeWithText("Przygotuj tekst do czytania").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Tekst po normalizacji").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("Pierwszy tekst kolejna część") and !hasSetTextAction()).assertIsDisplayed()
    }
}
