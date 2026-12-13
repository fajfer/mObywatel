# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Static checks for the open-topic boundary in the neutral Help demo."""

import re
import unittest
from pathlib import Path


class NeutralHelpOpenTopicTests(unittest.TestCase):
    def test_only_open_topic_has_a_heading_boundary(self):
        fixture = (
            Path(__file__).resolve().parents[1]
            / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        )
        html = fixture.read_text(encoding="utf-8")
        css = html.partition("<style>")[2].partition("</style>")[0]
        boundary = re.search(
            r"details\[open\]\s*>\s*summary\s*\{([^{}]*)\}", css
        )
        self.assertIsNotNone(boundary)
        self.assertRegex(boundary.group(1), r"\bborder-block-end:\s*1px\s+solid\s+currentColor")
        self.assertNotRegex(boundary.group(1), r"\b(?:display|list-style(?:-type)?)\s*:")
        self.assertNotRegex(css, r"summary\s*::(?:-webkit-details-marker|marker)\s*\{[^{}]*display:\s*none\b")
