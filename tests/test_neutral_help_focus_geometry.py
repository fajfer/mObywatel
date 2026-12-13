# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
import re
import unittest


FIXTURE = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
BOX_PROPERTY = re.compile(r"^(?:border|margin|padding)(?:-|$)|^(?:min-|max-)?(?:width|height|inline-size|block-size)$")


class NeutralHelpFocusGeometryTests(unittest.TestCase):
    def test_focus_cues_leave_the_size_of_the_control_unchanged(self):
        html = FIXTURE.read_text(encoding="utf-8")
        styles = re.search(r"<style>(.*?)</style>", html, re.S).group(1)
        focus_rules = [
            (selector, declarations)
            for selector, declarations in re.findall(r"([^{}]+)\{([^{}]*)\}", styles)
            if ":focus-visible" in selector
        ]
        self.assertTrue(focus_rules, "the demo needs a visible focus rule")
        for selector, declarations in focus_rules:
            for property_name in re.findall(r"(?:^|;)\s*([a-z-]+)\s*:", declarations):
                with self.subTest(selector=selector.strip(), property_name=property_name):
                    self.assertIsNone(BOX_PROPERTY.search(property_name), "focus cues must not change box size")
