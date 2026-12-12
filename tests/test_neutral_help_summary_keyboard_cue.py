# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
import re
import unittest


FIXTURE = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"


class NeutralHelpSummaryKeyboardCueTests(unittest.TestCase):
    def test_keyboard_focus_underlines_the_topic_without_replacing_its_outline(self):
        html = FIXTURE.read_text(encoding="utf-8")
        cue = re.search(r"summary:focus-visible\s*\{([^{}]+)\}", html)
        self.assertIsNotNone(cue, "the focused topic needs a cue independent of hover")
        self.assertRegex(cue[1], r"text-decoration:\s*underline\s*;")
        self.assertNotRegex(cue[1], r"\boutline(?:-\w+)?\s*:")
