// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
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
        composeRule.onNodeWithText("Profil planu: Medyczny").assertIsDisplayed()
        composeRule.onNodeWithText("Profil: Automatyczny").performClick()
        composeRule.onNodeWithText("Edukacyjny").performClick()
        composeRule.onNodeWithText("Profil planu: Medyczny").assertDoesNotExist()
        composeRule.onNodeWithText("Przygotuj tekst do czytania").performClick()
        composeRule.onNodeWithText("Profil planu: Edukacyjny").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextInput(" Następne zdanie.")
        composeRule.onNodeWithText("Profil planu: Edukacyjny").assertDoesNotExist()
        composeRule.onNodeWithText("Tekst po normalizacji").assertDoesNotExist()
    }
}
