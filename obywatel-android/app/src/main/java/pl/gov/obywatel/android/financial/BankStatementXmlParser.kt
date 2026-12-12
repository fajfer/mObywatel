// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: CC0-1.0
package pl.gov.obywatel.android.financial

import android.util.Xml
import java.io.StringReader
import java.math.BigDecimal
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.LocalDate
import java.util.Locale
import org.xmlpull.v1.XmlPullParser
import pl.gov.obywatel.android.DiagnosticComponent
import pl.gov.obywatel.android.DiagnosticProtocol
import pl.gov.obywatel.android.DiagnosticStage
import pl.gov.obywatel.android.observeCommunication

/**
 * Parser formatu XML iPKO account-history.
 *
 * accountScopeId jest pseudonimem nadanym lokalnie przez aplikację/użytkownika.
 * Parser nie zapisuje numerów rachunków, nazwisk, adresów ani surowego opisu kontrahenta.
 */
object BankStatementXmlParser {
    private val referencePattern = Regex(
        """Referencje\s+własne\s+zleceniodawcy\s*:\s*([A-Za-z0-9_-]+)""",
        RegexOption.IGNORE_CASE
    )

    fun parse(xml: String, accountScopeId: String): List<BankStatementEntry> =
        observeCommunication(DiagnosticComponent.FINANCE, DiagnosticProtocol.LOCAL, DiagnosticStage.BANK_XML_PARSE) {
            parseInternal(xml, accountScopeId)
        }

    private fun parseInternal(xml: String, accountScopeId: String): List<BankStatementEntry> {
        val normalizedAccountScopeId = accountScopeId.trim()
        require(normalizedAccountScopeId.matches(Regex("[A-Za-z0-9._-]{1,64}"))) {
            "Pseudonim rachunku musi mieć 1–64 znaki: litery ASCII, cyfry, kropka, myślnik lub podkreślenie."
        }
        require(xml.isNotBlank()) { "Plik XML jest pusty." }
        require(xml.length <= MAX_XML_CHARACTERS) { "Dokument XML przekracza limit 10 MB." }

        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
        parser.setInput(StringReader(xml))

        val entries = mutableListOf<BankStatementEntry>()
        var current: Operation? = null
        var rootValidated = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (!rootValidated) {
                        require(parser.name == "account-history") {
                            "Nieobsługiwany dokument XML wyciągu bankowego."
                        }
                        rootValidated = true
                    }
                    when (parser.name) {
                        "operation" -> current = Operation()
                        "order-date" -> current?.orderDate = parser.nextText().trim()
                        "exec-date" -> current?.executionDate = parser.nextText().trim()
                        "type" -> current?.type = parser.nextText().trim()
                        "description" -> current?.description = parser.nextText().trim()
                        "amount" -> {
                            current?.currency = parser.getAttributeValue(null, "curr")?.trim()
                            current?.amount = parser.nextText().trim()
                        }
                    }
                }
                XmlPullParser.DOCDECL -> throw IllegalArgumentException(
                    "Deklaracje DTD i encje zewnętrzne są niedozwolone w pliku wyciągu."
                )
                XmlPullParser.ENTITY_REF -> throw IllegalArgumentException(
                    "Odwołania do encji XML są niedozwolone w pliku wyciągu."
                )
                XmlPullParser.END_TAG -> if (parser.name == "operation") {
                    val operation = current
                        ?: throw IllegalArgumentException("Nieprawidłowy element operation.")
                    require(entries.size < MAX_OPERATIONS) {
                        "Dokument XML zawiera zbyt wiele operacji (limit: $MAX_OPERATIONS)."
                    }
                    entries += operation.toEntry(normalizedAccountScopeId)
                    current = null
                }
            }
            event = parser.nextToken()
        }
        require(rootValidated) { "Dokument XML nie zawiera elementu account-history." }
        require(entries.isNotEmpty()) { "Dokument XML nie zawiera operacji do importu." }
        return entries
    }

    private fun Operation.toEntry(accountScopeId: String): BankStatementEntry {
        val dateText = executionDate.ifBlank { orderDate }
        require(dateText.isNotBlank()) { "Operacja XML nie zawiera daty wykonania ani zlecenia." }
        val date = try {
            LocalDate.parse(dateText)
        } catch (error: Exception) {
            throw IllegalArgumentException("Nieprawidłowa data operacji: $dateText", error)
        }
        val currencyCode = currency
            ?: throw IllegalArgumentException("Operacja XML nie zawiera kodu waluty.")
        val amountValue = amount
            ?: throw IllegalArgumentException("Operacja XML nie zawiera kwoty.")
        val decimal = try {
            BigDecimal(amountValue.replace(',', '.'))
        } catch (error: Exception) {
            throw IllegalArgumentException("Nieprawidłowa kwota operacji: $amountValue", error)
        }
        val reference = referencePattern.find(description)?.groupValues?.get(1)
        // Surowy opis może zawierać dane osobowe i numery rachunków. Dla wpisów bez
        // referencji zachowujemy tylko lokalny odcisk SHA-256 do stabilnej deduplikacji.
        val safeDescription = if (reference == null) {
            "iPKO-OP-" + sha256("$accountScopeId|$description")
        } else {
            ""
        }
        return BankStatementEntry(
            accountScopeId = accountScopeId.trim(),
            bookingDate = date,
            currencyCode = currencyCode.uppercase(Locale.ROOT),
            signedAmount = decimal,
            operationType = type,
            bankOperationReference = reference,
            description = safeDescription
        ).also { it.validate() }
    }

    private fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private const val MAX_XML_CHARACTERS = 10 * 1024 * 1024
    private const val MAX_OPERATIONS = 50_000

    private data class Operation(
        var orderDate: String = "",
        var executionDate: String = "",
        var type: String = "",
        var description: String = "",
        var currency: String? = null,
        var amount: String? = null
    )
}
