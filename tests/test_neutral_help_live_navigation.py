# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Keep standalone Help destinations and controls in the live page."""

import unittest
from html.parser import HTMLParser
from pathlib import Path


class LiveNavigation(HTMLParser):
    def __init__(self):
        super().__init__()
        self.containers = []
        self.navigation = []

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag in {"template", "dialog"}:
            self.containers.append((tag, tag == "template" or "open" not in attrs))
        target_id = attrs.get("id")
        href = attrs.get("href") or ""
        if target_id in {"poczatek", "tematy"} or tag == "summary" or (tag == "a" and href.startswith("#")):
            blockers = [name for name, blocked in self.containers if blocked]
            self.navigation.append((target_id or href or tag, blockers))

    def handle_endtag(self, tag):
        if self.containers and self.containers[-1][0] == tag:
            self.containers.pop()


class NeutralHelpLiveNavigationTests(unittest.TestCase):
    def test_targets_and_controls_are_not_in_a_template_or_closed_dialog(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        parser = LiveNavigation()
        parser.feed(fixture.read_text(encoding="utf-8"))
        parser.close()
        self.assertEqual(len(parser.navigation), 6)
        for name, blockers in parser.navigation:
            with self.subTest(control=name):
                self.assertEqual(blockers, [], "Navigation belongs in the live page.")
