// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.runtime.mutableStateOf
import org.junit.Assert.assertEquals
import androidx.compose.material3.Text
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import org.junit.Rule
import org.junit.Test

class InlineMenuEntryTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun entriesExpandIndependentlyWithoutNavigation() {
        composeRule.setContent {
            MaterialTheme {
                Column {
                    InlineMenuEntry("A", "Opis A", "inline-a") { Text("Treść A") }
                    InlineMenuEntry("B", "Opis B", "inline-b") { Text("Treść B") }
                }
            }
        }
        composeRule.onNodeWithText("Treść A").assertDoesNotExist()
        composeRule.onNodeWithTag("inline-a").performClick()
        composeRule.onNodeWithText("Treść A").assertIsDisplayed()
        composeRule.onNodeWithTag("inline-b").performClick()
        composeRule.onNodeWithText("Treść A").assertIsDisplayed()
        composeRule.onNodeWithText("Treść B").assertIsDisplayed()
        composeRule.onNodeWithTag("inline-a").performClick()
        composeRule.onNodeWithText("Treść A").assertDoesNotExist()
        composeRule.onNodeWithText("Treść B").assertIsDisplayed()
    }

    @Test fun controlledEntryUsesParentStateAndReportsRequestedChanges() {
        val expanded = mutableStateOf(false)
        val requests = mutableListOf<Boolean>()
        composeRule.setContent {
            MaterialTheme {
                InlineMenuEntry("A", "Opis", "inline-controlled",
                    expandedState = expanded.value,
                    onExpandedChange = { requests.add(it) }) { Text("Treść kontrolowana") }
            }
        }
        composeRule.onNodeWithTag("inline-controlled").performClick()
        composeRule.onNodeWithText("Treść kontrolowana").assertDoesNotExist()
        composeRule.runOnIdle {
            assertEquals(listOf(true), requests)
            expanded.value = true
        }
        composeRule.onNodeWithText("Treść kontrolowana").assertIsDisplayed()
        composeRule.onNodeWithTag("inline-controlled").performClick()
        composeRule.onNodeWithText("Treść kontrolowana").assertIsDisplayed()
        composeRule.runOnIdle {
            assertEquals(listOf(true, false), requests)
            expanded.value = false
        }
        composeRule.onNodeWithText("Treść kontrolowana").assertDoesNotExist()
    }

    @Test fun disabledExpandedEntryRejectsChildCollapseUntilOperationEnds() {
        val enabled = mutableStateOf(false)
        val expanded = mutableStateOf(true)
        val requests = mutableListOf<Boolean>()
        composeRule.setContent {
            MaterialTheme {
                InlineMenuEntry("A", "Opis", "inline-busy",
                    expandedState = expanded.value, enabled = enabled.value,
                    onExpandedChange = { requests.add(it); expanded.value = it }) { collapse ->
                    Button(onClick = collapse) { Text("Zamknij formularz") }
                }
            }
        }
        composeRule.onNodeWithTag("inline-busy").assertIsNotEnabled()
        composeRule.onNodeWithText("Zamknij formularz").performClick()
        composeRule.onNodeWithText("Zamknij formularz").assertIsDisplayed()
        composeRule.runOnIdle {
            assertEquals(emptyList<Boolean>(), requests)
            enabled.value = true
        }
        composeRule.onNodeWithTag("inline-busy").assertIsEnabled()
        composeRule.onNodeWithText("Zamknij formularz").performClick()
        composeRule.onNodeWithText("Zamknij formularz").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(listOf(false), requests) }
    }

    @Test fun independentlyExpandedRowsRestoreTheirOwnState() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            MaterialTheme {
                Column {
                    InlineMenuEntry("A", "Opis A", "restore-a") { Text("Treść A") }
                    InlineMenuEntry("B", "Opis B", "restore-b") { Text("Treść B") }
                }
            }
        }
        composeRule.onNodeWithTag("restore-a").performClick()
        composeRule.onNodeWithText("Treść A").assertIsDisplayed()
        composeRule.onNodeWithText("Treść B").assertDoesNotExist()
        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithText("Treść A").assertIsDisplayed()
        composeRule.onNodeWithText("Treść B").assertDoesNotExist()
        composeRule.onNodeWithTag("restore-a").performClick()
        composeRule.onNodeWithTag("restore-b").performClick()
        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithText("Treść A").assertDoesNotExist()
        composeRule.onNodeWithText("Treść B").assertIsDisplayed()
    }

    @Test fun qrMenuOffersExpandBeforeCreatingOrScanning() {
        composeRule.setContent { MaterialTheme { QrToolsScreen() } }
        composeRule.onNodeWithTag("qr-create-offer").assertDoesNotExist()
        composeRule.onNodeWithTag("qr-section-create").performScrollTo().performClick()
        composeRule.onNodeWithTag("qr-create-offer").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("qr-offer-image").assertDoesNotExist()
        composeRule.onNodeWithTag("qr-section-scan").performScrollTo().performClick()
        composeRule.onNodeWithTag("qr-scan-offer").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("qr-create-offer").assertExists()
        composeRule.onNodeWithTag("qr-section-create").performScrollTo().performClick()
        composeRule.onNodeWithTag("qr-create-offer").assertDoesNotExist()
        composeRule.onNodeWithTag("qr-scan-offer").assertExists()
        composeRule.onNodeWithTag("qr-section-create").performScrollTo().performClick()
        composeRule.onNodeWithTag("qr-create-offer").assertExists()
        composeRule.onNodeWithTag("qr-offer-image").assertDoesNotExist()
    }
}
