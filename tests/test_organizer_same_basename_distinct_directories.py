# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Two directories with the same basename are still distinct."""

from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest

SCRIPT = Path(__file__).resolve().parents[1] / "organize_files.py"


class OrganizerSameBasenameTests(unittest.TestCase):
    def test_cli_copies_between_different_directories_named_notes(self):
        with TemporaryDirectory() as work:
            root = Path(work).resolve()
            source = root / "incoming" / "notes"
            source.mkdir(parents=True)
            original = source / "group__fixture.txt"
            original.write_bytes(b"synthetic notes\n")
            output = root / "results" / "notes"
            result = subprocess.run(
                [sys.executable, str(SCRIPT), "incoming/notes", "results/notes"],
                cwd=root, capture_output=True, encoding="utf-8", timeout=10,
            )

            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertEqual(
                result.stdout.splitlines(),
                ["Processed: 1; skipped: 0", f"Output: {output}"],
            )
            self.assertEqual((output / "group" / "fixture.txt").read_bytes(), b"synthetic notes\n")
            self.assertEqual(original.read_bytes(), b"synthetic notes\n")
            self.assertEqual(list(source.iterdir()), [original])
