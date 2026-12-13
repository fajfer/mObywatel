# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
import shutil
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from organize_files import organize_files


class OrganizerStopAfterCopyFailure(unittest.TestCase):
    def test_io_failure_does_not_attempt_the_next_source(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, output = root / "incoming", root / "out"
            source.mkdir()
            fixtures = {"a.txt": b"first", "b.txt": b"second", "c.txt": b"third"}
            for name, data in fixtures.items():
                (source / name).write_bytes(data)
            attempted = []
            copy_original = shutil.copy2

            def copy_until_failure(original, target):
                attempted.append(original.name)
                if original.name == "b.txt":
                    target.write_bytes(b"sec")
                    raise OSError("synthetic interrupted copy")
                return copy_original(original, target)

            with patch("organize_files.shutil.copy2", side_effect=copy_until_failure):
                with self.assertRaisesRegex(OSError, "Files fully copied before failure: 1"):
                    organize_files(str(source), str(output))

            self.assertEqual(attempted, ["a.txt", "b.txt"])
            self.assertEqual((output / "a.txt").read_bytes(), fixtures["a.txt"])
            self.assertFalse((output / "c.txt").exists())
            self.assertEqual({name: (source / name).read_bytes() for name in fixtures}, fixtures)
