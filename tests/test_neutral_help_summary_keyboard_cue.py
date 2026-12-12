# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
import re
import unittest


FIXTURE = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"


class NeutralHelpSummaryKeyboardCueTests(unittest.TestCase):
    def test_keyboard_focus_underlines_the_topic_without_replacing_its_outline(self):
        html = FIXTURE.read_text(encoding="utf-8")
        css = re.search(r"<style>(.*?)</style>", html, re.S).group(1)
        rules = [
            declarations
            for selector, declarations in re.findall(r"([^{}]+)\{([^{}]*)\}", css)
            if "summary:focus-visible" in {part.strip() for part in selector.split(",")}
        ]
        self.assertTrue(
            any(re.search(r"text-decoration:\s*underline\s*;", rule) for rule in rules),
            "the focused topic needs a cue independent of hover",
        )
        for rule in rules:
            self.assertNotRegex(rule, r"\boutline(?:-\w+)?\s*:")
