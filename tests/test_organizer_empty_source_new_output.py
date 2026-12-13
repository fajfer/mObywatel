# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""An empty source still returns a usable, empty output directory."""

from pathlib import Path
import subprocess
import sys
import tempfile
import unittest


SCRIPT = Path(__file__).resolve().parents[1] / "organize_files.py"


class OrganizerEmptySourceNewOutputTests(unittest.TestCase):
    def test_empty_source_prepares_a_new_output_and_reports_zero(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory).resolve()
            source = root / "input"
            output = root / "reports" / "output"
            source.mkdir()
            self.assertFalse(output.parent.exists())

            result = subprocess.run(
                [sys.executable, str(SCRIPT), str(source), str(output)],
                cwd=root, capture_output=True, encoding="utf-8", timeout=10,
            )

            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertEqual(result.stderr, "")
            self.assertEqual(
                result.stdout.splitlines(),
                ["Processed: 0; skipped: 0", f"Output: {output}"],
            )
            self.assertTrue(output.is_dir())
            self.assertEqual(list(output.iterdir()), [])
            self.assertEqual(list(source.iterdir()), [])
