# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0
"""Keep navigation in the standalone neutral Help fixture free of authored motion."""

import re
import unittest
from pathlib import Path


class NeutralHelpMotionTests(unittest.TestCase):
    def test_styles_do_not_force_animated_navigation(self):
        root = Path(__file__).resolve().parents[1]
        fixture = root / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        html = fixture.read_text(encoding="utf-8")
        styles = re.findall(r"<style\b[^>]*>(.*?)</style>", html, re.S | re.I)
        styles += re.findall(r"\sstyle\s*=\s*['\"]([^'\"]*)['\"]", html, re.I)
        css = re.sub(r"/\*.*?\*/", "", "\n".join(styles), flags=re.S).lower()
        self.assertNotRegex(css, r"\bscroll-behavior\s*:\s*smooth\b")
        self.assertNotRegex(css, r"@(?:-webkit-)?keyframes\b")
        self.assertNotRegex(
            css,
            r"(?:^|[;{])\s*(?:-webkit-)?(?:animation|transition)(?:-[a-z-]+)?\s*:",
            "This static fixture should not introduce authored motion between views.",
        )
