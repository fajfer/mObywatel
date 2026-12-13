# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""The fragment destinations keep their native headings in the Help outline."""

import unittest
from html.parser import HTMLParser
from pathlib import Path


class TargetHeadingSemantics(HTMLParser):
    def __init__(self):
        super().__init__()
        self.targets = []

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        identifier = values.get("id")
        if identifier in {"poczatek", "tematy"}:
            overrides = sorted(values.keys() & {"role", "aria-level"})
            self.targets.append((identifier, overrides))


class NeutralHelpNativeTargetHeadingsTests(unittest.TestCase):
    def test_in_page_destinations_do_not_override_native_heading_semantics(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        parser = TargetHeadingSemantics()
        parser.feed(fixture.read_text(encoding="utf-8"))
        parser.close()
        self.assertEqual(
            parser.targets, [("poczatek", []), ("tematy", [])],
            "Linked headings must retain their native role and level.",
        )
