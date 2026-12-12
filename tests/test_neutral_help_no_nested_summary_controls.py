# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Prevent a second keyboard stop inside a Help disclosure control."""

import unittest
from html.parser import HTMLParser
from pathlib import Path


class SummaryControls(HTMLParser):
    def __init__(self):
        super().__init__()
        self.in_summary = False
        self.summary_count = 0
        self.nested_controls = []

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        if self.in_summary and (
            tag in {"button", "input", "select", "textarea", "summary"}
            or (tag == "a" and "href" in values)
            or "tabindex" in values
        ):
            self.nested_controls.append(tag)
        if tag == "summary":
            self.in_summary = True
            self.summary_count += 1

    def handle_endtag(self, tag):
        if tag == "summary":
            self.in_summary = False


class NeutralHelpSummaryControlsTests(unittest.TestCase):
    def test_native_summary_is_the_only_control_in_each_topic_heading(self):
        fixture = (
            Path(__file__).resolve().parents[1]
            / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        )
        parsed = SummaryControls()
        parsed.feed(fixture.read_text(encoding="utf-8"))
        parsed.close()
        self.assertEqual(parsed.summary_count, 2)
        self.assertEqual(parsed.nested_controls, [], "Topic heading adds another tab stop")
