# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 bartoszruta26-droid

"""Preserve indentation when the numbered gutter also uses tabs."""

import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class CleanupTabIndentationTests(unittest.TestCase):
    def test_tab_gutter_is_removed_without_removing_indentation(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            fixture = root / "example.txt"
            original = b"1\t\topen\r\n2\t\t\tinside\r\n3\t\t\t\tdeeper\r\n4\t\tclose\r\n5\t\ttail"
            cleaned = b"open\r\n\tinside\r\n\t\tdeeper\r\nclose\r\ntail"
            fixture.write_bytes(original)

            self.assertTrue(process_file(fixture, dry_run=True)[0])
            self.assertEqual(fixture.read_bytes(), original)
            self.assertFalse((root / "example.txt.bak").exists())
            self.assertTrue(process_file(fixture, dry_run=False)[0])
            self.assertEqual(fixture.read_bytes(), cleaned)
            self.assertEqual((root / "example.txt.bak").read_bytes(), original)
