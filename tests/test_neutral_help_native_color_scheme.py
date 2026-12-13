# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0
"""Keep the neutral Help fixture compatible with native light and dark UI."""

import re
import unittest
from pathlib import Path


class NeutralHelpNativeColorSchemeTests(unittest.TestCase):
    def test_native_ui_can_follow_either_system_color_scheme(self):
        root = Path(__file__).resolve().parents[1]
        fixture = root / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        html = fixture.read_text(encoding="utf-8")
        styles = re.findall(r"<style\b[^>]*>(.*?)</style>", html, re.S | re.I)
        css = re.sub(r"/\*.*?\*/", "", "\n".join(styles), flags=re.S)
        root_rules = re.findall(r"(?:^|[{}])\s*:root\s*\{([^{}]*)\}", css, re.I)
        self.assertTrue(root_rules, "Missing page-wide color scheme rule")
        schemes = re.findall(r"(?:^|;)\s*color-scheme\s*:\s*([^;}]+)", root_rules[0], re.I)
        self.assertEqual(len(schemes), 1, "Use one page-wide color scheme declaration")
        self.assertCountEqual(schemes[0].lower().split(), ["light", "dark"])
        for override in root_rules[1:]:
            self.assertNotRegex(override.lower(), r"(?:^|;)\s*color-scheme\s*:")
