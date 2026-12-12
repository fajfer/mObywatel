// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

/** Only existing settings screens, never a route derived from diagnostic text. */
internal enum class DiagnosticModuleDestination(val label: String, val route: String) {
    MAIL("Ustawienia poczty", "Ustawienia poczty"),
    NEXTCLOUD("Ustawienia Nextcloud", "Nextcloud"),
    AI("Ustawienia AI", "Ustawienia AI"),
    CATALOG("Baza dokumentów JSON", "Baza dokumentów JSON")
}

internal fun diagnosticModuleDestination(component: DiagnosticComponent): DiagnosticModuleDestination? =
    when (component) {
        DiagnosticComponent.MAIL -> DiagnosticModuleDestination.MAIL
        DiagnosticComponent.NEXTCLOUD, DiagnosticComponent.CARDDAV -> DiagnosticModuleDestination.NEXTCLOUD
        DiagnosticComponent.AI, DiagnosticComponent.CHATGPT -> DiagnosticModuleDestination.AI
        DiagnosticComponent.JSON_CATALOG -> DiagnosticModuleDestination.CATALOG
        else -> null
    }
