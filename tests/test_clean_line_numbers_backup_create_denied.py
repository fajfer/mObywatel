# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""A denied backup creation must stop cleanup before write staging."""

from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch

from clean_line_numbers import process_file


class BackupCreateDeniedTests(unittest.TestCase):
    def test_denied_backup_destination_leaves_original_and_creates_no_staging(self):
        with TemporaryDirectory() as work:
            root = Path(work)
            path = root / "fixture.txt"
            backup = root / "fixture.txt.bak"
            original = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            path.write_bytes(original)
            real_open = Path.open
            backup_attempts = []

            def open_fixture(candidate, mode="r", *args, **kwargs):
                if candidate == backup and mode == "xb":
                    backup_attempts.append(mode)
                    raise PermissionError("synthetic backup destination refused")
                return real_open(candidate, mode, *args, **kwargs)

            with patch.object(Path, "open", open_fixture), patch(
                "clean_line_numbers.tempfile.mkstemp", side_effect=AssertionError("unexpected staging")
            ) as stage:
                changed, message = process_file(path, dry_run=False)
                stage.assert_not_called()

            self.assertEqual(backup_attempts, ["xb"])
            self.assertFalse(changed)
            self.assertIn("synthetic backup destination refused", message)
            self.assertEqual(path.read_bytes(), original)
            self.assertEqual(list(root.iterdir()), [path])
