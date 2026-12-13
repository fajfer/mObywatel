# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class EncodedDirectorySkipTest(unittest.TestCase):
    def test_encoded_directory_is_not_decoded_but_neighboring_file_is(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, output = root / "incoming", root / "out"
            source.mkdir()
            source_folder = source / "notes__archive"
            source_folder.mkdir()
            (source_folder / "draft.txt").write_bytes(b"leave this in the directory")
            (source / "notes__index.txt").write_bytes(b"copy this file")

            result = organize_files(str(source), str(output))

            self.assertEqual((result["processed"], result["skipped"]), (1, 1))
            self.assertEqual((output / "notes" / "index.txt").read_bytes(), b"copy this file")
            self.assertFalse((output / "notes" / "archive").exists())
            self.assertEqual((source_folder / "draft.txt").read_bytes(), b"leave this in the directory")
