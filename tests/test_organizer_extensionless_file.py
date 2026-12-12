# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""An encoded filename does not require an extension."""

import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerExtensionlessFileTests(unittest.TestCase):
    def test_dotless_file_in_dotted_directory_is_copied_without_an_added_suffix(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, output = root / "incoming", root / "result"
            source.mkdir()
            item = source / "part.v2__README"
            contents = b"fixture contents\n"
            item.write_bytes(contents)

            result = organize_files(str(source), str(output))

            self.assertEqual((result["processed"], result["skipped"]), (1, 0))
            self.assertEqual(list((output / "part.v2").iterdir()), [output / "part.v2" / "README"])
            self.assertEqual((output / "part.v2" / "README").read_bytes(), contents)
            self.assertEqual(item.read_bytes(), contents)
