# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
import re
import unittest


FIXTURE = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
HIDDEN_OUTLINE = re.compile(
    r"(?:^|;)\s*(?:outline|outline-style|outline-color|outline-width)\s*:"
    r"\s*(?:none|transparent|0(?:px|rem|em)?)(?=\s|;|!|$)",
    re.I,
)


class NeutralHelpOutlineOverridesTests(unittest.TestCase):
    def test_specialized_focus_rules_do_not_hide_the_outline(self):
        html = FIXTURE.read_text(encoding="utf-8")
        styles = re.search(r"<style>(.*?)</style>", html, re.S).group(1)
        for selector, declarations in re.findall(r"([^{}]+)\{([^{}]*)\}", styles):
            if re.search(r":focus(?:-visible|-within)?\b", selector):
                with self.subTest(selector=selector.strip()):
                    self.assertNotRegex(
                        declarations, HIDDEN_OUTLINE,
                        "a focus rule must not hide the visible outline",
                    )

