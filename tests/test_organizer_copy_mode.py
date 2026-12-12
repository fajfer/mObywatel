# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

import os
from pathlib import Path
import stat
from tempfile import TemporaryDirectory
import unittest

from organize_files import organize_files


@unittest.skipUnless(os.name == "posix", "requires POSIX file modes")
class OrganizerCopyModeTests(unittest.TestCase):
    def test_copy_keeps_source_mode_without_broadening_read_access(self):
        with TemporaryDirectory() as work:
            root = Path(work)
            source = root / "source"
            source.mkdir()
            original = source / "group__sample.txt"
            original.write_bytes(b"synthetic note")
            original.chmod(0o640)
            if stat.S_IMODE(original.stat().st_mode) != 0o640:
                self.skipTest("filesystem does not preserve POSIX mode bits")
            output = root / "result"

            result = organize_files(str(source), str(output))

            copied = output / "group" / "sample.txt"
            self.assertEqual(result["processed"], 1)
            self.assertEqual(copied.read_bytes(), original.read_bytes())
            self.assertEqual(stat.S_IMODE(copied.stat().st_mode), 0o640)
            self.assertEqual(stat.S_IMODE(original.stat().st_mode), 0o640)
