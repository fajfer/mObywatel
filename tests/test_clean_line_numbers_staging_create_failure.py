# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Exercise failure to allocate a staging file after a complete backup."""

import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from clean_line_numbers import process_file


class CleanupStagingCreateFailureTests(unittest.TestCase):
    def test_staging_failure_preserves_complete_backup_and_original(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source = root / "fixture.txt"
            backup = root / "fixture.txt.bak"
            original = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            source.write_bytes(original)

            def fail_stage(*, prefix, dir):
                self.assertEqual(dir, root)
                self.assertEqual(prefix, ".fixture.txt.")
                self.assertEqual(backup.read_bytes(), original)
                raise OSError("synthetic staging allocation failure")

            with patch("clean_line_numbers.tempfile.mkstemp", side_effect=fail_stage) as stage:
                ok, message = process_file(source, dry_run=False)
            stage.assert_called_once()
            self.assertFalse(ok)
            self.assertIn("synthetic staging allocation failure", message)
            self.assertEqual(source.read_bytes(), original)
            self.assertEqual(backup.read_bytes(), original)
            self.assertEqual(sorted(item.name for item in root.iterdir()), ["fixture.txt", "fixture.txt.bak"])

            with patch("clean_line_numbers.tempfile.mkstemp") as next_stage:
                retry_ok, retry_message = process_file(source, dry_run=False)
            next_stage.assert_not_called()
            self.assertFalse(retry_ok)
            self.assertIn("Backup already exists", retry_message)
            self.assertEqual(source.read_bytes(), original)
            self.assertEqual(backup.read_bytes(), original)
