# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Reject two CLI paths that resolve to the same working directory."""

from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest


SCRIPT = Path(__file__).resolve().parents[1] / "organize_files.py"


class OrganizerSameDirectoryAliasTests(unittest.TestCase):
    def test_explicit_alias_does_not_copy_into_the_input_directory(self):
        with TemporaryDirectory() as work:
            root = Path(work).resolve()
            source = root / "source folder"
            nested = source / "inside"
            nested.mkdir(parents=True)
            original = source / "notes__fixture.txt"
            original.write_bytes(b"synthetic original\n")

            result = subprocess.run(
                [sys.executable, str(SCRIPT), str(source), "./source folder/inside/.."],
                cwd=root, capture_output=True, encoding="utf-8", timeout=10,
            )

            self.assertEqual(result.returncode, 1)
            self.assertIn("Source and output directories must be different.", result.stderr)
            self.assertNotIn("Processed:", result.stdout)
            self.assertEqual(set(source.iterdir()), {nested, original})
            self.assertEqual(list(nested.iterdir()), [])
            self.assertEqual(original.read_bytes(), b"synthetic original\n")
