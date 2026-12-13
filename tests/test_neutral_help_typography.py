# SPDX-License-Identifier: CC0-1.0
# SPDX-FileCopyrightText: 2026 bartoszruta26-droid

"""Keep the neutral demo's body text proportional to user font settings."""

import re
import unittest
from pathlib import Path


class NeutralHelpTypographyTests(unittest.TestCase):
    def test_body_size_is_relative_and_line_height_is_unitless(self):
        root = Path(__file__).resolve().parents[1]
        fixture = root / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        html = fixture.read_text(encoding="utf-8")
        css = html.partition("<style>")[2].partition("</style>")[0]
        body = re.search(r"(?:^|[{}])\s*body\s*\{([^{}]+)\}", css)
        self.assertIsNotNone(body, "the neutral demo needs a body typography rule")
        declarations = dict(
            (key.strip(), value.strip())
            for declaration in body[1].split(";")
            for key, colon, value in [declaration.partition(":")]
            if colon
        )
        shorthand = re.search(r"(?:^|\s)([\d.]+[a-z%]+)\s*/\s*([\d.]+[a-z%]*)\s", declarations.get("font", ""))
        size = declarations.get("font-size") or (shorthand[1] if shorthand else "")
        spacing = declarations.get("line-height") or (shorthand[2] if shorthand else "")
        self.assertRegex(size, r"^(?:\d+(?:\.\d+)?|\.\d+)(?:rem|em)$")
        self.assertRegex(spacing, r"^(?:\d+(?:\.\d+)?|\.\d+)$")
        self.assertGreater(float(spacing), 1)
