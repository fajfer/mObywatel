# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Static coverage for independent fragment and keyboard-focus cues."""

import re
import unittest
from pathlib import Path


class NeutralHelpTargetStylesTests(unittest.TestCase):
    def setUp(self):
        root = Path(__file__).resolve().parents[1]
        fixture = root / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        document = fixture.read_text(encoding="utf-8")
        style = re.search(r"<style>(.*?)</style>", document, re.S)
        self.assertIsNotNone(style)
        self.css = style.group(1)

    def declarations(self, selector):
        rule = re.search(r"(?:^|[{}])\s*" + re.escape(selector) + r"\s*\{([^{}]+)\}", self.css)
        self.assertIsNotNone(rule, f"Missing separate rule for {selector}")
        return rule.group(1)

    def test_fragment_headings_reserve_scalable_space_before_the_target(self):
        headings = self.declarations("main :is(h1, h2)[id]")
        spacing = re.search(
            r"(?:^|;)\s*scroll-margin-block-start:\s*(\d+(?:\.\d+)?)rem\s*;", headings
        )
        self.assertIsNotNone(spacing, "Fragment targets need scalable scroll spacing.")
        self.assertGreater(float(spacing.group(1)), 0)

    def test_fragment_target_and_keyboard_focus_have_distinct_cues(self):
        target = self.declarations("main :is(h1, h2):target")
        focus = self.declarations(":focus-visible")
        self.assertRegex(target, r"\btext-decoration:\s*underline\s*;")
        self.assertNotRegex(target, r"\boutline\s*:")
        self.assertRegex(focus, r"\boutline:\s*3px solid currentColor\s*;")

    def test_fragment_links_keep_room_for_touch_and_wrapped_text(self):
        links = self.declarations("main > a")
        height = re.search(r"\bmin-block-size:\s*(\d+(?:\.\d+)?)rem\s*;", links)
        self.assertIsNotNone(height, "Links need a minimum block size in scalable units")
        self.assertGreaterEqual(float(height.group(1)), 2.75)
        self.assertRegex(links, r"\bmax-inline-size:\s*100%\s*;")
        self.assertNotRegex(links, r"\bwhite-space:\s*nowrap\b")
        self.assertRegex(
            self.declarations("summary, details > p, a"), r"\boverflow-wrap:\s*anywhere\s*;"
        )

    def test_topic_controls_keep_their_minimum_height_without_a_fixed_height(self):
        summary = self.declarations("summary")
        minimum = re.search(r"(?:^|;)\s*min-block-size:\s*(\d+(?:\.\d+)?)rem\s*;", summary)
        self.assertIsNotNone(minimum, "Topic controls should use a scalable minimum height.")
        self.assertGreaterEqual(float(minimum.group(1)), 3)
        self.assertNotRegex(summary, r"(?:^|;)\s*(?:height|block-size|max-height|max-block-size)\s*:")

    def test_links_keep_an_explicit_underline_independent_of_the_palette(self):
        links = self.declarations("a")
        self.assertRegex(links, r"\btext-decoration:\s*underline\s*;")
        self.assertRegex(links, r"\btext-underline-offset:\s*0?\.\d+em\s*;")

    def test_forced_colors_use_system_focus_color(self):
        self.assertRegex(
            self.css,
            r"@media\s*\(forced-colors:\s*active\)\s*\{\s*:focus-visible\s*\{"
            r"\s*outline-color:\s*Highlight\s*;\s*\}\s*\}",
        )
        self.assertNotRegex(self.css, r"\bforced-color-adjust:\s*none\b")
