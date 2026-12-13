# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Keep each visible navigation label paired with the right destination."""

import unittest
from html.parser import HTMLParser
from pathlib import Path


class LinkLabels(HTMLParser):
    def __init__(self):
        super().__init__()
        self.links = []
        self.href = None
        self.label = []

    def handle_starttag(self, tag, attrs):
        if tag == "a":
            self.href = dict(attrs).get("href")
            self.label = []

    def handle_data(self, data):
        if self.href:
            self.label.append(data)

    def handle_endtag(self, tag):
        if tag == "a" and self.href:
            self.links.append((self.href, " ".join("".join(self.label).split())))
            self.href = None


class NeutralHelpLinkPurposeTests(unittest.TestCase):
    def test_labels_describe_their_own_fragment_destinations(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        parser = LinkLabels()
        parser.feed(fixture.read_text(encoding="utf-8"))
        parser.close()
        self.assertEqual(
            parser.links,
            [("#tematy", "Przejdź do tematów"), ("#poczatek", "Wróć na początek strony")],
        )
