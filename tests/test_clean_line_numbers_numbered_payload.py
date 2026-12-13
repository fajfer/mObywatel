# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Remove one display gutter without removing numbered content."""

from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from clean_line_numbers import process_file


class NumberedPayloadTests(unittest.TestCase):
    def test_write_preserves_the_numbered_list_inside_a_numbered_listing(self):
        with TemporaryDirectory() as work:
            path = Path(work) / "fixture.txt"
            payload = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
            original = b"".join(
                str(index).encode("ascii") + b"    " + body
                for index, body in enumerate(payload.splitlines(keepends=True), 1)
            )
            path.write_bytes(original)

            cleaned, message = process_file(path, dry_run=False)

            self.assertTrue(cleaned, message)
            self.assertEqual(path.read_bytes(), payload)
            self.assertEqual(path.with_suffix(".txt.bak").read_bytes(), original)
