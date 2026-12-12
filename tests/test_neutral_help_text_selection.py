# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Keep Help text selectable without overriding the browser default."""

import re
import unittest
from pathlib import Path


class NeutralHelpTextSelectionTests(unittest.TestCase):
    def test_css_does_not_disable_selection_on_the_standalone_page(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        html = fixture.read_text(encoding="utf-8")
        styles = re.findall(r"<style\b[^>]*>(.*?)</style>", html, re.I | re.S)
        styles += [match[1] for match in re.findall(r"""\sstyle\s*=\s*(["'])(.*?)\1""", html, re.I | re.S)]
        css = re.sub(r"/\*.*?\*/", "", "\n".join(styles), flags=re.S).lower()
        self.assertTrue(styles, "the demo should have its standalone styles")
        self.assertNotRegex(css, r"(?:^|[;{\s])(?:-webkit-|-moz-|-ms-)?user-select\s*:\s*none\b")
