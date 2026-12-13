# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Keep Polish navigation names in the document's declared language."""

from html.parser import HTMLParser
from pathlib import Path
import unittest


class NavigationLanguage(HTMLParser):
    void = frozenset("area base br col embed hr img input link meta param source track wbr".split())

    def __init__(self):
        super().__init__()
        self.stack = []
        self.labels = []

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        _, inherited, inside = self.stack[-1] if self.stack else ("", "", False)
        language = (values.get("lang", inherited) or "").lower()
        link = tag == "a" and (values.get("href") or "").startswith("#")
        if tag not in self.void:
            self.stack.append((tag, language, inside or link or tag == "summary"))

    def handle_data(self, data):
        if self.stack and self.stack[-1][2] and data.strip():
            self.labels.append((data.strip(), self.stack[-1][1]))

    def handle_endtag(self, tag):
        for index in range(len(self.stack) - 1, -1, -1):
            if self.stack[index][0] == tag:
                del self.stack[index:]
                break


class NeutralHelpNavigationLanguageTests(unittest.TestCase):
    def test_polish_navigation_labels_inherit_polish_pronunciation(self):
        fixture = (
            Path(__file__).resolve().parents[1]
            / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        )
        parsed = NavigationLanguage()
        parsed.feed(fixture.read_text(encoding="utf-8"))
        parsed.close()
        self.assertTrue(parsed.labels, "navigation must have visible labels")
        for label, language in parsed.labels:
            with self.subTest(label=label):
                self.assertEqual(language.split("-", 1)[0], "pl", "keep Polish navigation labels in Polish")
