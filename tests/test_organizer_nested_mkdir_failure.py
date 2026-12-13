# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch

from organize_files import organize_files


class OrganizerNestedMkdirFailureTests(unittest.TestCase):
    def test_denial_reports_failed_subdirectory_source_and_completed_count(self):
        with TemporaryDirectory() as work:
            root = Path(work).resolve()
            source, output = root / "source", root / "output"
            source.mkdir()
            entries = {"a.txt": b"copied", "b__example.txt": b"kept", "c.txt": b"unread"}
            for name, payload in entries.items():
                (source / name).write_bytes(payload)

            mkdir = Path.mkdir

            def deny_one_subdir(path, *args, **kwargs):
                if path == output / "b":
                    raise PermissionError("synthetic folder denial")
                return mkdir(path, *args, **kwargs)

            with patch.object(Path, "mkdir", deny_one_subdir):
                with self.assertRaises(OSError) as caught:
                    organize_files(str(source), str(output))

            self.assertIsInstance(caught.exception.__cause__, PermissionError)
            message = str(caught.exception)
            self.assertIn(f"Could not prepare destination directory {output / 'b'}", message)
            self.assertIn("'b__example.txt'", message)
            self.assertIn("synthetic folder denial", message)
            self.assertIn("Files fully copied before failure: 1", message)
            self.assertEqual((output / "a.txt").read_bytes(), entries["a.txt"])
            self.assertFalse((output / "b").exists())
            self.assertFalse((output / "c.txt").exists())
            self.assertEqual({p.name: p.read_bytes() for p in source.iterdir()}, entries)
