# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""A local read failure names its source and stops before creating output."""

import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from organize_files import organize_files


class OrganizerSourceListingFailureTests(unittest.TestCase):
    def test_listing_error_names_source_and_leaves_output_absent(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory).resolve()
            source = root / "wczytanie"
            destination = root / "wynik"
            source.mkdir()
            original = source / "notatka.txt"
            original.write_bytes(b"synthetic\n")
            failure = OSError("fictional directory read failure")
            with patch.object(Path, "iterdir", side_effect=failure):
                with self.assertRaises(OSError) as exc:
                    organize_files(str(source), str(destination))

            self.assertIn(f"Could not list source directory {source}", str(exc.exception))
            self.assertIs(exc.exception.__cause__, failure)
            self.assertFalse(destination.exists())
            self.assertEqual(original.read_bytes(), b"synthetic\n")
