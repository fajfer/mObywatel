# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Keep the standalone Help sample identifiable in the page and tab."""

import re
import unittest
from pathlib import Path


class NeutralHelpDemoLabelTests(unittest.TestCase):
    def test_tab_title_and_visible_heading_identify_the_demo(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        html = fixture.read_text(encoding="utf-8")
        for element in ("title", "h1"):
            with self.subTest(element=element):
                labels = re.findall(rf"<{element}\b[^>]*>\s*([^<>]+)</{element}>", html)
                self.assertEqual(len(labels), 1)
                self.assertRegex(labels[0].strip(), r"^DEMO\b")
