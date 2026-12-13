# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Count original source entries, not the newly created output directory."""

import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from organize_files import organize_files


class OrganizerSourceSnapshotTests(unittest.TestCase):
    def test_new_output_subdirectory_is_not_counted_as_a_skipped_input(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / "sample.txt").write_text("fikcyjny tekst", encoding="utf-8")
            (root / "existing-folder").mkdir()

            result = organize_files(str(root), str(root / "output"))

            self.assertEqual(result["processed"], 1)
            self.assertEqual(result["skipped"], 1)
            self.assertEqual((root / "output" / "sample.txt").read_text(encoding="utf-8"), "fikcyjny tekst")

    def test_failure_listing_source_leaves_no_new_output_directory(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            output = root / "output"
            with patch.object(Path, "iterdir", side_effect=OSError("synthetic listing error")):
                with self.assertRaisesRegex(OSError, "synthetic listing error"):
                    organize_files(str(root), str(output))
            self.assertFalse(output.exists())
