# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors

"""Do not treat files without suffixes as necessarily being UTF-8 text."""

import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerBinaryWithoutExtensionTests(unittest.TestCase):
    def test_binary_file_without_extension_is_copied_byte_for_byte(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, destination = root / "source", root / "destination"
            source.mkdir()
            entries = {
                "samples__payload": b"\xff\x00\x80\r\n\xf0",
                "samples__note.txt": b"synthetic text\r\n",
            }
            for name, payload in entries.items():
                (source / name).write_bytes(payload)

            result = organize_files(str(source), str(destination))

            self.assertEqual((result["processed"], result["skipped"]), (2, 0))
            self.assertEqual((destination / "samples" / "payload").read_bytes(), entries["samples__payload"])
            self.assertEqual((destination / "samples" / "note.txt").read_bytes(), entries["samples__note.txt"])
            self.assertEqual({p.name: p.read_bytes() for p in source.iterdir()}, entries)
