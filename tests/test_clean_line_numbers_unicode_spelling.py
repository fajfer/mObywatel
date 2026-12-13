# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors

"""Removing the numeric gutter must not normalize the remaining text."""

import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class CleanupUnicodeSpellingTests(unittest.TestCase):
    def test_write_preserves_composed_and_decomposed_text_byte_for_byte(self):
        lines = ("Cafe\u0301", "Caf\u00e9", "synthetic A", "synthetic B", "synthetic C")
        original = "".join(f"{line_number}  {line}\n" for line_number, line in enumerate(lines, 1))
        expected = "".join(f"{line}\n" for line in lines)
        with tempfile.TemporaryDirectory() as directory:
            fixture = Path(directory) / "fixture.txt"
            fixture.write_bytes(original.encode("utf-8"))

            success, message = process_file(fixture, dry_run=False)

            self.assertTrue(success, message)
            self.assertEqual(fixture.read_bytes(), expected.encode("utf-8"))
            self.assertEqual(fixture.with_name("fixture.txt.bak").read_bytes(), original.encode("utf-8"))
