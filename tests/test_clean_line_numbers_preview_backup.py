# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: EUPL-1.2

"""A readable candidate can still be blocked from writing by a backup."""

import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class CleanLineNumbersPreviewBackupTests(unittest.TestCase):
    def test_existing_backup_blocks_write_but_not_read_only_preview(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            sample = root / "sample.txt"
            backup = root / "sample.txt.bak"
            original = b"1    a\n2    b\n3    c\n4    d\n5    e\n"
            preserved = b"earlier backup\n"
            sample.write_bytes(original)
            backup.write_bytes(preserved)

            self.assertEqual(process_file(sample), (True, "Would clean (preview only)"))
            changed, message = process_file(sample, dry_run=False)
            self.assertFalse(changed)
            self.assertIn("Backup already exists", message)
            self.assertEqual(sample.read_bytes(), original)
            self.assertEqual(backup.read_bytes(), preserved)
            self.assertEqual(set(root.iterdir()), {sample, backup})
