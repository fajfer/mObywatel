# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026
"""Regression tests for conservative line-number cleanup."""

import sys
import tempfile
from contextlib import redirect_stdout
from io import StringIO
import unittest
from pathlib import Path
from unittest.mock import patch

from clean_line_numbers import (
    main, has_line_numbers, is_text_file, process_file, remove_line_numbers, rename_html_files,
)


def numbered(*lines):
    return "".join(f"{i}    {line}\n" for i, line in enumerate(lines, 1))


class CleanLineNumbersTests(unittest.TestCase):
    def test_removes_only_sequential_prefix_and_preserves_indentation(self):
        source = numbered("def f():", "    return 1", "", "class C:", "    pass")
        expected = "def f():\n    return 1\n\nclass C:\n    pass\n"
        self.assertTrue(has_line_numbers(source))
        self.assertEqual(remove_line_numbers(source), expected)

    def test_handles_multi_digit_prefixes_and_indented_lines(self):
        lines = ["fun f():"] + ["    value = 1"] * 8 + ["    return value", "class C:", "    pass"]
        source = "".join(f"{i}   {line}\n" for i, line in enumerate(lines, 1))
        expected = "\n".join(lines) + "\n"
        self.assertTrue(has_line_numbers(source))
        self.assertEqual(remove_line_numbers(source), expected)

    def test_does_not_strip_regular_numeric_source(self):
        source = "1 + 2\n2 + 3\n3 + 4\n4 + 5\n5 + 6\n"
        self.assertFalse(has_line_numbers(source))
        self.assertEqual(remove_line_numbers(source), source)

    def test_very_long_numeric_prefix_is_not_a_numbered_listing(self):
        source = "9" * 5000 + "  a\n2  b\n3  c\n4  d\n5  e\n"
        self.assertFalse(has_line_numbers(source))
        self.assertEqual(remove_line_numbers(source), source)
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "sample.txt"
            path.write_text(source, encoding="utf-8")
            self.assertFalse(process_file(path, dry_run=False)[0])
            self.assertEqual(path.read_text(encoding="utf-8"), source)
            self.assertFalse(path.with_name("sample.txt.bak").exists())

    def test_rejects_inconsistent_or_missing_sequence(self):
        source = "1    a\n2    b\n4    c\n5    d\n6    e\n"
        self.assertFalse(has_line_numbers(source))
        self.assertEqual(remove_line_numbers(source), source)

    def test_preserves_trailing_whitespace_and_blank_lines(self):
        source = numbered("alpha  ", "", "", "beta\t", "gamma")
        cleaned = remove_line_numbers(source)
        self.assertEqual(cleaned, "alpha  \n\n\nbeta\t\ngamma\n")

    def test_whitespace_only_rows_do_not_make_a_file_a_cleanup_candidate(self):
        original = "1    \n2  \n3\t\t\n4    \n5    \n"
        self.assertFalse(has_line_numbers(original))
        self.assertEqual(remove_line_numbers(original), original)
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "example.txt"
            path.write_bytes(original.encode("utf-8"))
            self.assertFalse(process_file(path, dry_run=False)[0])
            self.assertEqual(path.read_bytes(), original.encode("utf-8"))
            self.assertFalse(path.with_suffix(".txt.bak").exists())

    def test_short_padding_on_blank_line_does_not_change_gutter_width(self):
        source = "1    alpha\n2      beta\n3  \n4    delta\n5    epsilon\n"
        self.assertTrue(has_line_numbers(source))
        self.assertEqual(remove_line_numbers(source), "alpha\n  beta\n\ndelta\nepsilon\n")

    def test_preserves_crlf_line_endings(self):
        source = "1    alpha\r\n2    beta\r\n3    gamma\r\n4    delta\r\n5    epsilon\r\n"
        self.assertEqual(
            remove_line_numbers(source),
            "alpha\r\nbeta\r\ngamma\r\ndelta\r\nepsilon\r\n",
        )

    def test_preserves_unicode_separators_inside_numbered_content(self):
        source = "1    alfa\u2028beta\r\n2    gamma\u0085delta\r3    epsilon\n4    zeta\r\n5    eta"
        expected = "alfa\u2028beta\r\ngamma\u0085delta\repsilon\nzeta\r\neta"
        self.assertTrue(has_line_numbers(source))
        self.assertEqual(remove_line_numbers(source), expected)

    def test_preview_and_write_preserve_utf8_signature_and_backup(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "sample.txt"
            backup = path.with_suffix(".txt.bak")
            original = "\ufeff1    zażółć\r\n2    b\r\n3    c\r\n4    d\r\n5    e"
            expected = "\ufeffzażółć\r\nb\r\nc\r\nd\r\ne"
            path.write_bytes(original.encode("utf-8"))

            self.assertTrue(process_file(path)[0])
            self.assertEqual(path.read_bytes(), original.encode("utf-8"))
            self.assertFalse(backup.exists())
            self.assertTrue(process_file(path, dry_run=False)[0])
            self.assertEqual(path.read_bytes(), expected.encode("utf-8"))
            self.assertEqual(backup.read_bytes(), original.encode("utf-8"))

    def test_utf8_signature_does_not_make_unnumbered_text_a_candidate(self):
        original = "\ufeffalpha\nbeta\ngamma\ndelta\nepsilon\n"
        self.assertFalse(has_line_numbers(original))
        self.assertEqual(remove_line_numbers(original), original)

    def test_skips_backup_files_during_repository_scan(self):
        with tempfile.TemporaryDirectory() as directory:
            backup = Path(directory) / "source.txt.bak"
            backup.write_text(numbered("a", "b", "c", "d", "e"), encoding="utf-8")
            self.assertFalse(is_text_file(backup))

    def test_stops_reading_at_first_unnumbered_line(self):
        def rows():
            yield "ordinary fixture header\n"
            self.fail("continued scanning after a definite mismatch")

        with patch("clean_line_numbers.StringIO") as stream_type:
            stream_type.return_value.__enter__.return_value = rows()
            self.assertFalse(has_line_numbers("ordinary fixture header\n"))

    def test_requires_at_least_five_lines(self):
        source = numbered("a", "b", "c", "d")
        self.assertFalse(has_line_numbers(source))

    def test_preview_analyzes_numbered_content_only_once(self):
        from clean_line_numbers import _numbered_prefixes

        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "source.txt"
            source = numbered("a", "b", "c", "d", "e")
            path.write_text(source, encoding="utf-8")
            with patch("clean_line_numbers._numbered_prefixes",
                       wraps=_numbered_prefixes) as detect:
                changed, message = process_file(path)
            self.assertTrue(changed)
            self.assertIn("preview", message)
            detect.assert_called_once_with(source)
            self.assertEqual(path.read_text(encoding="utf-8"), source)

    def test_cleanup_reuses_one_prefix_match_per_line(self):
        from clean_line_numbers import PREFIX_RE

        original = "1    alfa\r\n2      beta\r\n3\r\n4    gamma\r\n5    delta"
        with patch("clean_line_numbers.PREFIX_RE", wraps=PREFIX_RE) as prefix:
            self.assertEqual(remove_line_numbers(original), "alfa\r\n  beta\r\n\r\ngamma\r\ndelta")
        self.assertEqual(prefix.match.call_count, 5)

    def test_preview_does_not_modify_file(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "source.txt"
            source = numbered("a", "b", "c", "d", "e")
            path.write_text(source, encoding="utf-8")
            changed, message = process_file(path)
            self.assertTrue(changed)
            self.assertIn("preview", message)
            self.assertEqual(path.read_text(encoding="utf-8"), source)
            self.assertFalse(path.with_name("source.txt.bak").exists())

    def test_write_creates_backup_before_replacement(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "source.txt"
            source = numbered("a", "b", "c", "d", "e")
            path.write_text(source, encoding="utf-8")
            changed, _ = process_file(path, dry_run=False)
            self.assertTrue(changed)
            self.assertEqual(path.with_name("source.txt.bak").read_text(encoding="utf-8"), source)
            self.assertEqual(path.read_text(encoding="utf-8"), "a\nb\nc\nd\ne\n")

    def test_refuses_to_overwrite_existing_backup(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "source.txt"
            path.write_text(numbered("a", "b", "c", "d", "e"), encoding="utf-8")
            backup = path.with_name("source.txt.bak")
            backup.write_text("existing backup", encoding="utf-8")
            changed, message = process_file(path, dry_run=False)
            self.assertFalse(changed)
            self.assertIn("Backup already exists", message)
            self.assertEqual(backup.read_text(encoding="utf-8"), "existing backup")

    def test_preview_reports_candidates_in_stable_path_order(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory).resolve()
            listing = numbered("a", "b", "c", "d", "e")
            fixtures = ["z.txt", "a.txt", "z-sub/input.txt", "a-sub/input.txt"]
            for name in fixtures:
                path = root / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(listing, encoding="utf-8")

            def unsorted_walk(start, followlinks):
                self.assertEqual(start, root)
                self.assertFalse(followlinks)
                folders = ["z-sub", "a-sub"]
                yield root, folders, ["z.txt", "a.txt"]
                for folder in folders:
                    yield root / folder, [], ["input.txt"]

            report = StringIO()
            with (
                patch("clean_line_numbers.__file__", str(root / "clean_line_numbers.py")),
                patch.object(sys, "argv", ["clean_line_numbers.py"]),
                patch("clean_line_numbers.os.walk", unsorted_walk),
                redirect_stdout(report),
            ):
                self.assertEqual(main(), 0)

            candidates = [
                line.split(": ", 1)[0].replace("\\", "/")
                for line in report.getvalue().splitlines()
                if ": Would clean" in line
            ]
            self.assertEqual(candidates, ["a.txt", "z.txt", "a-sub/input.txt", "z-sub/input.txt"])
            for name in fixtures:
                self.assertEqual((root / name).read_text(encoding="utf-8"), listing)

    def test_rename_preview_and_write_use_stable_path_order(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            names = ["z.txt.html", "a.txt.html", "z-sub/q.txt.html", "a-sub/q.txt.html"]
            for name in names:
                path = root / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(name.encode("ascii"))

            def unsorted_walk(start, followlinks):
                self.assertEqual(start, root)
                self.assertFalse(followlinks)
                folders = ["z-sub", "a-sub"]
                yield root, folders, ["z.txt.html", "a.txt.html"]
                for folder in folders:
                    yield root / folder, [], ["q.txt.html"]

            expected = ["a.txt.html", "z.txt.html", "a-sub/q.txt.html", "z-sub/q.txt.html"]
            with patch("clean_line_numbers.os.walk", unsorted_walk):
                preview = rename_html_files(root)
                self.assertEqual([old.relative_to(root).as_posix() for old, _ in preview], expected)
                self.assertTrue(all((root / name).is_file() for name in names))
                written = rename_html_files(root, dry_run=False)
            self.assertEqual(written, preview)
            for original, target in written:
                self.assertFalse(original.exists())
                self.assertEqual(target.read_bytes(), original.relative_to(root).as_posix().encode("ascii"))

    def test_failed_replace_preserves_original_and_backup_without_temp_file(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            path = root / "example.txt"
            backup = root / "example.txt.bak"
            original = numbered("a", "b", "c", "d", "e").encode("utf-8")
            path.write_bytes(original)

            def fail_replace(temporary, destination):
                self.assertEqual(destination, path)
                self.assertEqual(Path(temporary).read_bytes(), b"a\nb\nc\nd\ne\n")
                self.assertEqual(backup.read_bytes(), original)
                raise OSError("synthetic replacement failure")

            with patch("clean_line_numbers.os.replace", side_effect=fail_replace) as replace:
                changed, message = process_file(path, dry_run=False)

            replace.assert_called_once()
            self.assertFalse(changed)
            self.assertIn("synthetic replacement failure", message)
            self.assertEqual(path.read_bytes(), original)
            self.assertEqual(backup.read_bytes(), original)
            self.assertCountEqual(root.iterdir(), [path, backup])


if __name__ == "__main__":
    unittest.main()
