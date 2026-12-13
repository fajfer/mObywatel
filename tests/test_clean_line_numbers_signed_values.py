# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
import tempfile
import unittest
from pathlib import Path

from clean_line_numbers import process_file


class SignedValuesAreNotLineNumbers(unittest.TestCase):
    def test_positive_signs_in_sequential_values_are_not_a_line_number_gutter(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            signed_path = root / "values.txt"
            listing_path = root / "listing.txt"
            labels = ("alpha", "beta", "gamma", "delta", "epsilon")
            signed = "".join(f"+{i}  {label}\n" for i, label in enumerate(labels, 1)).encode()
            listing = signed.replace(b"+", b"")
            signed_path.write_bytes(signed)
            listing_path.write_bytes(listing)

            self.assertFalse(process_file(signed_path)[0])
            self.assertFalse(process_file(signed_path, dry_run=False)[0])
            self.assertEqual(signed_path.read_bytes(), signed)
            self.assertFalse(signed_path.with_suffix(".txt.bak").exists())

            changed, message = process_file(listing_path, dry_run=False)
            self.assertTrue(changed, message)
            self.assertEqual(listing_path.read_bytes(), ("\n".join(labels) + "\n").encode())
            self.assertEqual(listing_path.with_suffix(".txt.bak").read_bytes(), listing)
