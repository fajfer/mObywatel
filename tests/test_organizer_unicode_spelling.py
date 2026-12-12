# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
from tempfile import TemporaryDirectory
import unicodedata
import unittest

from organize_files import organize_files


class OrganizerUnicodeSpellingTests(unittest.TestCase):
    def test_distinct_unicode_spellings_keep_separate_copies(self):
        composed = "zażółć.txt"
        decomposed = unicodedata.normalize("NFD", composed)
        self.assertNotEqual(composed, decomposed)
        with TemporaryDirectory() as work:
            source = Path(work) / "in"
            output = Path(work) / "out"
            source.mkdir()
            entries = {composed: b"first", decomposed: b"second"}
            for name, payload in entries.items():
                (source / f"group__{name}").write_bytes(payload)
            if len(list(source.iterdir())) != len(entries):
                self.skipTest("filesystem does not distinguish Unicode normalization forms")

            result = organize_files(str(source), str(output))

            self.assertEqual((result["processed"], result["skipped"]), (2, 0))
            for name, payload in entries.items():
                self.assertEqual((output / "group" / name).read_bytes(), payload)
                self.assertEqual((source / f"group__{name}").read_bytes(), payload)
