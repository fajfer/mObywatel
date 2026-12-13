# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Protect mixed line endings when writing cleaned synthetic text."""

import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class CleanLineNumbersMixedEndingsTests(unittest.TestCase):
    def test_write_keeps_each_line_ending_and_does_not_add_a_final_newline(self):
        with tempfile.TemporaryDirectory() as directory:
            original = b"1  alpha\r\n2  beta\n3\r4  delta\r\n5  epsilon"
            expected = b"alpha\r\nbeta\n\rdelta\r\nepsilon"
            path = Path(directory) / "mixed.txt"
            backup = path.with_name(path.name + ".bak")
            path.write_bytes(original)

            preview_ok, preview_message = process_file(path)
            self.assertTrue(preview_ok, preview_message)
            self.assertEqual(path.read_bytes(), original)
            self.assertFalse(backup.exists())

            write_ok, write_message = process_file(path, dry_run=False)
            self.assertTrue(write_ok, write_message)
            self.assertEqual(path.read_bytes(), expected)
            self.assertEqual(backup.read_bytes(), original)
