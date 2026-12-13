# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class BlankNumberedRowTest(unittest.TestCase):
    def test_repeated_bare_number_blocks_write_to_otherwise_numbered_text(self):
        good = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n6\n7  eta\n"
        duplicate = good.replace(b"\n6\n", b"\n5\n")
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            bad_path = root / "duplicate.txt"
            good_path = root / "sequential.txt"
            bad_path.write_bytes(duplicate)
            good_path.write_bytes(good)

            self.assertFalse(process_file(bad_path)[0])
            self.assertFalse(process_file(bad_path, dry_run=False)[0])
            self.assertEqual(bad_path.read_bytes(), duplicate)
            self.assertFalse(bad_path.with_suffix(".txt.bak").exists())

            changed, message = process_file(good_path, dry_run=False)
            self.assertTrue(changed, message)
            self.assertEqual(good_path.read_bytes(), b"alpha\nbeta\ngamma\ndelta\nepsilon\n\neta\n")
            self.assertEqual(good_path.with_suffix(".txt.bak").read_bytes(), good)
