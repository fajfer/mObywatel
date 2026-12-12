# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: CC0-1.0

"""An ungrouped file does not share a destination with a grouped file."""

import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerTopLevelGroupTests(unittest.TestCase):
    def test_grouped_and_ungrouped_files_keep_distinct_destinations(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, output = root / "source", root / "output"
            source.mkdir()
            (source / "summary.txt").write_bytes(b"fixture without group")
            (source / "group__summary.txt").write_bytes(b"fixture inside group")

            result = organize_files(str(source), str(output))

            self.assertEqual((result["processed"], result["skipped"]), (2, 0))
            self.assertEqual((output / "summary.txt").read_bytes(), b"fixture without group")
            self.assertEqual((output / "group" / "summary.txt").read_bytes(), b"fixture inside group")
