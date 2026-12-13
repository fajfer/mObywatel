// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

/** Suggestions based on a typed observation, not a diagnosis of the root cause. */
internal fun diagnosticRemediationHint(error: DiagnosticError?): String = when (error) {
    DiagnosticError.AUTHENTICATION -> "Sprawdź konfigurację konta, metodę logowania i uprawnienia. Odmowa nie przesądza o błędnym haśle."
    DiagnosticError.TLS -> "Sprawdź datę urządzenia i ważność certyfikatu usługi. Nie wyłączaj weryfikacji certyfikatów."
    DiagnosticError.DNS -> "Sprawdź dostępność sieci i ustawienia rozwiązywania nazw."
    DiagnosticError.TIMEOUT -> "Sprawdź dostępność usługi i ponów bezpieczną operację po ustaniu opóźnienia."
    DiagnosticError.CONNECTION -> "Sprawdź łączność i dostępność skonfigurowanej usługi."
    DiagnosticError.CONFIGURATION -> "Sprawdź wymagane ustawienia danego modułu."
    DiagnosticError.MAIL -> "Sprawdź ustawienia i komunikaty dostawcy poczty."
    DiagnosticError.HTTP_STATUS -> "Sprawdź zarejestrowany kod HTTP i dokumentację usługi."
    DiagnosticError.PERMISSION -> "Sprawdź wymagane uprawnienia i zakres autoryzacji."
    DiagnosticError.RATE_LIMIT -> "Respektuj ograniczenie częstotliwości; ponów zgodnie z zaleceniami usługi."
    DiagnosticError.SERVER -> "Sprawdź dostępność usługi i jej komunikaty o awariach."
    DiagnosticError.SERVICE_UNAVAILABLE -> "Sprawdź, czy usługa jest dostępna; unikaj wielokrotnych natychmiastowych prób."
    DiagnosticError.PROTOCOL -> "Sprawdź zgodność konfiguracji z obsługiwanym protokołem."
    DiagnosticError.CONFLICT -> "Odczytaj aktualny stan i uzgodnij konflikt przed ponownym zapisem."
    DiagnosticError.OTHER, null -> "Brak jednoznacznej przyczyny. Sprawdź powiązane etapy operacji i powtórz diagnostykę w razie potrzeby."
}
