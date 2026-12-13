# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors

"""A preview must not decide what a later write does to edited text."""

import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class CleanupEditedAfterPreviewTests(unittest.TestCase):
    def test_apply_rechecks_the_current_contents_after_preview(self):
        numbered = b"1  A\n2  B\n3  C\n4  D\n5  E\n"
        plain = b"A note added after preview.\n"
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            protected, candidate = root / "protected.txt", root / "candidate.txt"
            protected.write_bytes(numbered)
            candidate.write_bytes(plain)
            self.assertTrue(process_file(protected)[0])
            self.assertFalse(process_file(candidate)[0])

            protected.write_bytes(numbered + plain)
            candidate.write_bytes(numbered)
            self.assertFalse(process_file(protected, dry_run=False)[0], "edited note must block cleanup")
            self.assertEqual(protected.read_bytes(), numbered + plain)
            self.assertFalse(protected.with_name("protected.txt.bak").exists())

            self.assertTrue(process_file(candidate, dry_run=False)[0])
            self.assertEqual(candidate.read_bytes(), b"A\nB\nC\nD\nE\n")
            self.assertEqual(candidate.with_name("candidate.txt.bak").read_bytes(), numbered)
