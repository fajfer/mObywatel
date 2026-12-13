# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""The standalone Help demo leaves its native controls clickable."""

import re
import unittest
from html.parser import HTMLParser
from pathlib import Path


class AuthorStyles(HTMLParser):
    def __init__(self):
        super().__init__()
        self.in_stylesheet = False
        self.rules = []

    def handle_starttag(self, tag, attrs):
        if tag == "style":
            self.in_stylesheet = True
        self.rules.extend(value for name, value in attrs if name == "style" and value)

    def handle_endtag(self, tag):
        if tag == "style":
            self.in_stylesheet = False

    def handle_data(self, data):
        if self.in_stylesheet:
            self.rules.append(data)


class NeutralHelpPointerActivationTests(unittest.TestCase):
    def test_author_styles_do_not_turn_off_native_pointer_activation(self):
        fixture = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
        parser = AuthorStyles()
        parser.feed(fixture.read_text(encoding="utf-8"))
        parser.close()
        css = re.sub(r"/\*.*?\*/", "", "\n;\n".join(parser.rules), flags=re.S)
        self.assertNotRegex(
            css.lower(),
            r"(?:^|[;{\s])pointer-events\s*:\s*none\s*(?:!important\s*)?(?=[;}]|$)",
            "Keep the demo's links and topic summaries usable by mouse and touch.",
        )
