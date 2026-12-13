# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026

"""A numbered prefix alone must not authorize changing the rest of a file."""

import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


class CleanupLateUnnumberedLineTests(unittest.TestCase):
    def test_long_numbered_prefix_followed_by_text_is_not_a_candidate(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            script = root / "clean_line_numbers.py"
            shutil.copyfile(Path(__file__).resolve().parents[1] / script.name, script)
            prefix = "".join(f"{index}  fixture line\n" for index in range(1, 250))
            self.assertGreater(len(prefix), 1024)
            original = (prefix + "Unnumbered final note.\n").encode("utf-8")
            fixture = root / "fixture.txt"
            fixture.write_bytes(original)

            for flags in ([], ["--write"]):
                with self.subTest(flags=flags):
                    result = subprocess.run(
                        [sys.executable, str(script), *flags],
                        cwd=root, capture_output=True, encoding="utf-8", timeout=10, check=True,
                    )
                    self.assertIn("Summary: scanned=1, candidates=0, errors=0", result.stdout)
                    self.assertEqual(fixture.read_bytes(), original)
                    self.assertEqual(sorted(file.name for file in root.iterdir()), [script.name, fixture.name])
