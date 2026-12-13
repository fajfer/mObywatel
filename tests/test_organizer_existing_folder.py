# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Keep unrelated siblings in pre-existing destination folders."""

import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerExistingFolderTests(unittest.TestCase):
    def test_new_leaves_can_share_existing_folder_without_touching_other_files(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source = root / "source"
            output = root / "output"
            target = output / "notes"
            source.mkdir()
            target.mkdir(parents=True)
            (target / "existing.txt").write_bytes(b"keep this\n")
            fixtures = {"notes__alpha.txt": b"alpha\r\n", "notes__beta.txt": b"beta\n"}
            for name, payload in fixtures.items():
                (source / name).write_bytes(payload)

            result = organize_files(str(source), str(output))

            self.assertEqual((result["processed"], result["skipped"]), (2, 0))
            self.assertEqual(
                {file.name: file.read_bytes() for file in target.iterdir()},
                {"existing.txt": b"keep this\n", "alpha.txt": b"alpha\r\n", "beta.txt": b"beta\n"},
            )
            self.assertEqual({file.name: file.read_bytes() for file in source.iterdir()}, fixtures)
