# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Leave scrolling and zoom gestures to the browser in the standalone demo."""

import re
import unittest
from pathlib import Path


class NeutralHelpNativeTouchGesturesTests(unittest.TestCase):
    def test_author_styles_do_not_override_native_touch_gestures(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        html = fixture.read_text(encoding="utf-8")
        styles = re.findall(r"<style\b[^>]*>(.*?)</style>", html, re.I | re.S)
        styles += [value for _, value in re.findall(r"""\sstyle\s*=\s*(["'])(.*?)\1""", html, re.I | re.S)]
        css = re.sub(r"/\*.*?\*/", "", ";\n".join(styles), flags=re.S)
        self.assertNotRegex(
            css.lower(),
            r"(?:^|[;{\s])(?:-ms-)?touch-action\s*:",
            "Leave touch scrolling and zooming to the browser.",
        )
