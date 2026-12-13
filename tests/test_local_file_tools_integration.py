# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Use the local file tools together without rewriting the input directory."""

from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from clean_line_numbers import process_file
from organize_files import organize_files


class LocalFileToolsIntegrationTests(unittest.TestCase):
    def test_cleaning_an_organized_copy_leaves_input_bytes_untouched(self):
        with TemporaryDirectory() as work:
            root = Path(work)
            source, output = root / "source", root / "output"
            source.mkdir()
            original = b"1  alpha\r\n2  beta\r\n3  gamma\r\n4  delta\r\n5  echo\r\n"
            numbered = source / "group__notes.txt"
            numbered.write_bytes(original)

            result = organize_files(str(source), str(output))

            self.assertEqual((result["processed"], result["skipped"]), (1, 0))
            copy = output / "group" / "notes.txt"
            backup = copy.with_name(copy.name + ".bak")
            self.assertEqual(copy.read_bytes(), original)
            self.assertTrue(process_file(copy, dry_run=True)[0])
            self.assertFalse(backup.exists())
            success, message = process_file(copy, dry_run=False)
            self.assertTrue(success, message)
            self.assertEqual(copy.read_bytes(), b"alpha\r\nbeta\r\ngamma\r\ndelta\r\necho\r\n")
            self.assertEqual(backup.read_bytes(), original)
            self.assertEqual({p.name: p.read_bytes() for p in source.iterdir()},
                             {numbered.name: original})

    def test_organizer_retry_leaves_the_cleaned_copy_and_backup_intact(self):
        with TemporaryDirectory() as work:
            root = Path(work)
            source, output = root / "source", root / "output"
            source.mkdir()
            numbered = source / "group__notes.txt"
            original = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  echo\n"
            numbered.write_bytes(original)
            organize_files(str(source), str(output))

            copy = output / "group" / "notes.txt"
            backup = copy.with_name(copy.name + ".bak")
            cleaned = b"alpha\nbeta\ngamma\ndelta\necho\n"
            changed, message = process_file(copy, dry_run=False)
            self.assertTrue(changed, message)

            with self.assertRaises(FileExistsError):
                organize_files(str(source), str(output))

            self.assertEqual(copy.read_bytes(), cleaned)
            self.assertEqual(backup.read_bytes(), original)
            self.assertEqual(numbered.read_bytes(), original)
            self.assertEqual(set(copy.parent.iterdir()), {copy, backup})
