// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class NextcloudSortOptionsTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun selectingLabelsChangesSortAndServerOrderRestoresDefault() {
        val selected = mutableStateOf<Long?>(null)
        composeRule.setContent {
            MaterialTheme {
                NextcloudSortOptions(listOf(1L to "Nazwa", 2L to "Liczba"), selected.value) {
                    selected.value = it
                }
            }
        }
        composeRule.onNodeWithText("Kolejność serwera").assertIsSelected()
        composeRule.onNodeWithText("Liczba").performClick().assertIsSelected()
        composeRule.onNodeWithText("Kolejność serwera").assertIsNotSelected()
        composeRule.onNodeWithText("Nazwa").performClick().assertIsSelected()
        composeRule.onNodeWithText("Liczba").assertIsNotSelected()
        composeRule.onNodeWithText("Kolejność serwera").performClick().assertIsSelected()
        composeRule.onNodeWithText("Nazwa").assertIsNotSelected()
    }

    @Test fun directionLabelTogglesOnlyWhenSortingIsEnabled() {
        val checked = mutableStateOf(false)
        val enabled = mutableStateOf(false)
        composeRule.setContent {
            MaterialTheme {
                NextcloudDescendingOption(checked.value, enabled.value) { checked.value = it }
            }
        }
        val direction = composeRule.onNodeWithText("Malejąco")
        direction.assertIsNotEnabled().assertIsOff()
        composeRule.runOnIdle { enabled.value = true }
        direction.assertIsEnabled().performClick().assertIsOn()
        direction.performClick().assertIsOff()
        composeRule.runOnIdle { enabled.value = false }
        direction.assertIsNotEnabled().assertIsOff()
    }
}
