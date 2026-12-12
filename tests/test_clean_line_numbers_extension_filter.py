# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
"""Check that suffix filtering protects otherwise numbered-looking files."""

import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


class CleanupExtensionFilterTests(unittest.TestCase):
    def test_write_skips_mixed_case_binary_suffix_but_handles_text_without_suffix(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            script = root / "clean_line_numbers.py"
            shutil.copyfile(Path(__file__).resolve().parents[1] / script.name, script)
            text = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            for name in ("fixture.PnG", "notes"):
                (root / name).write_bytes(text)

            result = subprocess.run(
                [sys.executable, str(script), "--write"],
                cwd=root, capture_output=True, encoding="utf-8", timeout=10,
            )
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("Summary: scanned=1, candidates=1, errors=0", result.stdout)
            self.assertEqual((root / "fixture.PnG").read_bytes(), text)
            self.assertFalse((root / "fixture.PnG.bak").exists())
            self.assertEqual((root / "notes").read_bytes(), b"alpha\nbeta\ngamma\ndelta\nepsilon\n")
            self.assertEqual((root / "notes.bak").read_bytes(), text)
