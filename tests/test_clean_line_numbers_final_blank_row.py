# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Keep the original ending of a blank numbered row at end of file."""

from pathlib import Path
import tempfile
import unittest

from clean_line_numbers import process_file


class CleanFinalBlankRowTests(unittest.TestCase):
    def test_last_bare_number_counts_as_a_row_and_keeps_its_ending(self):
        source_prefix = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5"
        cleaned_prefix = b"alpha\nbeta\ngamma\ndelta\n"
        for ending in (b"", b"\n", b"\r\n"):
            with self.subTest(ending=ending), tempfile.TemporaryDirectory() as directory:
                path = Path(directory) / "fixture.txt"
                backup = path.with_suffix(".txt.bak")
                original = source_prefix + ending
                path.write_bytes(original)

                preview_ok, preview_msg = process_file(path)
                self.assertTrue(preview_ok, preview_msg)
                self.assertEqual(path.read_bytes(), original)
                self.assertFalse(backup.exists())

                write_ok, write_msg = process_file(path, dry_run=False)
                self.assertTrue(write_ok, write_msg)
                self.assertEqual(path.read_bytes(), cleaned_prefix + ending)
                self.assertEqual(backup.read_bytes(), original)
