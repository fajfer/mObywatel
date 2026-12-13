# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from clean_line_numbers import process_file


class CleanupDirectExtensionTests(unittest.TestCase):
    def test_direct_call_leaves_excluded_extensions_untouched(self):
        numbered = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  echo\n"
        with TemporaryDirectory() as work:
            for name in ("fixture.PNG", "fixture.svg"):
                with self.subTest(name=name):
                    path = Path(work) / name
                    path.write_bytes(numbered)
                    backup = path.with_name(path.name + ".bak")
                    for dry_run in (True, False):
                        changed, message = process_file(path, dry_run=dry_run)
                        self.assertFalse(changed, message)
                        self.assertIn("excluded extension", message)
                        self.assertEqual(path.read_bytes(), numbered)
                        self.assertFalse(backup.exists())
