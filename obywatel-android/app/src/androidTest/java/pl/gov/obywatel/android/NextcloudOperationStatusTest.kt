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

class NextcloudOperationStatusTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun changingOperationStatusExposesPoliteLiveRegion() {
        val status = mutableStateOf("Połączenie zweryfikowane i zapisane.")
        val live = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        composeRule.setContent { MaterialTheme { NextcloudOperationStatus(status.value) } }
        composeRule.onNodeWithText(status.value).assertIsDisplayed().assert(live)
        composeRule.runOnIdle { status.value = "Operacja nie powiodła się." }
        composeRule.onNodeWithText("Połączenie zweryfikowane i zapisane.").assertDoesNotExist()
        composeRule.onNodeWithText("Operacja nie powiodła się.").assertIsDisplayed().assert(live)
        composeRule.runOnIdle { status.value = "" }
        composeRule.onNode(live).assertDoesNotExist()
    }
}
