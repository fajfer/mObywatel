# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors

"""Non-breaking spaces in ordinary numbered prose are not a line-number gutter."""

import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class CleanupNonbreakingSpacesTests(unittest.TestCase):
    def test_nonbreaking_separators_leave_the_entire_file_unchanged(self):
        for separator in ("\u00a0", "\u202f"):
            with self.subTest(separator=separator), tempfile.TemporaryDirectory() as directory:
                path = Path(directory) / "fixture.txt"
                original = "".join(f"{line}{separator * 2}synthetic text\n" for line in range(1, 6)).encode("utf-8")
                path.write_bytes(original)

                preview, _ = process_file(path)
                written, _ = process_file(path, dry_run=False)

                self.assertFalse(preview, "non-breaking spaces must not be treated as gutter padding")
                self.assertFalse(written)
                self.assertEqual(path.read_bytes(), original)
                self.assertCountEqual(Path(directory).iterdir(), [path])
