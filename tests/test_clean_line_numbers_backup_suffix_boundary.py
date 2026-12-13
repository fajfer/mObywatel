# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Only a final .bak suffix identifies an excluded backup."""

from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest


SCRIPT = Path(__file__).resolve().parents[1] / "clean_line_numbers.py"


class CleanupBackupSuffixBoundaryTests(unittest.TestCase):
    def test_write_only_skips_bak_at_the_end_of_a_name(self):
        original = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
        with tempfile.TemporaryDirectory() as work:
            root = Path(work)
            script = root / SCRIPT.name
            shutil.copyfile(SCRIPT, script)
            backup = root / "notes.txt.BaK"
            working = root / "notes.BaK.txt"
            backup.write_bytes(original)
            working.write_bytes(original)

            result = subprocess.run(
                [sys.executable, str(script), "--write"],
                cwd=root, capture_output=True, encoding="utf-8", timeout=10,
            )

            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertIn("Summary: scanned=1, candidates=1, errors=0", result.stdout)
            self.assertEqual(working.read_bytes(), b"alpha\nbeta\ngamma\ndelta\nepsilon\n")
            self.assertEqual(working.with_suffix(".txt.bak").read_bytes(), original)
            self.assertEqual(backup.read_bytes(), original)
            self.assertFalse(backup.with_name(backup.name + ".bak").exists())
