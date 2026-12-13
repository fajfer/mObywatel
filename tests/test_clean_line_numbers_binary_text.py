# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Do not clean NUL-containing input that resembles numbered text."""

import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class CleanupBinaryTextTests(unittest.TestCase):
    def test_nul_containing_listing_is_unchanged_in_preview_and_write(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            path = root / "example.txt"
            # Keep the NUL past the initial UTF-8 sample used during a directory scan.
            original = b"1  " + b"a" * 1100 + b"\x00\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            path.write_bytes(original)
            for dry_run in (True, False):
                with self.subTest(dry_run=dry_run):
                    changed, message = process_file(path, dry_run=dry_run)
                    self.assertFalse(changed)
                    self.assertIn("NUL byte", message)
                    self.assertEqual(path.read_bytes(), original)
                    self.assertEqual(list(root.iterdir()), [path])

    def test_cli_reports_nul_skip_without_calling_it_a_failed_write(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            script = root / "clean_line_numbers.py"
            shutil.copyfile(Path(__file__).resolve().parents[1] / script.name, script)
            path = root / "fixture.txt"
            original = b"1  " + b"a" * 1100 + b"\x00\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            path.write_bytes(original)

            for flags in ([], ["--write"]):
                with self.subTest(flags=flags):
                    result = subprocess.run(
                        [sys.executable, str(script), *flags],
                        cwd=root, capture_output=True, encoding="utf-8", timeout=10,
                    )
                    self.assertEqual(result.returncode, 0, result.stderr)
                    self.assertIn("fixture.txt: Skipped input containing a NUL byte", result.stdout)
                    self.assertIn("Summary: scanned=1, candidates=0, errors=0", result.stdout)
                    self.assertEqual(path.read_bytes(), original)
                    self.assertEqual(set(root.iterdir()), {path, script})
