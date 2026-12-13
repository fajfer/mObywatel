# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Use the number width of each row, not a single document-wide width."""

from pathlib import Path
import tempfile
import unittest

from clean_line_numbers import process_file


class CleanupMixedPrefixWidthTests(unittest.TestCase):
    def test_write_keeps_payload_when_number_padding_changes(self):
        rows = [f"{i:04d}   entry {i}\n" for i in range(1, 10)]
        rows.extend(("10     005 items\n", "000011   +12\n"))
        original = "".join(rows).encode("utf-8")
        expected = ("".join(f"entry {i}\n" for i in range(1, 10)) + "  005 items\n+12\n").encode("utf-8")

        with tempfile.TemporaryDirectory() as work:
            path = Path(work) / "notes.txt"
            path.write_bytes(original)

            changed, message = process_file(path, dry_run=False)

            self.assertTrue(changed, message)
            self.assertEqual(path.read_bytes(), expected)
            self.assertEqual(path.with_suffix(".txt.bak").read_bytes(), original)
