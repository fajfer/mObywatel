# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""An explicit output argument named --help is a directory, not an option."""

from pathlib import Path
import subprocess
import sys
import tempfile
import unittest


SCRIPT = Path(__file__).resolve().parents[1] / "organize_files.py"


class OrganizerLiteralHelpDestinationTests(unittest.TestCase):
    def test_end_of_options_keeps_a_literal_help_destination(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory).resolve()
            original = root / "input" / "notes__fixture.txt"
            original.parent.mkdir()
            payload = b"synthetic note\n"
            original.write_bytes(payload)

            result = subprocess.run(
                [sys.executable, str(SCRIPT), "--", "input", "--help"],
                cwd=root, capture_output=True, encoding="utf-8", timeout=10,
            )

            output = root / "--help"
            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertEqual(result.stdout.splitlines(), [
                "Processed: 1; skipped: 0", f"Output: {output}",
            ])
            self.assertEqual((output / "notes" / "fixture.txt").read_bytes(), payload)
            self.assertEqual(original.read_bytes(), payload)
            self.assertFalse((root / "organized").exists())
