# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Allow the standalone Help instructions to wrap inside a narrow viewport."""

import re
import unittest
from pathlib import Path


class NeutralHelpInstructionsReflowTests(unittest.TestCase):
    def test_intro_and_keyboard_instructions_allow_long_words_to_wrap(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        html = fixture.read_text(encoding="utf-8")
        selector = r"(?:^|[{}])\s*main\s*>\s*p\s*,\s*main\s*>\s*section\s*>\s*p\s*"
        rule = re.search(selector + r"\{([^}]+)\}", html)
        self.assertIsNotNone(rule, "Both introductory paragraphs need a wrapping rule.")
        self.assertRegex(rule.group(1), r"\boverflow-wrap\s*:\s*anywhere\s*;")
