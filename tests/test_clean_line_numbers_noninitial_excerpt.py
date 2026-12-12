# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 bartoszruta26-droid

"""Do not rewrite a consecutive excerpt that doesn't start at line one."""

import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class CleanupNoninitialExcerptTests(unittest.TestCase):
    def test_excerpt_starting_at_twenty_one_keeps_source_and_needs_no_backup(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            excerpt = root / "excerpt.txt"
            original = "".join(f"{line}  próbka {line}\r\n" for line in range(21, 27)).encode()
            excerpt.write_bytes(original)

            for dry_run in (True, False):
                with self.subTest(dry_run=dry_run):
                    changed, reason = process_file(excerpt, dry_run=dry_run)
                    self.assertFalse(changed, "An excerpt is not a full numbered listing")
                    self.assertIn("No strict sequential line numbering", reason)
                    self.assertEqual(excerpt.read_bytes(), original)
                    self.assertEqual(list(root.iterdir()), [excerpt])
