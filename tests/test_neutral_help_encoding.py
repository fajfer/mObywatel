# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Preserve Polish navigation labels when the demo is opened as a local file."""

import re
import unittest
from pathlib import Path


class NeutralHelpEncodingTests(unittest.TestCase):
    def test_fixture_declares_utf8_before_polish_navigation_labels(self):
        root = Path(__file__).resolve().parents[1]
        fixture = root / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        source = fixture.read_bytes()
        declaration = re.search(br"<meta\s+charset\s*=\s*(?:utf-8|\"utf-8\"|'utf-8')\s*/?>", source[:1024], re.I)
        self.assertIsNotNone(declaration, "Offline navigation needs an early UTF-8 declaration.")
        decoded = source[declaration.end():].decode("utf-8")
        self.assertIn("Przejdź do tematów", decoded)
        self.assertIn("Wróć na początek strony", decoded)
