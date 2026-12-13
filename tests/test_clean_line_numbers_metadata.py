# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Preserve a synthetic file's mode and timestamp during cleanup."""

import os
import stat
import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class CleanupMetadataTests(unittest.TestCase):
    @unittest.skipUnless(os.name == "posix", "requires POSIX file modes")
    def test_write_and_backup_keep_the_original_mode_and_mtime(self):
        source = b"1  alfa\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "example.txt"
            path.write_bytes(source)
            path.chmod(0o640)
            os.utime(path, ns=(1_600_000_000_000_000_000, 1_600_000_000_000_000_000))
            original = path.stat()

            changed, message = process_file(path, dry_run=False)
            self.assertTrue(changed, message)
            backup = path.with_suffix(".txt.bak")
            for file in (path, backup):
                with self.subTest(file=file.name):
                    metadata = file.stat()
                    self.assertEqual(stat.S_IMODE(metadata.st_mode), stat.S_IMODE(original.st_mode))
                    self.assertEqual(metadata.st_mtime_ns, original.st_mtime_ns)

            self.assertEqual(backup.read_bytes(), source)
            self.assertEqual(path.read_bytes(), b"alfa\nbeta\ngamma\ndelta\nepsilon\n")
