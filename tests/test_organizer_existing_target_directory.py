# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from organize_files import organize_files


class OrganizerExistingTargetDirectoryTests(unittest.TestCase):
    def test_existing_directory_at_the_file_destination_is_a_collision(self):
        with TemporaryDirectory() as work:
            root = Path(work)
            source, output = root / "source", root / "output"
            source.mkdir()
            original = source / "group__notes.txt"
            original.write_bytes(b"synthetic note")
            occupied = output / "group" / "notes.txt"
            occupied.mkdir(parents=True)
            existing = occupied / "previous.txt"
            existing.write_bytes(b"earlier synthetic result")

            with self.assertRaises(FileExistsError) as error:
                organize_files(str(source), str(output))
            self.assertIn(f"Refusing to overwrite existing directory: {occupied.resolve()}", str(error.exception))
            self.assertIn("Files fully copied before failure: 0.", str(error.exception))

            self.assertEqual(list(occupied.iterdir()), [existing])
            self.assertEqual(existing.read_bytes(), b"earlier synthetic result")
            self.assertEqual(original.read_bytes(), b"synthetic note")
