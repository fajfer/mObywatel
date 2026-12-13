# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Do not clean NUL-containing input that resembles numbered text."""

import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class CleanupBinaryTextTests(unittest.TestCase):
    def test_nul_containing_listing_is_unchanged_in_preview_and_write(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            path = root / "example.txt"
            # Keep the NUL past the initial UTF-8 sample used during a directory scan.
            original = b"1  " + b"a" * 1100 + b"\x00\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            path.write_bytes(original)
            for dry_run in (True, False):
                with self.subTest(dry_run=dry_run):
                    changed, message = process_file(path, dry_run=dry_run)
                    self.assertFalse(changed)
                    self.assertIn("NUL byte", message)
                    self.assertEqual(path.read_bytes(), original)
                    self.assertEqual(list(root.iterdir()), [path])
