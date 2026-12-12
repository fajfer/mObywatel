# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""An explicitly empty directory must not select the working directory."""

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


class OrganizerEmptyPathsTests(unittest.TestCase):
    def test_explicit_empty_source_or_destination_is_rejected_without_copying(self):
        script = Path(__file__).resolve().parents[1] / "organize_files.py"
        for args, missing in ((["", "output"], "Source"), (["incoming", ""], "Output")):
            with self.subTest(missing=missing), tempfile.TemporaryDirectory() as directory:
                root = Path(directory)
                source = root / "incoming"
                source.mkdir()
                (source / "source.txt").write_bytes(b"synthetic source")
                (root / "root.txt").write_bytes(b"synthetic current-directory entry")

                run = subprocess.run(
                    [sys.executable, str(script), *args],
                    cwd=root, capture_output=True, text=True, check=False,
                )

                self.assertEqual(run.returncode, 1)
                self.assertIn(f"{missing} directory must not be empty.", run.stderr)
                self.assertEqual({entry.name for entry in root.iterdir()}, {"incoming", "root.txt"})
