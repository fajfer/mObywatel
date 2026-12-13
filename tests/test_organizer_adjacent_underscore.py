# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors

"""An underscore after the directory separator belongs to the restored name."""

import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerAdjacentUnderscoreTests(unittest.TestCase):
    def test_leading_underscore_inside_a_group_is_not_trimmed_or_skipped(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, output = root / "incoming", root / "output"
            source.mkdir()
            entries = {
                "bundle__fixture.txt": b"plain fixture",
                "bundle___fixture.txt": b"distinct fixture",
                "_fixture.txt": b"ignored input",
            }
            for name, payload in entries.items():
                (source / name).write_bytes(payload)

            result = organize_files(str(source), str(output))

            self.assertEqual((result["processed"], result["skipped"]), (2, 1))
            self.assertEqual(
                {p.name: p.read_bytes() for p in (output / "bundle").iterdir()},
                {"fixture.txt": b"plain fixture", "_fixture.txt": b"distinct fixture"},
            )
            self.assertEqual({p.name: p.read_bytes() for p in source.iterdir()}, entries)
