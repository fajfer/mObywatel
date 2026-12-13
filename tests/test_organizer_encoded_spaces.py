# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors

"""Keep leading spaces in filename segments when rebuilding local paths."""

import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerEncodedSpacesTests(unittest.TestCase):
    def test_decoded_path_segments_keep_significant_leading_spaces(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, output = root / "input", root / "output"
            source.mkdir()
            entries = {
                "bundle__ notes__ report.txt": b"synthetic A",
                "bundle__ notes__report.txt": b"synthetic B",
                "bundle__notes__ report.txt": b"synthetic C",
            }
            for name, payload in entries.items():
                (source / name).write_bytes(payload)

            result = organize_files(str(source), str(output))

            self.assertEqual((result["processed"], result["skipped"]), (3, 0))
            restored = {
                file.relative_to(output).parts: file.read_bytes()
                for file in output.rglob("*")
                if file.is_file()
            }
            self.assertEqual(
                restored, {tuple(name.split("__")): payload for name, payload in entries.items()},
            )
            self.assertEqual({file.name: file.read_bytes() for file in source.iterdir()}, entries)
