// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.util.Locale

private val CONTACT_QUERY_WHITESPACE = Regex("[\\s\\p{Z}]+")

internal fun mailContactGroups(contacts: List<MailContact>): List<String> = contacts
    .flatMap { it.groups }.filter { it.isNotBlank() }.distinct()
    .sortedWith(compareBy<String> { it.lowercase(Locale.ROOT) }.thenBy { it })

internal fun filterMailContacts(contacts: List<MailContact>, query: String, group: String?): List<MailContact> {
    val terms = query.split(CONTACT_QUERY_WHITESPACE).filter { it.isNotBlank() }
        .distinct().map(::MailContactSearchTerm)
    if (terms.isEmpty() && group == null) return contacts
    return contacts.filter { contact ->
        (group == null || group in contact.groups) && terms.all { contact.matches(it) }
    }
}
