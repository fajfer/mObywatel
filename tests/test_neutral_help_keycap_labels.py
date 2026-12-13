# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
import re
import unittest


FIXTURE = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"


class NeutralHelpKeycapTests(unittest.TestCase):
    def test_instruction_keys_have_passive_semantics_and_a_visible_border(self):
        html = FIXTURE.read_text(encoding="utf-8")
        keys = re.findall(r"<kbd([^>]*)>([^<]+)</kbd>", html)
        self.assertEqual({name for _, name in keys}, {"Tab", "Shift+Tab", "Spacja", "Enter"})
        for attrs, name in keys:
            with self.subTest(key=name):
                self.assertNotRegex(attrs, r"\b(?:tabindex|role|aria-hidden)\s*=")
        css = re.search(r"<style>(.*?)</style>", html, re.S).group(1)
        rule = re.search(r"(?:^|[;}])\s*kbd\s*\{([^}]+)\}", css)
        self.assertIsNotNone(rule, "key labels need a shape cue, not just color")
        self.assertRegex(rule.group(1), r"\bborder:\s*[1-9]\d*px\s+solid\s+currentColor\s*;")
