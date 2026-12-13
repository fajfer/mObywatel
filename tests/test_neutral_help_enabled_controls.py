# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""The Help demo's working navigation must not be announced as unavailable."""

import unittest
from html.parser import HTMLParser
from pathlib import Path


class NavigationAvailability(HTMLParser):
    void = frozenset("area base br col embed hr img input link meta param source track wbr".split())

    def __init__(self):
        super().__init__()
        self.ancestors = []
        self.controls = []

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        disabled = (values.get("aria-disabled") or "").strip().lower() == "true"
        disabled = disabled or any(state for _, state in self.ancestors)
        href = values.get("href") or ""
        if tag == "summary" or (tag == "a" and href.startswith("#")):
            self.controls.append((href if tag == "a" else tag, disabled))
        if tag not in self.void:
            self.ancestors.append((tag, disabled))

    def handle_endtag(self, tag):
        for index in range(len(self.ancestors) - 1, -1, -1):
            if self.ancestors[index][0] == tag:
                del self.ancestors[index:]
                break


class NeutralHelpEnabledControlsTests(unittest.TestCase):
    def test_native_navigation_is_not_marked_disabled_on_controls_or_ancestors(self):
        fixture = (
            Path(__file__).resolve().parents[1]
            / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        )
        parsed = NavigationAvailability()
        parsed.feed(fixture.read_text(encoding="utf-8"))
        parsed.close()
        self.assertEqual(
            parsed.controls,
            [("#tematy", False), ("summary", False), ("summary", False), ("#poczatek", False)],
            "working navigation must stay available to assistive technology",
        )
