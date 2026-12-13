# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Check that preview never even attempts to allocate or write files."""

import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from clean_line_numbers import process_file


class CleanupPreviewReadOnlyTests(unittest.TestCase):
    def test_preview_needs_no_write_access_even_for_a_numbered_file(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            fixture = root / "fixture.txt"
            original = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            fixture.write_bytes(original)
            real_open = Path.open

            def open_read_only(path, mode="r", *args, **kwargs):
                if any(flag in mode for flag in "wax+"):
                    raise AssertionError("preview attempted to open a file for writing")
                return real_open(path, mode, *args, **kwargs)

            with (
                patch.object(Path, "open", open_read_only),
                patch("clean_line_numbers.tempfile.mkstemp",
                      side_effect=AssertionError("preview attempted to allocate a temporary file")),
                patch("clean_line_numbers.os.replace",
                      side_effect=AssertionError("preview attempted to replace a file")),
            ):
                candidate, message = process_file(fixture, dry_run=True)

            self.assertTrue(candidate, message)
            self.assertIn("preview only", message)
            self.assertEqual(fixture.read_bytes(), original)
            self.assertEqual(list(root.iterdir()), [fixture])
