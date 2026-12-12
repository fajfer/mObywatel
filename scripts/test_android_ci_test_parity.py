# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
import collections
import tempfile
import unittest
from pathlib import Path
from android_ci_test_parity import adb_results, gradle_results, compare


class TestParity(unittest.TestCase):
    def test_equal_identity_and_status(self):
        with tempfile.TemporaryDirectory() as root:
            Path(root, "TEST-X.xml").write_text(
                '<testsuite><testcase classname="X" name="a"/>'
                '<testcase classname="X" name="b"><skipped/></testcase></testsuite>')
            raw = ("INSTRUMENTATION_STATUS: class=X\nINSTRUMENTATION_STATUS: test=a\n"
                   "INSTRUMENTATION_STATUS_CODE: 0\nINSTRUMENTATION_STATUS: class=X\n"
                   "INSTRUMENTATION_STATUS: test=b\nINSTRUMENTATION_STATUS_CODE: -3\n"
                   "INSTRUMENTATION_CODE: -1\n")
            compare(gradle_results(root), adb_results(raw))

    def test_same_count_different_identity_rejected(self):
        with self.assertRaises(ValueError):
            compare(collections.Counter({("X", "a", "pass"): 1}),
                    collections.Counter({("X", "b", "pass"): 1}))

    def test_matching_failures_do_not_pass(self):
        failures = collections.Counter({("X", "a", "fail"): 1})
        with self.assertRaises(ValueError):
            compare(failures, failures)

    def test_incomplete_adb_rejected(self):
        with self.assertRaises(ValueError):
            adb_results("INSTRUMENTATION_STATUS_CODE: 1\n")

    def test_empty_gradle_rejected(self):
        with tempfile.TemporaryDirectory() as root:
            with self.assertRaises(ValueError):
                gradle_results(root)


if __name__ == "__main__":
    unittest.main()
