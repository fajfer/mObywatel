# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 bartoszruta26-droid

"""An empty source leaves a previously populated output untouched."""

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


class OrganizerEmptySourceTests(unittest.TestCase):
    def test_empty_source_reports_zero_and_keeps_existing_output(self):
        script = Path(__file__).resolve().parents[1] / "organize_files.py"
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, output = root / "source", root / "output"
            source.mkdir()
            existing_dir = output / "prior"
            existing_dir.mkdir(parents=True)
            existing_file = existing_dir / "fixture.txt"
            existing_file.write_bytes(b"copy from an earlier synthetic run\n")

            result = subprocess.run(
                [sys.executable, str(script), str(source), str(output)],
                cwd=root, capture_output=True, encoding="utf-8", timeout=10,
            )

            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertEqual(result.stderr, "")
            self.assertIn("Processed: 0; skipped: 0", result.stdout)
            self.assertEqual(list(source.iterdir()), [])
            self.assertEqual(list(output.iterdir()), [existing_dir])
            self.assertEqual(list(existing_dir.iterdir()), [existing_file])
            self.assertEqual(existing_file.read_bytes(), b"copy from an earlier synthetic run\n")
