# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Keep the browser's normal open/closed triangle when styling Help."""

import re
import unittest
from pathlib import Path


class NeutralHelpNativeMarkerTests(unittest.TestCase):
    def test_summary_styles_do_not_remove_the_native_disclosure_marker(self):
        fixture = (
            Path(__file__).resolve().parents[1]
            / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        )
        html = fixture.read_text(encoding="utf-8")
        css = re.search(r"<style>(.*?)</style>", html, re.S).group(1)
        for selector, declarations in re.findall(r"([^{}]+)\{([^{}]*)\}", css):
            if not re.search(r"\bsummary\b", selector):
                continue
            with self.subTest(selector=selector.strip()):
                self.assertNotRegex(selector, r"::(?:-webkit-details-marker|marker)\b")
                self.assertNotRegex(declarations, r"(?:^|;)\s*list-style(?:-type)?\s*:\s*none\b")
                for display in re.findall(r"(?:^|;)\s*display\s*:\s*([^;]+)", declarations):
                    self.assertIn("list-item", display.split(), "Summary must keep its native marker")
