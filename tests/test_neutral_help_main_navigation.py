# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Keep the whole Help navigation in its main landmark."""

import unittest
from html.parser import HTMLParser
from pathlib import Path


class MainNavigation(HTMLParser):
    def __init__(self):
        super().__init__()
        self.main_depth = 0
        self.controls = []

    def handle_starttag(self, tag, attrs):
        if tag == "main":
            self.main_depth += 1
        href = dict(attrs).get("href") or ""
        if tag == "a" and href.startswith("#"):
            self.controls.append((href, self.main_depth))
        elif tag == "summary":
            self.controls.append(("topic", self.main_depth))

    def handle_endtag(self, tag):
        if tag == "main":
            self.main_depth -= 1


class NeutralHelpMainNavigationTests(unittest.TestCase):
    def test_fragment_links_and_topics_stay_inside_main(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        parser = MainNavigation()
        parser.feed(fixture.read_text(encoding="utf-8"))
        parser.close()
        self.assertEqual(parser.controls, [("#tematy", 1), ("topic", 1), ("topic", 1), ("#poczatek", 1)])
