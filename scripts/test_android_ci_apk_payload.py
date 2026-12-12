# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
import tempfile
import unittest
import warnings
import zipfile
from pathlib import Path
from android_ci_apk_payload import payload


class ApkPayloadTest(unittest.TestCase):
    def make_apk(self, root, name, entries):
        path = Path(root) / name
        with zipfile.ZipFile(path, "w") as archive:
            for entry, content in entries:
                archive.writestr(entry, content)
        return path

    def test_signature_metadata_may_change_but_payload_must_not(self):
        with tempfile.TemporaryDirectory() as root:
            a = self.make_apk(root, "a.apk", [("classes.dex", b"dex"), ("META-INF/OLD.RSA", b"old")])
            b = self.make_apk(root, "b.apk", [("classes.dex", b"dex"), ("META-INF/NEW.RSA", b"new")])
            self.assertEqual(payload(a), payload(b))

    def test_modified_entry_rejected(self):
        with tempfile.TemporaryDirectory() as root:
            a = self.make_apk(root, "a.apk", [("classes.dex", b"one")])
            b = self.make_apk(root, "b.apk", [("classes.dex", b"two")])
            self.assertNotEqual(payload(a), payload(b))

    def test_duplicate_entry_rejected(self):
        with tempfile.TemporaryDirectory() as root:
            with warnings.catch_warnings():
                warnings.simplefilter("ignore", UserWarning)
                a = self.make_apk(root, "a.apk", [("classes.dex", b"one"), ("classes.dex", b"two")])
            with self.assertRaises(ValueError):
                payload(a)


if __name__ == "__main__":
    unittest.main()
