# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: EUPL-1.2

"""The explicit CLI help option takes precedence over file mutations."""

import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


class CleanLineNumbersHelpTests(unittest.TestCase):
    def test_help_does_not_clean_or_rename_even_with_write_flags(self):
        source_script = Path(__file__).resolve().parents[1] / "clean_line_numbers.py"
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            script = root / source_script.name
            shutil.copyfile(source_script, script)
            sample = root / "sample.txt.html"
            original = b"1    a\n2    b\n3    c\n4    d\n5    e\n"
            sample.write_bytes(original)

            result = subprocess.run(
                [sys.executable, str(script), "--write", "--rename", "--help"],
                cwd=root, capture_output=True, text=True, timeout=10,
            )

            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertEqual(set(root.iterdir()), {script, sample})
            self.assertIn("usage:", result.stdout.lower())

            help_text = " ".join(result.stdout.split())
            self.assertIn("the script's directory, not the current working directory", help_text)
            self.assertNotIn("Summary:", result.stdout)
            self.assertEqual(sample.read_bytes(), original)
