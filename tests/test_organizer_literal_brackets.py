# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Literal punctuation in synthetic filenames is preserved after decoding."""

from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from organize_files import organize_files


class OrganizerLiteralBracketsTests(unittest.TestCase):
    def test_bracketed_directory_and_hash_in_filename_are_literal(self):
        with TemporaryDirectory() as work:
            root = Path(work)
            source, output = root / "source", root / "output"
            source.mkdir()
            entries = {
                "set[01]__take#1.txt": b"synthetic bracketed",
                "set0__take#1.txt": b"synthetic plain",
            }
            for name, payload in entries.items():
                (source / name).write_bytes(payload)

            result = organize_files(str(source), str(output))

            self.assertEqual((result["processed"], result["skipped"]), (2, 0))
            self.assertEqual(
                {
                    p.relative_to(output).as_posix(): p.read_bytes()
                    for p in output.rglob("*")
                    if p.is_file()
                },
                {
                    "set[01]/take#1.txt": b"synthetic bracketed",
                    "set0/take#1.txt": b"synthetic plain",
                },
            )
            self.assertEqual({p.name: p.read_bytes() for p in source.iterdir()}, entries)
