# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026
"""A failed reopen for backup leaves the numbered text untouched."""

import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from clean_line_numbers import process_file


class BackupSourceOpenErrorTests(unittest.TestCase):
    def test_failed_binary_reopen_does_not_create_backup_or_staging_file(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            path = root / "example.txt"
            original = b"1    a\n2    b\n3    c\n4    d\n5    e\n"
            path.write_bytes(original)
            real_open = Path.open

            def open_fixture(candidate, mode="r", *args, **kwargs):
                if candidate == path and mode == "rb":
                    raise OSError("synthetic backup source reopen failure")
                return real_open(candidate, mode, *args, **kwargs)

            with patch.object(Path, "open", open_fixture):
                changed, message = process_file(path, dry_run=False)

            self.assertFalse(changed)
            self.assertIn("Error: synthetic backup source reopen failure", message)
            self.assertEqual(path.read_bytes(), original)
            self.assertEqual(list(root.iterdir()), [path])
