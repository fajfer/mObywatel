# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

"""Do not partly rewrite a joined listing whose line numbers restart."""

import unittest

from clean_line_numbers import has_line_numbers, remove_line_numbers


class CleanupRestartedSequenceTests(unittest.TestCase):
    def test_second_block_restarting_at_one_leaves_both_blocks_untouched(self):
        first = "".join(f"{i:02d}  page-one-{i}\n" for i in range(1, 6))
        second = "".join(f"{i:02d}  page-two-{i}\n" for i in range(1, 6))
        joined = first + second

        self.assertTrue(has_line_numbers(first))
        self.assertTrue(has_line_numbers(second))
        self.assertFalse(has_line_numbers(joined))
        self.assertEqual(remove_line_numbers(joined), joined)
