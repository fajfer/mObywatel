# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Keep rename previews accurate even when one rename would open another path."""

import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from clean_line_numbers import rename_html_files


class CleanupRenameChainTests(unittest.TestCase):
    def test_an_initial_collision_cannot_become_a_rename_in_the_same_run(self):
        inner_name = "sample.txt.html"
        outer_name = "sample.txt.html.html"
        for names in ((inner_name, outer_name), (outer_name, inner_name)):
            with self.subTest(names=names), tempfile.TemporaryDirectory() as directory:
                folder = Path(directory)
                inner = folder / inner_name
                outer = folder / outer_name
                destination = folder / "sample.txt"
                inner.write_bytes(b"First sample.\n")
                outer.write_bytes(b"Second sample.\n")
                with patch("clean_line_numbers.os.walk", return_value=[(directory, [], list(names))]):
                    preview = rename_html_files(folder)
                self.assertEqual(preview, [(inner, destination)])
                self.assertFalse(destination.exists())
                with patch("clean_line_numbers.os.walk", return_value=[(directory, [], list(names))]):
                    applied = rename_html_files(folder, dry_run=False)

                self.assertEqual(applied, preview)
                self.assertFalse(inner.exists())
                self.assertEqual(destination.read_bytes(), b"First sample.\n")
                self.assertEqual(outer.read_bytes(), b"Second sample.\n")
