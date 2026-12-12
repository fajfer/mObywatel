# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: EUPL-1.2

"""Identical filenames in different encoded groups remain separate."""

import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerGroupSeparationTests(unittest.TestCase):
    def test_same_leaf_name_in_two_groups_keeps_two_distinct_copies(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source = root / "source"
            output = root / "output"
            source.mkdir()
            fixtures = {"alpha": b"alpha fixture\n", "beta": b"beta fixture\n"}
            for group, payload in fixtures.items():
                (source / f"{group}__sample.txt").write_bytes(payload)

            result = organize_files(str(source), str(output))

            self.assertEqual((result["processed"], result["skipped"]), (2, 0))
            self.assertEqual(
                {p.relative_to(output).as_posix() for p in output.rglob("*.txt")},
                {"alpha/sample.txt", "beta/sample.txt"},
            )
            for group, payload in fixtures.items():
                with self.subTest(group=group):
                    self.assertEqual((output / group / "sample.txt").read_bytes(), payload)
                    self.assertEqual((source / f"{group}__sample.txt").read_bytes(), payload)
