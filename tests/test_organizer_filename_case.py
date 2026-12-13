# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Keep filenames that differ only by case distinct on case-sensitive volumes."""

import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerFilenameCaseTests(unittest.TestCase):
    def test_decoded_names_keep_their_original_case_and_bytes(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, output = root / "source", root / "output"
            source.mkdir()
            (source / "group__Notes.TXT").write_bytes(b"fixture upper\n")
            if (source / "group__notes.txt").exists():
                self.skipTest("case-insensitive temporary volume")
            (source / "group__notes.txt").write_bytes(b"fixture lower\n")

            result = organize_files(str(source), str(output))

            self.assertEqual((result["processed"], result["skipped"]), (2, 0))
            self.assertEqual(
                {file.name: file.read_bytes() for file in (output / "group").iterdir()},
                {"Notes.TXT": b"fixture upper\n", "notes.txt": b"fixture lower\n"},
            )
            self.assertEqual(
                {file.name: file.read_bytes() for file in source.iterdir()},
                {"group__Notes.TXT": b"fixture upper\n", "group__notes.txt": b"fixture lower\n"},
            )
