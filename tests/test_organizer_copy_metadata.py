# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""Check that the local organizer handles preserved or failed file metadata."""

import os
import shutil
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from organize_files import organize_files


class OrganizerCopyMetadataTests(unittest.TestCase):
    def test_nested_copy_preserves_source_modification_time(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            source = root / "source"
            output = root / "output"
            source.mkdir()
            original = source / "group__sample.txt"
            original.write_bytes(b"fixture\r\n")
            timestamp = 946684800
            os.utime(original, (timestamp, timestamp))
            expected_mtime_ns = original.stat().st_mtime_ns

            result = organize_files(str(source), str(output))

            copy = output / "group" / "sample.txt"
            self.assertEqual(result["processed"], 1)
            self.assertEqual(copy.read_bytes(), b"fixture\r\n")
            self.assertEqual(copy.stat().st_mtime_ns, expected_mtime_ns)
            self.assertEqual(original.stat().st_mtime_ns, expected_mtime_ns)

    def test_metadata_failure_does_not_count_bytes_already_written_as_success(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            source = root / "source"
            output = root / "output"
            source.mkdir()
            for name in ("a.txt", "b.txt", "c.txt"):
                (source / name).write_bytes(name.encode("ascii"))

            real_copy = shutil.copy2

            def reject_second_file(source_file, target_file, **options):
                if Path(source_file).name == "b.txt":
                    shutil.copyfile(source_file, target_file)
                    raise OSError("synthetic metadata failure")
                return real_copy(source_file, target_file, **options)

            with (
                patch("organize_files.shutil.copy2", side_effect=reject_second_file),
                self.assertRaisesRegex(OSError, r"synthetic metadata failure.*before failure: 1\."),
            ):
                organize_files(str(source), str(output))

            self.assertEqual((output / "a.txt").read_bytes(), b"a.txt")
            self.assertEqual((output / "b.txt").read_bytes(), b"b.txt")
            self.assertFalse((output / "c.txt").exists())
            self.assertEqual(
                {file.name: file.read_bytes() for file in source.iterdir()},
                {name: name.encode("ascii") for name in ("a.txt", "b.txt", "c.txt")},
            )
