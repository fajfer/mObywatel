# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Use the visible text as the name of each native Help control."""

import unittest
from html.parser import HTMLParser
from pathlib import Path


class NavigationNames(HTMLParser):
    def __init__(self):
        super().__init__()
        self.controls = []

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        if tag == "summary" or (tag == "a" and (values.get("href") or "").startswith("#")):
            overrides = sorted(values.keys() & {"aria-label", "aria-labelledby"})
            self.controls.append((tag, overrides))


class NeutralHelpNativeNameTests(unittest.TestCase):
    def test_fragment_links_and_topics_do_not_override_their_visible_names(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        parser = NavigationNames()
        parser.feed(fixture.read_text(encoding="utf-8"))
        parser.close()
        self.assertEqual(parser.controls, [("a", []), ("summary", []), ("summary", []), ("a", [])])
