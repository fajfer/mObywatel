# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""An unnumbered blank row is not a numbered listing row."""

import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class UnnumberedBlankRowTests(unittest.TestCase):
    def test_internal_blank_row_without_its_number_prevents_cleanup(self):
        numbered = b"1  alpha\n2  beta\n3  gamma\n4\n5  delta\n6  epsilon\n"
        unnumbered = numbered.replace(b"\n4\n", b"\n\n")
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            good = root / "numbered.txt"
            bad = root / "unnumbered.txt"
            good.write_bytes(numbered)
            bad.write_bytes(unnumbered)

            for dry_run in (True, False):
                self.assertFalse(process_file(bad, dry_run=dry_run)[0])
                self.assertEqual(bad.read_bytes(), unnumbered)
                self.assertFalse(bad.with_suffix(".txt.bak").exists())

            changed, message = process_file(good, dry_run=False)
            self.assertTrue(changed, message)
            self.assertEqual(good.read_bytes(), b"alpha\nbeta\ngamma\n\ndelta\nepsilon\n")
            self.assertEqual(good.with_suffix(".txt.bak").read_bytes(), numbered)
