# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Protect the text that gives standalone Help controls their native names."""

import unittest
from html.parser import HTMLParser
from pathlib import Path


class ExposedLabels(HTMLParser):
    void = frozenset("area base br col embed hr img input link meta param source track wbr".split())

    def __init__(self):
        super().__init__()
        self.stack = []
        self.labels = []

    def handle_starttag(self, tag, attrs):
        if tag in self.void:
            return
        attrs = dict(attrs)
        _, inherited, label = self.stack[-1] if self.stack else ("", False, None)
        hidden = inherited or "hidden" in attrs or "inert" in attrs or (
            (attrs.get("aria-hidden") or "").strip().lower() == "true"
        )
        href = attrs.get("href") or ""
        if tag == "summary" or (tag == "a" and href.startswith("#")):
            label = []
            self.labels.append((tag, href, label))
        self.stack.append((tag, hidden, label))

    def handle_data(self, data):
        if self.stack:
            _, hidden, label = self.stack[-1]
            if not hidden and label is not None:
                label.append(data)

    def handle_endtag(self, tag):
        for index in range(len(self.stack) - 1, -1, -1):
            if self.stack[index][0] == tag:
                del self.stack[index:]
                break


class NeutralHelpExposedLabelsTests(unittest.TestCase):
    def test_each_navigation_control_exposes_text_to_assistive_technology(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        parser = ExposedLabels()
        parser.feed(fixture.read_text(encoding="utf-8"))
        parser.close()
        self.assertEqual(len(parser.labels), 4, "Expected two links and two topic summaries.")
        for index, (tag, href, chunks) in enumerate(parser.labels):
            with self.subTest(control=index, tag=tag, href=href):
                self.assertTrue("".join(chunks).strip(), "The control's label must not be hidden.")
