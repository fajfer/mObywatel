// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class MailContactFiltersTest {
    private val a = MailContactCodec.create("Anna", "anna@example.org", listOf("Rodzina", "Praca"))
    private val b = MailContactCodec.create("Jan", "jan@example.org", listOf("Praca"))
    private val c = MailContactCodec.create("Kasia", "k@example.org")
    private val d = MailContactCodec.create("Piotr", "p@example.org", listOf("Pracownia"))
    private val source = listOf(a, b, c, d)

    @Test fun groupChoicesAreDistinctAndSorted() {
        assertEquals(listOf("Praca", "Pracownia", "Rodzina"), mailContactGroups(source))
        assertTrue(mailContactGroups(emptyList()).isEmpty())
    }

    @Test fun groupFilterMatchesExactLabelAndCombinesWithSearch() {
        assertEquals(listOf(a, b), filterMailContacts(source, "", "Praca"))
        assertEquals(listOf(a), filterMailContacts(source, "anna", "Praca"))
        assertEquals(listOf(c), filterMailContacts(source, "Kasia", null))
        assertTrue(filterMailContacts(source, "", "missing").isEmpty())
    }

    @Test fun matchesAllWordsInAnyOrderAcrossContactFields() {
        val accented = MailContactCodec.create("Żaneta Łącka", "z@example.org", listOf("Rehabilitacja"))
        val contacts = source + accented
        assertEquals(listOf(a), filterMailContacts(contacts, "rodzina anna", null))
        assertEquals(listOf(accented), filterMailContacts(contacts, "rehabilitacja\u00a0lacka\tzaneta", null))
        assertEquals(listOf(accented), filterMailContacts(contacts, "example.org zaneta", "Rehabilitacja"))
        assertTrue(filterMailContacts(contacts, "zaneta brak", null).isEmpty())
        assertTrue(filterMailContacts(contacts, "zaneta", "Praca").isEmpty())
        assertSame(contacts, filterMailContacts(contacts, "\u00a0 \t", null))
    }

    @Test fun emptyFiltersReuseOriginalListWithoutModifyingContacts() {
        assertSame(source, filterMailContacts(source, "  ", null))
        assertEquals(listOf(a, b, c, d), source)
    }
}
