# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 bartoszruta26-droid

"""Preserve multiple filename extensions and bytes when restoring paths."""

import tempfile
import unittest
from pathlib import Path

from organize_files import organize_files


class OrganizerCompoundExtensionTests(unittest.TestCase):
    def test_decoding_names_does_not_remove_any_extension(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, output = root / "source", root / "output"
            source.mkdir()
            expected = {"fixture.tar.gz": b"synthetic A\x00", "fixture.gz": b"synthetic B\xff"}
            for name, payload in expected.items():
                (source / f"group__nested__{name}").write_bytes(payload)

            result = organize_files(str(source), str(output))

            self.assertEqual((result["processed"], result["skipped"]), (2, 0))
            restored = output / "group" / "nested"
            self.assertEqual({p.name: p.read_bytes() for p in restored.iterdir()}, expected)
            self.assertEqual(
                {p.name: p.read_bytes() for p in source.iterdir()},
                {f"group__nested__{name}": payload for name, payload in expected.items()},
            )
