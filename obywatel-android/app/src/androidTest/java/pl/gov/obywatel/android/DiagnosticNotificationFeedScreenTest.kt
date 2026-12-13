// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import pl.gov.obywatel.android.ui.theme.ObywatelTheme

class DiagnosticNotificationFeedScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun feedReactsToDeveloperLevelAndLiveEvents() {
        val log = DiagnosticBuffer()
        composeRule.setContent {
            ObywatelTheme {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    DiagnosticNotificationFeed(log)
                }
            }
        }
        composeRule.onNodeWithTag("developer-notification-feed").assertDoesNotExist()
        composeRule.runOnIdle {
            log.setLevel(DiagnosticLevel.DEBUG)
            log.record(DiagnosticLevel.ERROR, DiagnosticComponent.MAIL, DiagnosticProtocol.LOCAL,
                DiagnosticStage.APPLICATION, DiagnosticOutcome.ERROR)
        }
        composeRule.onNodeWithText("ERROR · MAIL · APPLICATION").performScrollTo().assertIsDisplayed()
        composeRule.runOnIdle { log.setLevel(DiagnosticLevel.OFF) }
        composeRule.onNodeWithTag("developer-notification-feed").assertDoesNotExist()
    }
}
