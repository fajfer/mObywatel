# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Prevent direct links from depending on an expanded Help topic."""

import unittest
from html.parser import HTMLParser
from pathlib import Path


class FragmentDestinations(HTMLParser):
    def __init__(self):
        super().__init__()
        self.disclosure_depth = 0
        self.targets = []

    def handle_starttag(self, tag, attrs):
        if tag == "details":
            self.disclosure_depth += 1
        identifier = dict(attrs).get("id")
        if identifier in {"poczatek", "tematy"}:
            self.targets.append((identifier, self.disclosure_depth))

    def handle_endtag(self, tag):
        if tag == "details":
            self.disclosure_depth -= 1


class NeutralHelpFragmentDestinationTests(unittest.TestCase):
    def test_fragment_destinations_are_outside_the_expandable_topics(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        parser = FragmentDestinations()
        parser.feed(fixture.read_text(encoding="utf-8"))
        parser.close()
        self.assertEqual(parser.targets, [("poczatek", 0), ("tematy", 0)])
