# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Preserve original bytes for a listing whose physical lines use only CR."""

from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from clean_line_numbers import process_file


class CleanLineNumbersCrOnlyTests(unittest.TestCase):
    def test_write_preserves_cr_blank_row_and_utf8_marker(self):
        original = "\ufeff1  alfa\r2  beta\r3\r4  delta\r5  echo\r".encode("utf-8")
        expected = "\ufeffalfa\rbeta\r\rdelta\recho\r".encode("utf-8")
        with TemporaryDirectory() as work:
            listing = Path(work) / "legacy-test.txt"
            listing.write_bytes(original)
            backup = listing.with_name(listing.name + ".bak")

            self.assertTrue(process_file(listing, dry_run=True)[0])
            self.assertFalse(backup.exists())
            self.assertEqual(listing.read_bytes(), original)
            success, message = process_file(listing, dry_run=False)
            self.assertTrue(success, message)
            self.assertEqual(listing.read_bytes(), expected)
            self.assertEqual(backup.read_bytes(), original)
