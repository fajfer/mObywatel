# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Check ordinary file/folder name conflicts produced within one batch."""

import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerBatchNameConflictTests(unittest.TestCase):
    def test_file_from_same_batch_blocks_later_directory_without_losing_data(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source = root / "source"
            output = root / "output"
            source.mkdir()
            fixtures = {
                "notes": b"first copy\n",
                "notes__draft.txt": b"would need a directory called notes\n",
                "zz-later.txt": b"must not be copied after the conflict\n",
            }
            for name, content in fixtures.items():
                (source / name).write_bytes(content)

            with self.assertRaisesRegex(NotADirectoryError, "blocks creation of the destination directory"):
                organize_files(str(source), str(output))

            self.assertEqual((output / "notes").read_bytes(), fixtures["notes"])
            self.assertEqual(sorted(file.name for file in output.iterdir()), ["notes"])
            self.assertEqual({file.name: file.read_bytes() for file in source.iterdir()}, fixtures)
