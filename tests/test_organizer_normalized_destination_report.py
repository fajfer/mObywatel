# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


class OrganizerNormalizedDestinationReport(unittest.TestCase):
    def test_report_points_to_the_written_directory_after_parent_segment(self):
        script = Path(__file__).resolve().parents[1] / "organize_files.py"
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory).resolve()
            caller, source = root / "caller", root / "inputs"
            caller.mkdir()
            source.mkdir()
            (caller / "alias").mkdir()
            fixture = source / "group__sample.txt"
            fixture.write_bytes(b"offline sample")
            destination = caller / "saved copies"

            result = subprocess.run(
                [sys.executable, str(script), "../inputs", "alias/../saved copies"],
                cwd=caller, capture_output=True, encoding="utf-8", timeout=10,
            )

            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertEqual(
                [line for line in result.stdout.splitlines() if line.startswith("Output: ")],
                [f"Output: {destination}"],
            )
            self.assertEqual((destination / "group" / "sample.txt").read_bytes(), b"offline sample")
            self.assertEqual(list((caller / "alias").iterdir()), [])
            self.assertEqual(fixture.read_bytes(), b"offline sample")
