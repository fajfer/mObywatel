# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Protect source and backup if preparing replacement metadata fails."""

import shutil
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from clean_line_numbers import process_file


class CleanupReplacementMetadataFailureTests(unittest.TestCase):
    def test_metadata_failure_does_not_replace_source_or_leave_staging_file(self):
        data = b"1  alfa\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source = root / "example.txt"
            backup = source.with_suffix(".txt.bak")
            source.write_bytes(data)
            directories_seen = []
            real_copystat = shutil.copystat

            def copy_metadata(original, destination, **kwargs):
                target = Path(destination)
                directories_seen.append(target.parent)
                if target == backup:
                    return real_copystat(original, destination, **kwargs)
                self.assertNotEqual(target, source)
                self.assertTrue(target.is_file())
                raise OSError("synthetic staging metadata failure")

            with patch("clean_line_numbers.shutil.copystat", side_effect=copy_metadata):
                with patch("clean_line_numbers.os.replace") as replace:
                    changed, message = process_file(source, dry_run=False)

            self.assertEqual(directories_seen, [root, root])
            replace.assert_not_called()
            self.assertFalse(changed)
            self.assertIn("synthetic staging metadata failure", message)
            self.assertEqual(source.read_bytes(), data)
            self.assertEqual(backup.read_bytes(), data)
            self.assertEqual(set(root.iterdir()), {source, backup})
