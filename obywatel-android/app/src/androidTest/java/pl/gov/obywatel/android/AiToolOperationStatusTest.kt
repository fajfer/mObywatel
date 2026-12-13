// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class AiToolOperationStatusTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun changingStatusExposesPoliteLiveRegionOnlyWhenNonBlank() {
        val status = mutableStateOf("")
        val live = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        composeRule.setContent { MaterialTheme { AiToolOperationStatus(status.value) } }
        composeRule.onNode(live).assertDoesNotExist()
        composeRule.runOnIdle { status.value = "Przekazano polecenie." }
        composeRule.onNodeWithText("Przekazano polecenie.").assertIsDisplayed().assert(live)
        composeRule.runOnIdle { status.value = "Nie można przygotować tekstu." }
        composeRule.onNodeWithText("Przekazano polecenie.").assertDoesNotExist()
        composeRule.onNodeWithText("Nie można przygotować tekstu.").assertIsDisplayed().assert(live)
        composeRule.runOnIdle { status.value = " " }
        composeRule.onNode(live).assertDoesNotExist()
    }
}
