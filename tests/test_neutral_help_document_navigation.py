# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Leave document-reading navigation to native browser semantics."""

from html.parser import HTMLParser
from pathlib import Path
import unittest


class RoleTokens(HTMLParser):
    def __init__(self):
        super().__init__()
        self.application_roles = []

    def handle_starttag(self, tag, attrs):
        for name, value in attrs:
            if name == "role" and "application" in (value or "").split():
                self.application_roles.append(tag)


class NeutralHelpDocumentNavigationTests(unittest.TestCase):
    def test_help_does_not_request_application_mode(self):
        fixture = (
            Path(__file__).resolve().parents[1]
            / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        )
        parsed = RoleTokens()
        parsed.feed(fixture.read_text(encoding="utf-8"))
        parsed.close()
        self.assertEqual(
            parsed.application_roles, [],
            "the Help fixture is read like a page, not a custom keyboard application",
        )
