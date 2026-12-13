# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
import re
import unittest


FIXTURE = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"


class NeutralHelpFocusScrollMarginTests(unittest.TestCase):
    def test_links_and_topic_controls_have_scroll_room_for_the_focus_outline(self):
        html = FIXTURE.read_text(encoding="utf-8")
        rule = re.search(
            r"main\s*>\s*a:focus-visible\s*,\s*summary:focus-visible\s*\{([^{}]+)\}",
            html,
        )
        self.assertIsNotNone(rule, "navigation focus needs a separate scroll margin")
        self.assertRegex(rule[1], r"scroll-margin-block:\s*\.5rem\s*;")
