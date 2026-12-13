// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class MailContactFilterSummaryTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun clearActionResetsBothFiltersAndRestoresResultCount() {
        val contacts = listOf(
            MailContactCodec.create("Anna", "anna@example.org", listOf("Praca")),
            MailContactCodec.create("Jan", "jan@example.org", listOf("Dom"))
        )
        val query = mutableStateOf("anna")
        val group = mutableStateOf<String?>("Praca")
        composeRule.setContent {
            MaterialTheme {
                val matching = filterMailContacts(contacts, query.value, group.value)
                MailContactFilterSummary(matching.size, contacts.size,
                    query.value.isNotEmpty() || group.value != null) {
                    query.value = ""
                    group.value = null
                }
            }
        }
        composeRule.onNodeWithText("1 z 2 kontaktów").assertIsDisplayed()
        composeRule.onNodeWithText("Wyczyść filtry").performClick()
        composeRule.onNodeWithText("2 z 2 kontaktów").assertIsDisplayed()
        composeRule.onNodeWithText("Wyczyść filtry").assertDoesNotExist()
    }
}
