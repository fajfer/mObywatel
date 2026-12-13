# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Do not rewrite synthetic numbered data with a zero-based label column."""

from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from clean_line_numbers import process_file


class CleanLineNumbersZeroBasedTests(unittest.TestCase):
    def test_preview_and_write_leave_zero_based_values_unchanged(self):
        for first in ("0", "0000"):
            with self.subTest(first=first), TemporaryDirectory() as work:
                source = Path(work) / "fixture.txt"
                original = (
                    f"{first}  alfa\n1  beta\n2  gamma\n3  delta\n4  echo\n"
                ).encode("utf-8")
                source.write_bytes(original)

                for dry_run in (True, False):
                    changed, message = process_file(source, dry_run=dry_run)
                    self.assertFalse(changed, message)
                    self.assertIn("No strict sequential line numbering", message)
                    self.assertEqual(source.read_bytes(), original)
                    self.assertFalse(source.with_name(source.name + ".bak").exists())
