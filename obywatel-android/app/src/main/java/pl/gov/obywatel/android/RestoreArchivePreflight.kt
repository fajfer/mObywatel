// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.json.JSONArray
import org.json.JSONObject

/**
 * Read-only structural validation of the known auxiliary archives before
 * profile or store mutation. Individual stores still validate content,
 * identifiers, file digests, ownership and device-specific constraints.
 */
internal object RestoreArchivePreflight {
    private val mapSections = setOf("churchDocumentArchive", "familyEntityDocumentArchive", "officialDocumentArchive")
    private val arraySections = mapOf(
        "signedPdfArchive" to listOf("documents"),
        "brandAssetArchive" to listOf("assets", "assignments"),
        "professionalQualificationArchive" to listOf("professions", "files"),
        "familyHealthArchive" to listOf("children"),
        "medicalHistoryArchive" to listOf("entries"),
        "importedAttachmentArchive" to listOf("documents"),
        "originalAttachmentArchive" to listOf("attachments"),
        "identityDocumentsArchive" to listOf("assets"),
        "localRegistryArchive" to listOf("entries"),
        "activityHistoryArchive" to listOf("entries")
    )

    fun validate(incoming: Map<String, String>) =
        observeCommunication(DiagnosticComponent.BACKUP, DiagnosticProtocol.LOCAL, DiagnosticStage.BACKUP_PREFLIGHT) {
            validateStructure(incoming)
        }

    private fun validateStructure(incoming: Map<String, String>) {
        for (section in mapSections) {
            incoming[section]?.let { raw ->
                validateSection(section) {
                    parseDocumentFields(raw)
                }
            }
        }
        for ((section, arrays) in arraySections) {
            val raw = incoming[section] ?: continue
            validateSection(section) {
                val root = JSONObject(raw)
                require(root.opt("version")?.toString()?.toIntOrNull() == 1)
                for (name in arrays) {
                    // Historic exports may omit optional arrays, but not supply
                    // malformed values that would otherwise be silently ignored.
                    val items = optionalArray(root, name)
                    require(section != "originalAttachmentArchive" || root.has(name))
                    val seen = mutableSetOf<String>()
                    var totalBytes = 0L
                    if (section == "importedAttachmentArchive") require(items.length() <= 100)
                    if (section == "originalAttachmentArchive") require(items.length() <= 200)
                    for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        if (section == "signedPdfArchive") validateSignedPdf(item, seen)
                        if (section == "localRegistryArchive") validateRegistryFile(item, seen)
                        if (section == "professionalQualificationArchive") {
                            if (name == "professions") {
                                require(seen.add(item.getString("id")))
                                item.getString("profession")
                            } else {
                                validateFileId(item, seen)
                                item.getString("name")
                                item.getString("mimeType")
                                decodeBounded(item.getString("bytes"), 25 * 1024 * 1024).fill(0)
                            }
                        }
                        if (section == "importedAttachmentArchive") {
                            require(pl.gov.obywatel.android.data.isSupportedDocumentMimeType(item.getString("mimeType").trim().lowercase()))
                            val bytes = decodeBounded(item.getString("bytes"), 25 * 1024 * 1024)
                            try {
                                totalBytes += bytes.size
                                require(totalBytes <= 50L * 1024 * 1024)
                            } finally {
                                bytes.fill(0)
                            }
                        }
                        if (section == "originalAttachmentArchive") {
                            require(item.getString("documentId").matches(Regex("[A-Za-z0-9_.:-]{1,128}")))
                            val archivedId = item.optString("id")
                            if (archivedId.isNotBlank()) {
                                require(archivedId.matches(Regex("[A-Za-z0-9-]{1,64}")) && seen.add(archivedId))
                            }
                            item.getString("name")
                            val mime = item.getString("mime").substringBefore(';').trim().lowercase()
                            val bytes = decodeOriginalAttachmentBase64(item.getString("dataBase64"), 25 * 1024 * 1024)
                            try {
                                totalBytes += bytes.size
                                require(totalBytes <= 50L * 1024 * 1024)
                                validateOriginalAttachmentPayload(mime, bytes)
                            } finally {
                                bytes.fill(0)
                            }
                        }
                        if (section == "familyHealthArchive") {
                            val vaccines = optionalArray(item, "vaccines")
                            for (j in 0 until vaccines.length()) vaccines.getJSONObject(j)
                        }
                        if (section == "medicalHistoryArchive") {
                            val images = optionalArray(item, "images")
                            for (j in 0 until images.length()) require(images.get(j) is String)
                        }
                    }
                }
                if (section == "identityDocumentsArchive") {
                    for (name in listOf("orgs", "signatures", "templates")) {
                        if (!root.has(name)) continue
                        val items = JSONArray(root.getString(name))
                        for (i in 0 until items.length()) items.getJSONObject(i)
                    }
                }
            }
        }
    }

    /** Shared parser for the three unversioned document-field map stores. */
    fun parseDocumentFields(raw: String): Map<String, Map<String, String>> {
        val root = JSONObject(raw)
        val restored = linkedMapOf<String, Map<String, String>>()
        root.keys().forEach { id ->
            require(id.matches(Regex("[A-Za-z0-9_-]{1,96}"))) { "Nieprawidłowy identyfikator dokumentu." }
            val item = root.getJSONObject(id)
            val fields = linkedMapOf<String, String>()
            item.keys().forEach { key ->
                require(key.isNotBlank() && key.length <= 256) { "Nieprawidłowa nazwa pola dokumentu." }
                val value = item.get(key)
                require(value is String) { "Nieprawidłowy typ pola dokumentu." }
                fields[key] = value
            }
            restored[id] = fields
        }
        return restored
    }

    private fun validateSignedPdf(item: JSONObject, seen: MutableSet<String>) {
        validateFileId(item, seen)
        item.getString("name")
        val pdf = decodeBounded(item.getString("pdf"), 50 * 1024 * 1024)
        try {
            require(pdf.size >= 6 && String(pdf, 0, 5, Charsets.US_ASCII) == "%PDF-")
        } finally {
            pdf.fill(0)
        }
        if (item.has("signature")) {
            decodeBounded(item.getString("signature"), 10 * 1024 * 1024).fill(0)
        }
    }

    private fun validateRegistryFile(item: JSONObject, seen: MutableSet<String>) {
        validateFileId(item, seen)
        item.getString("title")
        val bytes = decodeBounded(item.getString("bytes"), 50 * 1024 * 1024)
        try {
            val actual = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it) }
            require(actual.equals(item.getString("sha256"), ignoreCase = true))
        } finally {
            bytes.fill(0)
        }
    }

    private fun validateFileId(item: JSONObject, seen: MutableSet<String>) {
        val id = item.getString("id")
        require(id.matches(Regex("[A-Fa-f0-9-]{16,64}")) && seen.add(id))
    }

    private fun decodeBounded(value: String, limit: Int): ByteArray {
        require(value.isNotEmpty() && value.length.toLong() <= ((limit.toLong() + 2) / 3) * 4)
        val decoded = java.util.Base64.getDecoder().decode(value)
        if (decoded.isEmpty() || decoded.size > limit) {
            decoded.fill(0)
            throw IllegalArgumentException("Nieprawidłowy rozmiar danych załącznika.")
        }
        return decoded
    }

    private fun optionalArray(root: JSONObject, name: String): JSONArray =
        if (root.has(name)) root.getJSONArray(name) else JSONArray()

    private inline fun validateSection(section: String, block: () -> Unit) {
        try {
            block()
        } catch (_: Exception) {
            // Parser errors may contain private values; do not surface them.
            throw IllegalArgumentException("Nieprawidłowa struktura sekcji archiwum: $section.")
        }
    }
}
