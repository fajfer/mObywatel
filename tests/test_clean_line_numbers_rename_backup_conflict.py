# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Exercise a rename followed by refusal to replace an existing backup."""

import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


class CleanupRenameBackupConflictTests(unittest.TestCase):
    def test_rename_is_reported_but_backup_conflict_leaves_content_untouched(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            script = root / "clean_line_numbers.py"
            shutil.copyfile(Path(__file__).resolve().parents[1] / script.name, script)
            source = root / "fixture.txt.html"
            target = root / "fixture.txt"
            backup = root / "fixture.txt.bak"
            original = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            preserved = b"earlier backup, do not replace\n"
            source.write_bytes(original)
            backup.write_bytes(preserved)

            result = subprocess.run(
                [sys.executable, str(script), "--rename", "--write"],
                cwd=root, capture_output=True, encoding="utf-8", timeout=10,
            )

            self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
            self.assertIn("fixture.txt.html -> fixture.txt", result.stdout)
            self.assertIn("Backup already exists", result.stdout)
            self.assertFalse(source.exists())
            self.assertEqual(target.read_bytes(), original)
            self.assertEqual(backup.read_bytes(), preserved)
            self.assertEqual(
                sorted(path.name for path in root.iterdir()),
                [script.name, target.name, backup.name],
            )
