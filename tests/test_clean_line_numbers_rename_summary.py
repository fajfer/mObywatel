# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026
"""Test the separately reported count for the optional filename step."""

import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


SCRIPT = Path(__file__).resolve().parents[1] / "clean_line_numbers.py"


class RenameSummaryTests(unittest.TestCase):
    def test_preview_write_and_then_no_more_renames(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            script = root / SCRIPT.name
            shutil.copyfile(SCRIPT, script)
            (root / "example.txt.html").write_bytes(b"fictional text\n")
            (root / "plain.html").write_bytes(b"<p>Sample</p>\n")
            for flags, expected in (
                ([], None),
                (["--rename"], "Rename summary: candidates=1"),
                (["--write", "--rename"], "Rename summary: renamed=1"),
                (["--rename"], "Rename summary: candidates=0"),
            ):
                with self.subTest(flags=flags, expected=expected):
                    result = subprocess.run(
                        [sys.executable, str(script), *flags], cwd=root,
                        capture_output=True, encoding="utf-8", timeout=10, check=True,
                    )
                    summaries = [
                        line for line in result.stdout.splitlines()
                        if line.startswith("Rename summary:")
                    ]
                    self.assertEqual(summaries, [expected] if expected else [])
