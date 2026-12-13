# SPDX-License-Identifier: CC0-1.0
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors

"""Report a failed rename and stop before the separate content-cleanup pass."""

from contextlib import redirect_stderr, redirect_stdout
from io import StringIO
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

from clean_line_numbers import main


class CleanLineNumbersRenameFailureTests(unittest.TestCase):
    def test_write_reports_rename_failure_without_processing_other_content(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory).resolve()
            original = b"1    alpha\n2    beta\n3    gamma\n4    delta\n5    epsilon\n"
            to_rename = root / "synthetic.txt.html"
            numbered = root / "numbered.txt"
            to_rename.write_bytes(b"synthetic fixture")
            numbered.write_bytes(original)
            stdout, stderr = StringIO(), StringIO()
            with (
                patch("clean_line_numbers.__file__", str(root / "clean_line_numbers.py")),
                patch.object(sys, "argv", ["clean_line_numbers.py", "--rename", "--write"]),
                patch.object(Path, "rename", side_effect=OSError("synthetic filesystem refusal")),
                redirect_stdout(stdout),
                redirect_stderr(stderr),
            ):
                self.assertEqual(main(), 1)
            self.assertIn("rename pass stopped: synthetic filesystem refusal", stderr.getvalue())
            self.assertIn("Earlier renames may already have completed", stderr.getvalue())
            self.assertNotIn("Rename summary", stdout.getvalue())
            self.assertEqual(to_rename.read_bytes(), b"synthetic fixture")
            self.assertFalse((root / "synthetic.txt").exists())
            self.assertEqual(numbered.read_bytes(), original)
            self.assertFalse((root / "numbered.txt.bak").exists())
