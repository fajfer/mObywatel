# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""The numbered gutter can contain zero padding without changing payload digits."""

import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class ZeroPaddedLineNumberTests(unittest.TestCase):
    def test_write_strips_only_the_zero_padded_prefix(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "example.txt"
            original = b"0001    005 items\n0002    b\n0003    c\n0004    d\n0005    e\n"
            path.write_bytes(original)

            changed, _ = process_file(path, dry_run=False)

            self.assertTrue(changed)
            self.assertEqual(path.read_bytes(), b"005 items\nb\nc\nd\ne\n")
            self.assertEqual(path.with_name("example.txt.bak").read_bytes(), original)
