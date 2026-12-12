// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticModuleDestinationTest {
    @Test fun supportedComponentsResolveToExistingSettingsRoutes() {
        assertEquals("Ustawienia poczty", diagnosticModuleDestination(DiagnosticComponent.MAIL)?.route)
        assertEquals("Nextcloud", diagnosticModuleDestination(DiagnosticComponent.NEXTCLOUD)?.route)
        assertEquals("Ustawienia AI", diagnosticModuleDestination(DiagnosticComponent.AI)?.route)
        assertEquals("Ustawienia AI", diagnosticModuleDestination(DiagnosticComponent.CHATGPT)?.route)
        assertEquals("Baza dokumentów JSON", diagnosticModuleDestination(DiagnosticComponent.JSON_CATALOG)?.route)
    }

    @Test fun unsupportedComponentsNeverProduceArbitraryRoutes() {
        val supported = setOf(DiagnosticComponent.MAIL, DiagnosticComponent.NEXTCLOUD,
            DiagnosticComponent.AI, DiagnosticComponent.CHATGPT, DiagnosticComponent.JSON_CATALOG)
        DiagnosticComponent.entries.filterNot { it in supported }.forEach {
            assertNull(diagnosticModuleDestination(it))
        }
    }

    @Test fun routeAllowlistContainsOnlyFourKnownSettingsScreens() {
        assertEquals(setOf("Ustawienia poczty", "Nextcloud", "Ustawienia AI", "Baza dokumentów JSON"),
            DiagnosticModuleDestination.entries.map { it.route }.toSet())
    }
}
