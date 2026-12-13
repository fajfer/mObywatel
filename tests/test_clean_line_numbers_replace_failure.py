# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026
"""Keep the original and backup when replacing staged text fails."""

import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from clean_line_numbers import process_file


class ReplaceFailureTests(unittest.TestCase):
    def test_failed_replace_keeps_original_and_backup_but_removes_staging(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            path = root / "example.txt"
            backup = root / "example.txt.bak"
            original = b"1    a\n2    b\n3    c\n4    d\n5    e\n"
            path.write_bytes(original)

            def refuse_replace(staged, destination):
                self.assertEqual(destination, path)
                self.assertEqual(Path(staged).read_bytes(), b"a\nb\nc\nd\ne\n")
                self.assertEqual(backup.read_bytes(), original)
                raise OSError("synthetic replace refusal")

            with patch("clean_line_numbers.os.replace", side_effect=refuse_replace) as replace:
                changed, message = process_file(path, dry_run=False)
            replace.assert_called_once()

            self.assertFalse(changed)
            self.assertIn("Error: synthetic replace refusal", message)
            self.assertEqual(path.read_bytes(), original)
            self.assertEqual(backup.read_bytes(), original)
            self.assertEqual(set(root.iterdir()), {path, backup})
