# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Do not treat Markdown ordered-list markers as a display gutter."""

import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class CleanupMarkdownListTests(unittest.TestCase):
    def test_ordered_lists_with_punctuation_are_not_rewritten(self):
        for marker in (".", ")"):
            with self.subTest(marker=marker), tempfile.TemporaryDirectory() as work:
                path = Path(work) / "lista.md"
                original = "".join(f"{n}{marker}  punkt {n}\r\n" for n in range(1, 7)).encode()
                path.write_bytes(original)

                for dry_run in (True, False):
                    with self.subTest(dry_run=dry_run):
                        changed, message = process_file(path, dry_run=dry_run)
                        self.assertFalse(changed, message)
                        self.assertIn("No strict sequential line numbering", message)
                        self.assertEqual(path.read_bytes(), original)
                        self.assertFalse(path.with_suffix(".md.bak").exists())
