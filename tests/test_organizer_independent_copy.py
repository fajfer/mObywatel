# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 bartoszruta26-droid

"""Editing an organized copy must not affect its source."""

import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerIndependentCopyTests(unittest.TestCase):
    def test_existing_source_remains_independent_after_editing_the_copy(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, output = root / "source", root / "output"
            source.mkdir()
            original = source / "group__fixture.txt"
            original.write_bytes(b"synthetic original\n")

            result = organize_files(str(source), str(output))
            self.assertEqual(result["processed"], 1)
            copied = output / "group" / "fixture.txt"
            self.assertEqual(copied.read_bytes(), original.read_bytes())

            copied.write_bytes(b"edited output\n")
            self.assertEqual(original.read_bytes(), b"synthetic original\n")
            self.assertEqual(copied.read_bytes(), b"edited output\n")
