# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from clean_line_numbers import rename_html_files


class RenameExistingDestinationTests(unittest.TestCase):
    def test_collision_is_not_previewed_or_renamed_but_another_pair_still_is(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            occupied = root / "alpha.txt"
            colliding = root / "alpha.txt.html"
            free = root / "beta.txt"
            eligible = root / "beta.txt.html"
            occupied.write_bytes(b"existing text")
            colliding.write_bytes(b"different source")
            eligible.write_bytes(b"independent source")

            self.assertEqual(rename_html_files(root), [(eligible, free)])
            self.assertFalse(free.exists())
            selected_renames = []
            real_rename = Path.rename

            def rename_only_the_free_pair(source, target):
                selected_renames.append((source, target))
                if source != eligible:
                    self.fail("a colliding pair must never reach the filesystem rename")
                return real_rename(source, target)

            with patch.object(Path, "rename", rename_only_the_free_pair):
                self.assertEqual(rename_html_files(root, dry_run=False), [(eligible, free)])

            self.assertEqual(selected_renames, [(eligible, free)])
            self.assertEqual(occupied.read_bytes(), b"existing text")
            self.assertEqual(colliding.read_bytes(), b"different source")
            self.assertEqual(free.read_bytes(), b"independent source")
            self.assertFalse(eligible.exists())
