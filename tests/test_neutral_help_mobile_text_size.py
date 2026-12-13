# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Keep mobile text sizing under browser control in the Help fixture."""

import re
import unittest
from pathlib import Path


class NeutralHelpMobileTextSizeTests(unittest.TestCase):
    def test_styles_do_not_turn_off_automatic_text_size_adjustment(self):
        fixture = (
            Path(__file__).resolve().parents[1]
            / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        )
        html = fixture.read_text(encoding="utf-8")
        styles = re.findall(r"<style\b[^>]*>(.*?)</style>", html, re.I | re.S)
        self.assertTrue(styles, "read the demo's actual stylesheet")
        css = re.sub(r"/\*.*?\*/", "", "\n".join(styles), flags=re.S).lower()
        self.assertNotRegex(
            css,
            r"(?:^|[;{])\s*(?:-webkit-|-moz-|-ms-)?text-size-adjust\s*:\s*none\s*"
            r"(?:!\s*important\s*)?(?=[;}])",
            "keep automatic mobile text size adjustment available",
        )
