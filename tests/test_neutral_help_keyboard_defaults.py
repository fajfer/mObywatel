# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from html.parser import HTMLParser
from pathlib import Path
import unittest


FIXTURE = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"


class NativeKeyboardDefaults(HTMLParser):
    def __init__(self):
        super().__init__()
        self.overrides = []

    def handle_starttag(self, tag, attrs):
        for name, _ in attrs:
            if name in {"autofocus", "accesskey"}:
                self.overrides.append((tag, name))


class NeutralHelpKeyboardDefaultsTests(unittest.TestCase):
    def test_page_does_not_move_initial_focus_or_claim_browser_shortcuts(self):
        parser = NativeKeyboardDefaults()
        parser.feed(FIXTURE.read_text(encoding="utf-8"))
        parser.close()
        self.assertEqual(parser.overrides, [], "keep native focus and keyboard shortcuts")
