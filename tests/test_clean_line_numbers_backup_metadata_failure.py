# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
"""Verify that a failure copying backup metadata stops the write early."""

import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from clean_line_numbers import process_file


class BackupMetadataFailureTests(unittest.TestCase):
    def test_backup_metadata_failure_stops_before_creating_staging_file(self):
        original = b"1  alpha\r\n2  beta\r\n3  gamma\r\n4  delta\r\n5  epsilon\r\n"
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            source = root / "fixture.txt"
            backup = root / "fixture.txt.bak"
            source.write_bytes(original)

            def fail_backup_metadata(src, dst, **kwargs):
                self.assertEqual(Path(src), source)
                self.assertEqual(Path(dst), backup)
                self.assertEqual(backup.read_bytes(), original)
                raise OSError("synthetic backup metadata failure")

            with patch("clean_line_numbers.shutil.copystat", side_effect=fail_backup_metadata):
                with patch(
                    "clean_line_numbers.tempfile.mkstemp",
                    side_effect=AssertionError("staging started after backup metadata failed"),
                ) as stage:
                    with patch("clean_line_numbers.os.replace") as replace:
                        changed, message = process_file(source, dry_run=False)
            self.assertFalse(changed)
            self.assertIn("synthetic backup metadata failure", message)
            stage.assert_not_called()
            replace.assert_not_called()
            self.assertEqual(source.read_bytes(), original)
            self.assertEqual(backup.read_bytes(), original)
            self.assertEqual(set(root.iterdir()), {source, backup})


if __name__ == "__main__":
    unittest.main()
