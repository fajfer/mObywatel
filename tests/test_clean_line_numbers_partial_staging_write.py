# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
"""A failed write past the first byte must not leave a partial staging file."""

import os
import tempfile
import unittest
from contextlib import contextmanager
from pathlib import Path
from unittest.mock import patch

from clean_line_numbers import process_file


class PartialStagingWriteTests(unittest.TestCase):
    def test_partial_staging_write_is_discarded_and_original_is_preserved(self):
        original = b"1  alpha\r\n2  beta\r\n3  gamma\r\n4  delta\r\n5  epsilon\r\n"
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            source = root / "fixture.txt"
            backup = root / "fixture.txt.bak"
            source.write_bytes(original)
            real_fdopen = os.fdopen

            class PartialWriter:
                def __init__(self, stream):
                    self.stream = stream

                def write(self, text):
                    self.stream.write(text[:3])
                    self.stream.flush()
                    self_length = os.fstat(self.stream.fileno()).st_size
                    if self_length != 3:
                        raise AssertionError("the fixture did not write a partial record")
                    raise OSError("synthetic partial staging write")

            @contextmanager
            def failing_stream(fd, *args, **kwargs):
                with real_fdopen(fd, *args, **kwargs) as stream:
                    yield PartialWriter(stream)

            with patch("clean_line_numbers.os.fdopen", new=failing_stream):
                with patch("clean_line_numbers.os.replace") as replace:
                    changed, message = process_file(source, dry_run=False)

            self.assertFalse(changed)
            self.assertIn("synthetic partial staging write", message)
            replace.assert_not_called()
            self.assertEqual(source.read_bytes(), original)
            self.assertEqual(backup.read_bytes(), original)
            self.assertEqual(set(root.iterdir()), {source, backup})
