# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Keep generated directories untouched in both cleanup passes."""

import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


class CleanupExcludedDirsTests(unittest.TestCase):
    def test_preview_and_write_skip_nested_generated_directories(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            script = root / "clean_line_numbers.py"
            shutil.copyfile(Path(__file__).resolve().parents[1] / script.name, script)
            listing = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            module = root / "demo"
            module.mkdir()
            ordinary = module / "ordinary.txt.html"
            ordinary.write_bytes(listing)

            ignored = [module / name / "ignored.txt.html" for name in ("build", "node_modules")]
            for file in ignored:
                file.parent.mkdir()
                file.write_bytes(listing)

            def run(*flags):
                result = subprocess.run(
                    [sys.executable, str(script), "--rename", *flags],
                    cwd=root, capture_output=True, encoding="utf-8", timeout=10, check=True,
                )
                self.assertNotIn("ignored.txt", result.stdout)
                self.assertIn("Summary: scanned=1, candidates=1, errors=0", result.stdout)
                for file in ignored:
                    self.assertEqual(file.read_bytes(), listing)
                    self.assertEqual(list(file.parent.iterdir()), [file])

            run()
            self.assertEqual(ordinary.read_bytes(), listing)
            self.assertFalse(ordinary.with_suffix("").exists())

            run("--write")
            renamed = ordinary.with_suffix("")
            self.assertFalse(ordinary.exists())
            self.assertEqual(renamed.read_bytes(), b"alpha\nbeta\ngamma\ndelta\nepsilon\n")
            self.assertEqual(renamed.with_suffix(".txt.bak").read_bytes(), listing)
