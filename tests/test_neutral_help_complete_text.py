# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Guard against intentional truncation of text in the standalone Help demo."""

import re
import unittest
from html.parser import HTMLParser
from pathlib import Path


class StyleSources(HTMLParser):
    def __init__(self):
        super().__init__()
        self.in_style = False
        self.rules = []

    def handle_starttag(self, tag, attrs):
        if tag == "style":
            self.in_style = True
        self.rules.extend(value for key, value in attrs if key == "style" and value)

    def handle_data(self, data):
        if self.in_style:
            self.rules.append(data)

    def handle_endtag(self, tag):
        if tag == "style":
            self.in_style = False


class NeutralHelpCompleteTextTests(unittest.TestCase):
    def test_help_labels_and_body_text_are_not_deliberately_truncated(self):
        fixture = (
            Path(__file__).resolve().parents[1]
            / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        )
        styles = StyleSources()
        styles.feed(fixture.read_text(encoding="utf-8"))
        styles.close()
        self.assertTrue(styles.rules, "read the demo's actual styles")

        for source in styles.rules:
            css = re.sub(r"/\*.*?\*/", "", source, flags=re.S)
            for match in re.finditer(
                r"(?:^|[;{])\s*((?:-webkit-)?line-clamp|text-overflow)\s*:\s*([^;}]+)",
                css,
                flags=re.I,
            ):
                name, value = (part.strip().lower() for part in match.groups())
                value = re.sub(r"\s*!\s*important\s*$", "", value)
                with self.subTest(property=name, value=value):
                    if name == "text-overflow":
                        self.assertNotRegex(value, r"\bellipsis\b")
                    else:
                        self.assertEqual(value, "none", "do not clamp Help text to a fixed number of lines")
