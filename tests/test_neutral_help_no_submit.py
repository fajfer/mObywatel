# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from html.parser import HTMLParser
from pathlib import Path
import unittest


FIXTURE = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"


class SubmissionControls(HTMLParser):
    def __init__(self):
        super().__init__()
        self.matches = []

    def handle_starttag(self, tag, attrs):
        values = {key: (value or "").strip().lower() for key, value in attrs}
        if (
            tag == "form"
            or (tag == "button" and values.get("type", "submit") == "submit")
            or (tag == "input" and values.get("type") in {"submit", "image"})
        ):
            self.matches.append(tag)


class NeutralHelpNoSubmitTests(unittest.TestCase):
    def test_help_navigation_does_not_submit_or_reload_a_page(self):
        parser = SubmissionControls()
        parser.feed(FIXTURE.read_text(encoding="utf-8"))
        parser.close()
        self.assertEqual(parser.matches, [], "the help demo must not submit a form")
