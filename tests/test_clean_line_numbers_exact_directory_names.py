# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Ignore the generated folder by exact name, not an ordinary neighbor."""

import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


class CleanupExactDirectoryNamesTests(unittest.TestCase):
    def test_build_is_excluded_but_build_notes_can_be_previewed_and_cleaned(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            script = root / "clean_line_numbers.py"
            shutil.copyfile(Path(__file__).resolve().parents[1] / script.name, script)
            original = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            generated = root / "build" / "sample.txt.html"
            notes = root / "build-notes" / "sample.txt.html"
            for path in (generated, notes):
                path.parent.mkdir()
                path.write_bytes(original)

            def run(*flags):
                return subprocess.run(
                    [sys.executable, str(script), "--rename", *flags],
                    cwd=root, capture_output=True, encoding="utf-8", timeout=10, check=True,
                )

            preview = run()
            self.assertIn("Summary: scanned=1, candidates=1, errors=0", preview.stdout)
            self.assertEqual(notes.read_bytes(), original)
            self.assertEqual(list(notes.parent.iterdir()), [notes])

            written = run("--write")
            self.assertIn("Summary: scanned=1, candidates=1, errors=0", written.stdout)
            renamed = notes.with_suffix("")
            self.assertEqual(renamed.read_bytes(), b"alpha\nbeta\ngamma\ndelta\nepsilon\n")
            self.assertEqual(renamed.with_suffix(".txt.bak").read_bytes(), original)
            self.assertEqual(generated.read_bytes(), original)
            self.assertEqual(list(generated.parent.iterdir()), [generated])
