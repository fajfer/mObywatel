# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Preserve the source if copying its backup fails before replacement."""

import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from clean_line_numbers import process_file


class CleanupBackupIOTests(unittest.TestCase):
    def test_interrupted_backup_copy_never_replaces_the_source(self):
        original = b"1  alfa\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            blocked = root / "sample.txt"
            independent = root / "other.txt"
            blocked.write_bytes(original)
            independent.write_bytes(original)

            def fail_after_partial_copy(incoming, outgoing):
                outgoing.write(incoming.read(3))
                raise OSError("synthetic backup write failure")

            with patch("clean_line_numbers.shutil.copyfileobj", side_effect=fail_after_partial_copy):
                with patch("clean_line_numbers.os.replace") as replace:
                    changed, message = process_file(blocked, dry_run=False)

            replace.assert_not_called()
            self.assertFalse(changed)
            self.assertIn("synthetic backup write failure", message)
            self.assertEqual(blocked.read_bytes(), original)
            self.assertEqual(list(root.glob(".sample.txt.*")), [])

            changed, _ = process_file(independent, dry_run=False)
            self.assertTrue(changed)
            self.assertEqual(independent.read_bytes(), b"alfa\nbeta\ngamma\ndelta\nepsilon\n")
            self.assertEqual(independent.with_suffix(".txt.bak").read_bytes(), original)
