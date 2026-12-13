# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Keep compact Help layouts readable without losing the edge inset."""

import re
import unittest
from pathlib import Path


class NeutralHelpCompactInsetTests(unittest.TestCase):
    def test_very_narrow_viewport_reduces_only_the_side_padding(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        html = fixture.read_text(encoding="utf-8")
        compact = re.search(r"@media\s*\(\s*max-width:\s*360px\s*\)\s*\{\s*body\s*\{([^}]+)\}", html)
        self.assertIsNotNone(compact, "Very narrow layouts need a compact side inset.")
        value = re.search(r"padding-inline:\s*(\d*\.?\d+)rem\s*;", compact.group(1))
        self.assertIsNotNone(value)
        self.assertGreaterEqual(float(value.group(1)), .75, "keep space for the focus outline")
        self.assertLess(float(value.group(1)), 1, "give text more room than the normal page inset")
        self.assertNotRegex(compact.group(1), r"(?:^|;)\s*padding(?:-block)?\s*:")
