# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Respect a higher-contrast preference without replacing the native controls."""

import re
import unittest
from pathlib import Path


class NeutralHelpPreferredContrastTests(unittest.TestCase):
    def test_stronger_control_boundaries_are_opt_in(self):
        fixture = (
            Path(__file__).resolve().parents[1]
            / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        )
        html = fixture.read_text(encoding="utf-8")
        css = re.search(r"<style>(.*?)</style>", html, re.S).group(1)
        self.assertRegex(
            css,
            r"@media\s*\(prefers-contrast:\s*more\)\s*\{\s*"
            r"main details\s*\{\s*border-width:\s*2px;\s*\}\s*"
            r"main :focus-visible\s*\{\s*outline-width:\s*4px;\s*\}",
        )
