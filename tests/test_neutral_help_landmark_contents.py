# SPDX-License-Identifier: CC0-1.0
# SPDX-FileCopyrightText: 2026 bartoszruta26-droid

"""Check what is reachable inside the named topics landmark."""

import unittest
from html.parser import HTMLParser
from pathlib import Path


class TopicsParser(HTMLParser):
    void = frozenset("area base br col embed hr img input link meta param source track wbr".split())
    def __init__(self):
        super().__init__()
        self.section_depth = 0
        self.topics_depth = None
        self.topic_sections = 0
        self.topic_heading_inside = []
        self.controls_inside = []
        self.links = []
        self.stack = []
        self.heading_suppression = []

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        hidden = (
            "hidden" in attrs or "inert" in attrs
            or (attrs.get("aria-hidden") or "").strip().lower() == "true"
        )
        ancestor_hidden = bool(self.stack and self.stack[-1][1])
        if tag not in self.void:
            self.stack.append((tag, hidden or ancestor_hidden))
        if tag in {"h1", "h2"} and attrs.get("id") in {"poczatek", "tematy"}:
            self.heading_suppression.append((attrs["id"], hidden or ancestor_hidden))
        if tag == "section":
            self.section_depth += 1
            if attrs.get("aria-labelledby") == "tematy":
                self.topics_depth = self.section_depth
                self.topic_sections += 1
        elif tag == "h2" and attrs.get("id") == "tematy":
            self.topic_heading_inside.append(self.topics_depth is not None)
        elif tag == "summary":
            self.controls_inside.append(self.topics_depth is not None)
        elif tag == "a":
            self.links.append((attrs.get("href"), self.topics_depth is not None))

    def handle_endtag(self, tag):
        for index in range(len(self.stack) - 1, -1, -1):
            if self.stack[index][0] == tag:
                del self.stack[index:]
                break
        if tag == "section":
            if self.section_depth == self.topics_depth:
                self.topics_depth = None
            self.section_depth -= 1


class NeutralHelpLandmarkContentsTests(unittest.TestCase):
    def test_topics_landmark_contains_both_controls_without_swallowing_page_links(self):
        root = Path(__file__).resolve().parents[1]
        fixture = root / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        parsed = TopicsParser()
        parsed.feed(fixture.read_text(encoding="utf-8"))
        parsed.close()

        self.assertEqual(parsed.topic_sections, 1)
        self.assertEqual(parsed.topic_heading_inside, [True])
        self.assertEqual(parsed.controls_inside, [True, True])
        self.assertEqual(parsed.links, [("#tematy", False), ("#poczatek", False)])

    def test_fragment_headings_are_not_suppressed_by_markup_or_ancestors(self):
        root = Path(__file__).resolve().parents[1]
        fixture = root / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        parsed = TopicsParser()
        parsed.feed(fixture.read_text(encoding="utf-8"))
        parsed.close()

        self.assertEqual(parsed.heading_suppression, [("poczatek", False), ("tematy", False)])
