# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Do not remove interior text marks while preserving the leading UTF-8 signature."""

from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from clean_line_numbers import process_file


class CleanupEmbeddedUtf8MarkTests(unittest.TestCase):
    def test_write_keeps_a_utf8_mark_inside_the_payload(self):
        with TemporaryDirectory() as work:
            path = Path(work) / "fixture.txt"
            original = "\ufeff1  alpha\n2  beta\ufeffgamma\n3  delta\n4  epsilon\n5  zeta\n".encode("utf-8")
            expected = "\ufeffalpha\nbeta\ufeffgamma\ndelta\nepsilon\nzeta\n".encode("utf-8")
            path.write_bytes(original)

            changed, message = process_file(path, dry_run=False)

            self.assertTrue(changed, message)
            self.assertEqual(path.read_bytes(), expected)
            self.assertEqual(path.with_suffix(".txt.bak").read_bytes(), original)
