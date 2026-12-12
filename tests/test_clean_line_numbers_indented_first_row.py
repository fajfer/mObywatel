# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""The first line can be indented more deeply than the inferred gutter."""

import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class IndentedFirstRowTests(unittest.TestCase):
    def test_write_retains_indentation_when_a_later_row_defines_the_gutter(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "example.txt"
            original = b"1        first\n2      second\n3    third\n4      fourth\n5    fifth\n"
            path.write_bytes(original)

            changed, _ = process_file(path, dry_run=False)

            self.assertTrue(changed)
            self.assertEqual(path.read_bytes(), b"    first\n  second\nthird\n  fourth\nfifth\n")
            self.assertEqual(path.with_name("example.txt.bak").read_bytes(), original)
