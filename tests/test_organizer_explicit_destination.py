# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest


SCRIPT = Path(__file__).resolve().parents[1] / "organize_files.py"


class OrganizerExplicitDestinationTests(unittest.TestCase):
    def test_explicit_relative_destination_with_spaces_is_used_and_reported(self):
        with TemporaryDirectory() as work:
            root = Path(work).resolve()
            original = root / "input files" / "group__sample.txt"
            original.parent.mkdir()
            original.write_bytes(b"synthetic note")
            destination = root / "work results" / "organized copies"

            result = subprocess.run(
                [sys.executable, str(SCRIPT), "input files", "work results/organized copies"],
                cwd=root, capture_output=True, encoding="utf-8", timeout=10,
            )

            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertIn(f"Output: {destination}", result.stdout)
            self.assertEqual((destination / "group/sample.txt").read_bytes(), b"synthetic note")
            self.assertEqual(original.read_bytes(), b"synthetic note")
            self.assertFalse((root / "organized").exists())
