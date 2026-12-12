# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
import shutil
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest


SCRIPT = Path(__file__).resolve().parents[1] / "clean_line_numbers.py"


class CleanupRenamedBackupTests(unittest.TestCase):
    def test_backup_uses_the_new_name_when_rename_and_cleanup_both_succeed(self):
        with TemporaryDirectory() as work:
            root = Path(work)
            script = root / SCRIPT.name
            shutil.copyfile(SCRIPT, script)
            folder = root / "synthetic input"
            folder.mkdir()
            old_name = folder / "notes.txt.html"
            new_name = folder / "notes.txt"
            backup = folder / "notes.txt.bak"
            payload = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            old_name.write_bytes(payload)

            result = subprocess.run(
                [sys.executable, str(script), "--write", "--rename"],
                cwd=root, capture_output=True, encoding="utf-8", timeout=10,
            )

            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertEqual(set(folder.iterdir()), {new_name, backup})
            self.assertEqual(backup.read_bytes(), payload)
            self.assertEqual(new_name.read_bytes(), b"alpha\nbeta\ngamma\ndelta\nepsilon\n")

