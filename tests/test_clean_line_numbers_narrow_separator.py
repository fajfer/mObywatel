# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from clean_line_numbers import process_file


class CleanLineNumbersNarrowSeparatorTests(unittest.TestCase):
    def test_one_space_in_last_row_protects_the_entire_file(self):
        original = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5 ordinary text\n"
        with TemporaryDirectory() as work:
            path = Path(work) / "mixed.txt"
            path.write_bytes(original)

            self.assertFalse(process_file(path, dry_run=True)[0])
            self.assertFalse(process_file(path, dry_run=False)[0])
            self.assertEqual(path.read_bytes(), original)
            self.assertEqual(list(path.parent.iterdir()), [path])

