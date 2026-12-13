# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Static guard for reflow of fragment headings in the neutral Help demo."""

import re
import unittest
from pathlib import Path


class NeutralHelpHeadingReflowTests(unittest.TestCase):
    def test_fragment_headings_can_wrap_without_losing_scroll_margin(self):
        root = Path(__file__).resolve().parents[1]
        html = (root / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html").read_text(
            encoding="utf-8"
        )
        css = html.partition("<style>")[2].partition("</style>")[0]
        rule = re.search(r"main\s+:is\(h1,\s*h2\)\[id\]\s*\{([^{}]+)\}", css)
        self.assertIsNotNone(rule)
        declarations = rule.group(1)
        self.assertRegex(declarations, r"\boverflow-wrap:\s*anywhere\s*;")
        self.assertRegex(declarations, r"\bscroll-margin-block-start:\s*1rem\s*;")
        self.assertNotRegex(declarations, r"\bwhite-space:\s*nowrap\b")
