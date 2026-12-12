# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: EUPL-1.2

"""Verify the organizer keeps a source file's modification time on the copy."""

import os
import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerCopyTimestampTests(unittest.TestCase):
    def test_restored_file_keeps_source_modification_time(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source = root / "source"
            output = root / "output"
            source.mkdir()
            original = source / "notes__sample.txt"
            payload = b"synthetic text\n"
            original.write_bytes(payload)
            timestamp = 1_600_000_000
            os.utime(original, (timestamp, timestamp))
            before = original.stat().st_mtime_ns

            result = organize_files(str(source), str(output))

            copied = output / "notes" / "sample.txt"
            self.assertEqual(result["processed"], 1)
            self.assertEqual(copied.read_bytes(), payload)
            self.assertEqual(copied.stat().st_mtime_ns, before)
            self.assertEqual(original.stat().st_mtime_ns, before)
