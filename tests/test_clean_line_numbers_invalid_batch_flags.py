# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
import shutil
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest


SCRIPT = Path(__file__).resolve().parents[1] / "clean_line_numbers.py"


class CleanupInvalidBatchFlagsTests(unittest.TestCase):
    def test_unknown_flag_prevents_both_write_and_rename(self):
        with TemporaryDirectory() as work:
            root = Path(work)
            script = root / SCRIPT.name
            shutil.copyfile(SCRIPT, script)
            listing = root / "notes.txt"
            payload = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            listing.write_bytes(payload)
            rename_candidate = root / "example.txt.html"
            rename_candidate.write_bytes(b"synthetic note")

            result = subprocess.run(
                [sys.executable, str(script), "--write", "--rename", "--not-an-option"],
                cwd=root, capture_output=True, encoding="utf-8", timeout=10,
            )

            self.assertEqual(result.returncode, 2, result.stdout + result.stderr)
            self.assertIn("unrecognized arguments", result.stderr)
            self.assertNotIn("Summary:", result.stdout)
            self.assertEqual(set(root.iterdir()), {script, listing, rename_candidate})
            self.assertEqual(listing.read_bytes(), payload)
            self.assertEqual(rename_candidate.read_bytes(), b"synthetic note")

