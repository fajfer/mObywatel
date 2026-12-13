# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026
"""End-to-end checks for the optional suffix pass on disposable inputs."""

import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


SCRIPT = Path(__file__).resolve().parents[1] / "clean_line_numbers.py"


class RenameSuffixCliTests(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        self.script = self.root / SCRIPT.name
        shutil.copyfile(SCRIPT, self.script)
        self.original = self.root / "notes.txt.html"
        self.destination = self.root / "notes.txt"
        self.standalone_html = self.root / "index.html"
        self.payload = "Fikcyjna notatka: żółć\r\n".encode("utf-8")
        self.original.write_bytes(self.payload)
        self.standalone_html.write_bytes(b"<p>Example</p>\n")

    def run_tool(self, *args):
        result = subprocess.run(
            [sys.executable, str(self.script), *args],
            cwd=self.root, capture_output=True, encoding="utf-8", timeout=10,
        )
        self.assertEqual(result.returncode, 0, result.stderr or result.stdout)
        return result.stdout

    def test_rename_without_write_reports_the_pair_without_moving_it(self):
        output = self.run_tool("--rename")
        self.assertIn("notes.txt.html -> notes.txt", output)
        self.assertEqual(self.original.read_bytes(), self.payload)
        self.assertFalse(self.destination.exists())
        self.assertTrue(self.standalone_html.is_file())

    def test_write_without_rename_keeps_the_suffix(self):
        output = self.run_tool("--write")
        self.assertNotIn("notes.txt.html -> notes.txt", output)
        self.assertEqual(self.original.read_bytes(), self.payload)
        self.assertFalse(self.destination.exists())

    def test_explicit_rename_moves_only_the_double_extension(self):
        self.run_tool("--write", "--rename")
        self.assertFalse(self.original.exists())
        self.assertEqual(self.destination.read_bytes(), self.payload)
        self.assertEqual(self.standalone_html.read_bytes(), b"<p>Example</p>\n")
