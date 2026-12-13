# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Make expanded topics distinguishable without depending on color alone."""

import re
import unittest
from pathlib import Path


class NeutralHelpExpandedLabelWeightTests(unittest.TestCase):
    def test_font_weight_cue_applies_to_the_open_topic_title(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        html = fixture.read_text(encoding="utf-8")
        declarations = re.findall(r"details\[open\]\s*>\s*summary\s*\{([^}]+)\}", html)
        self.assertTrue(
            any(re.search(r"font-weight:\s*(?:600|700|bold)\s*;", rule) for rule in declarations),
            "An expanded topic needs its own non-color title cue.",
        )
