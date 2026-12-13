# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Rename only regular files, keeping non-regular entries in place."""

import os
import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import rename_html_files


class CleanupRenameRegularFilesTests(unittest.TestCase):
    @unittest.skipUnless(hasattr(os, "mkfifo"), "requires POSIX FIFO support")
    def test_a_named_pipe_is_neither_listed_nor_renamed(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            pipe = root / "test-stream.txt.html"
            regular = root / "example.txt.html"
            renamed = root / "example.txt"
            try:
                os.mkfifo(pipe)
            except OSError as error:
                self.skipTest(f"FIFO unavailable in this filesystem: {error}")
            regular.write_text("Fikcyjny tekst", encoding="utf-8")

            self.assertEqual(rename_html_files(root, dry_run=True), [(regular, renamed)])
            self.assertTrue(regular.is_file())
            self.assertFalse(renamed.exists())

            self.assertEqual(rename_html_files(root, dry_run=False), [(regular, renamed)])
            self.assertFalse(regular.exists())
            self.assertEqual(renamed.read_text(encoding="utf-8"), "Fikcyjny tekst")
            self.assertTrue(pipe.is_fifo())
            self.assertFalse((root / "test-stream.txt").exists())
