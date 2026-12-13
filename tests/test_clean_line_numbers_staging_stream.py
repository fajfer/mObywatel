# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
"""The cleanup utility owns its staging file until the replacement succeeds."""

import errno
import os
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from clean_line_numbers import process_file


class StagingStreamTests(unittest.TestCase):
    def test_failed_text_stream_open_closes_handle_and_keeps_both_copies(self):
        original = b"1  alpha\n2  beta\n3  gamma\n4  delta\n5  epsilon\n"
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            source = root / "fixture.txt"
            backup = root / "fixture.txt.bak"
            source.write_bytes(original)
            descriptors = []

            def fail_open(fd, *args, **kwargs):
                descriptors.append(fd)
                raise OSError("synthetic text stream open failure")

            try:
                with patch("clean_line_numbers.os.fdopen", side_effect=fail_open):
                    changed, message = process_file(source, dry_run=False)
                self.assertFalse(changed)
                self.assertIn("synthetic text stream open failure", message)
                self.assertEqual(len(descriptors), 1)
                with self.assertRaises(OSError) as closed:
                    os.fstat(descriptors[0])
                self.assertEqual(closed.exception.errno, errno.EBADF)
                self.assertEqual(source.read_bytes(), original)
                self.assertEqual(backup.read_bytes(), original)
                self.assertEqual(set(root.iterdir()), {source, backup})
            finally:
                # Prevent leaking the old implementation's descriptor in the test runner.
                for fd in descriptors:
                    try:
                        os.fstat(fd)
                    except OSError:
                        continue
                    os.close(fd)
