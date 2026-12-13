# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Keep text ink visible in the small standalone Help fixture."""

import re
import unittest
from pathlib import Path


class NeutralHelpVisibleInkTests(unittest.TestCase):
    def test_styles_do_not_make_labels_transparent(self):
        fixture = (
            Path(__file__).resolve().parents[1]
            / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        )
        html = fixture.read_text(encoding="utf-8")
        styles = re.findall(r"<style\b[^>]*>(.*?)</style>", html, re.I | re.S)
        self.assertTrue(styles, "read the demo's actual stylesheet")
        styles.extend(
            match[1] for match in re.findall(r"""\sstyle\s*=\s*(["'])(.*?)\1""", html, re.I | re.S)
        )
        css = re.sub(r"/\*.*?\*/", "", ";\n".join(styles) + ";", flags=re.S).lower()
        self.assertNotRegex(
            css,
            r"(?:^|[;{])\s*(?:color|-webkit-text-fill-color)\s*:\s*transparent\s*"
            r"(?:!\s*important\s*)?(?=[;}])",
            "keep the text of links and topics visible in every state",
        )
        self.assertNotRegex(
            css,
            r"(?:^|[;{])\s*opacity\s*:\s*[+-]?(?:0+(?:\.0*)?|\.0+)%?\s*"
            r"(?:!\s*important\s*)?(?=[;}])",
            "keep links and topic labels visible, including in inline styles",
        )
