# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 bartoszruta26-droid

"""An invalid ordinary name reports the number of copies already finished."""

import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerInvalidNameAfterCopyTests(unittest.TestCase):
    def test_incomplete_name_reports_prior_copies_without_changing_them(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, output = root / "source", root / "output"
            source.mkdir()
            values = {
                "a__ready.txt": b"finished copy",
                "b__": b"missing final name",
                "c__later.txt": b"not reached",
            }
            for name, value in values.items():
                (source / name).write_bytes(value)

            with self.assertRaises(ValueError) as error:
                organize_files(str(source), str(output))

            self.assertIn("'b__'", str(error.exception))
            self.assertIn("Files fully copied before failure: 1.", str(error.exception))
            self.assertEqual((output / "a" / "ready.txt").read_bytes(), values["a__ready.txt"])
            self.assertFalse((output / "b").exists())
            self.assertFalse((output / "c").exists())
            self.assertEqual({p.name: p.read_bytes() for p in source.iterdir()}, values)
