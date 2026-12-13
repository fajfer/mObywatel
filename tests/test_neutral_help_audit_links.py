# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""Check repository-local links in the standalone Help acceptance notes."""

from pathlib import Path
import re
import unittest
from urllib.parse import unquote, urlsplit


class NeutralHelpAuditLinksTests(unittest.TestCase):
    def test_relative_inline_links_in_help_notes_point_to_files(self):
        audit = Path(__file__).resolve().parents[1] / "docs" / "audits"
        notes = sorted(audit.glob("neutral-help-*.md"))
        self.assertTrue(notes, "find the Help acceptance notes")
        count = 0

        for note in notes:
            text = note.read_text(encoding="utf-8")
            for destination in re.findall(r"\[[^\]\n]+\]\(([^()\s]+)\)", text):
                target = urlsplit(destination)
                if target.scheme or target.netloc or not target.path or target.path.startswith("/"):
                    continue
                count += 1
                with self.subTest(note=note.name, link=destination):
                    self.assertTrue(
                        (note.parent / unquote(target.path)).is_file(),
                        f"missing repository-local link target: {destination}",
                    )

        self.assertGreater(count, 0, "the check must cover at least one real link")
