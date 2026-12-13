# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2026
"""Regression tests for organize_files.py."""

import shutil
import subprocess
import sys
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout
from io import StringIO
from pathlib import Path
from unittest.mock import patch

from organize_files import main, organize_files


class OrganizeFilesTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.source = self.root / "source"
        self.output = self.root / "output"
        self.source.mkdir()

    def tearDown(self):
        self.temp.cleanup()

    def test_restores_nested_path(self):
        (self.source / "Sources__Components__Button.kt").write_text("content", encoding="utf-8")
        result = organize_files(str(self.source), str(self.output))
        self.assertEqual(result["processed"], 1)
        self.assertEqual(
            (self.output / "Sources" / "Components" / "Button.kt").read_text(encoding="utf-8"),
            "content",
        )

    def test_only_double_underscores_create_directory_levels(self):
        flat = self.source / "run_01.txt"
        nested = self.source / "folder_name__sample_01.txt"
        flat.write_bytes(b"flat file")
        nested.write_bytes(b"nested file")

        result = organize_files(str(self.source), str(self.output))

        self.assertEqual(result["processed"], 2)
        self.assertEqual(result["skipped"], 0)
        self.assertEqual(
            sorted(p.relative_to(self.output).as_posix() for p in self.output.rglob("*")),
            ["folder_name", "folder_name/sample_01.txt", "run_01.txt"],
        )
        self.assertEqual((self.output / flat.name).read_bytes(), flat.read_bytes())
        self.assertEqual(
            (self.output / "folder_name" / "sample_01.txt").read_bytes(), nested.read_bytes()
        )

    def test_cli_preserves_bytes_and_source_with_unicode_path(self):
        source_file = self.source / "Próba danych__zestaw.bin"
        payload = b"\x00\xffneutral\r\n"
        source_file.write_bytes(payload)
        destination = self.root / "output folder"
        script = Path(__file__).resolve().parents[1] / "organize_files.py"

        result = subprocess.run(
            [sys.executable, str(script), str(self.source), str(destination)],
            capture_output=True, text=True, timeout=10,
        )

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("Processed: 1; skipped: 0", result.stdout)
        self.assertEqual((destination / "Próba danych" / "zestaw.bin").read_bytes(), payload)
        self.assertEqual(source_file.read_bytes(), payload)

    def test_cli_names_both_files_when_copy_fails(self):
        source_file = self.source / "fixture__example.txt"
        source_file.write_bytes(b"fixture")
        target_file = self.output / "fixture" / "example.txt"
        stdout, stderr = StringIO(), StringIO()

        with (
            patch.object(sys, "argv", ["organize_files.py", str(self.source), str(self.output)]),
            patch("organize_files.shutil.copy2", side_effect=OSError("synthetic copy failure")) as copy,
            redirect_stdout(stdout),
            redirect_stderr(stderr),
        ):
            self.assertEqual(main(), 1)

        copy.assert_called_once_with(source_file, target_file)
        self.assertIn("Could not copy 'fixture__example.txt' to 'fixture/example.txt'", stderr.getvalue())
        self.assertIn("synthetic copy failure", stderr.getvalue())
        self.assertEqual(stdout.getvalue(), "")
        self.assertFalse(target_file.exists())
        self.assertEqual(source_file.read_bytes(), b"fixture")

    def test_cli_reports_completed_copies_when_a_later_copy_fails(self):
        first = self.source / "fixture__a.txt"
        second = self.source / "fixture__b.txt"
        first.write_bytes(b"first fixture")
        second.write_bytes(b"second fixture")
        ignored = self.source / ".fixture-ignore.txt"
        ignored.write_bytes(b"must remain in source")
        real_copy = shutil.copy2

        def copy_until_error(source, target):
            if source == second:
                raise OSError("synthetic copy failure")
            return real_copy(source, target)

        stdout, stderr = StringIO(), StringIO()
        with (
            patch.object(sys, "argv", ["organize_files.py", str(self.source), str(self.output)]),
            patch("organize_files.shutil.copy2", side_effect=copy_until_error),
            redirect_stdout(stdout),
            redirect_stderr(stderr),
        ):
            self.assertEqual(main(), 1)

        self.assertIn("Files fully copied before failure: 1", stderr.getvalue())
        self.assertEqual(stdout.getvalue(), "")
        self.assertEqual((self.output / "fixture" / "a.txt").read_bytes(), b"first fixture")
        self.assertFalse((self.output / "fixture" / "b.txt").exists())
        self.assertEqual(second.read_bytes(), b"second fixture")
        self.assertEqual(ignored.read_bytes(), b"must remain in source")
        self.assertFalse((self.output / ignored.name).exists())

    def test_cli_help_does_not_copy_files(self):
        source_file = self.source / "fake__message.txt"
        source_file.write_bytes(b"synthetic")
        script = Path(__file__).resolve().parents[1] / "organize_files.py"

        for option in ("-h", "--help"):
            with self.subTest(option=option):
                result = subprocess.run(
                    [sys.executable, str(script), option], cwd=self.source,
                    capture_output=True, text=True, timeout=10,
                )
                self.assertEqual(result.returncode, 0, result.stderr)
                self.assertEqual(result.stderr, "")
                self.assertIn("Usage: organize_files.py", result.stdout)
                self.assertIn("from the current working directory by default", result.stdout)
                self.assertIn("default output is ./organized in that directory", result.stdout)
                self.assertIn("even with an explicit source", result.stdout)
                self.assertNotIn("Processed:", result.stdout)
                self.assertFalse((self.source / "organized").exists())
                self.assertEqual(source_file.read_bytes(), b"synthetic")

        literal = self.source / "--help"
        literal.mkdir()
        (literal / "synthetic.txt").write_text("data", encoding="utf-8")
        result = subprocess.run(
            [sys.executable, str(script), "./--help", str(self.output)],
            cwd=self.source, capture_output=True, text=True, timeout=10,
        )
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual((self.output / "synthetic.txt").read_text(encoding="utf-8"), "data")

    def test_cli_end_of_options_treats_help_as_a_directory(self):
        script = Path(__file__).resolve().parents[1] / "organize_files.py"
        for name in ("-h", "--help"):
            with self.subTest(name=name):
                literal = self.source / name
                literal.mkdir()
                (literal / "group__fixture.txt").write_bytes(b"synthetic file")
                result = subprocess.run(
                    [sys.executable, str(script), "--", name, str(self.output / name)],
                    cwd=self.source, capture_output=True, text=True, timeout=10,
                )
                self.assertEqual(result.returncode, 0, result.stderr)
                self.assertIn("Processed: 1", result.stdout)
                self.assertEqual(
                    (self.output / name / "group" / "fixture.txt").read_bytes(),
                    b"synthetic file",
                )

    def test_cli_rejects_a_bare_end_of_options_before_copying(self):
        source_file = self.source / "fixture.txt"
        source_file.write_bytes(b"untouched")
        script = Path(__file__).resolve().parents[1] / "organize_files.py"
        result = subprocess.run(
            [sys.executable, str(script), "--"], cwd=self.source,
            capture_output=True, text=True, timeout=10,
        )
        self.assertEqual(result.returncode, 2)
        self.assertIn("Usage:", result.stderr)
        self.assertFalse((self.source / "organized").exists())
        self.assertEqual(source_file.read_bytes(), b"untouched")

    def test_cli_rejects_an_extra_argument_before_copying(self):
        source_file = self.source / "fixture.txt"
        source_file.write_bytes(b"untouched")
        script = Path(__file__).resolve().parents[1] / "organize_files.py"

        result = subprocess.run(
            [sys.executable, str(script), str(self.source), str(self.output), "extra"],
            capture_output=True, text=True, timeout=10,
        )

        self.assertEqual(result.returncode, 2)
        self.assertIn("Usage: organize_files.py", result.stderr)
        self.assertNotIn("Processed:", result.stdout)
        self.assertFalse(self.output.exists())
        self.assertEqual(source_file.read_bytes(), b"untouched")

    def test_cli_rejects_the_source_as_output_before_copying(self):
        source_file = self.source / "notatki__fixture.txt"
        source_file.write_bytes(b"synthetic fixture")
        script = Path(__file__).resolve().parents[1] / "organize_files.py"

        result = subprocess.run(
            [sys.executable, str(script), str(self.source), str(self.source) + "/."],
            capture_output=True, text=True, timeout=10,
        )

        self.assertEqual(result.returncode, 1)
        self.assertIn("Source and output directories must be different", result.stderr)
        self.assertEqual(list(self.source.iterdir()), [source_file])
        self.assertEqual(source_file.read_bytes(), b"synthetic fixture")

    def test_cli_distinguishes_a_missing_source_from_a_regular_file(self):
        missing = self.root / "missing"
        regular = self.root / "input.txt"
        regular.write_bytes(b"synthetic input")
        script = Path(__file__).resolve().parents[1] / "organize_files.py"

        for source, message in (
            (missing, "Source directory does not exist:"),
            (regular, "Source path is not a directory:"),
        ):
            with self.subTest(source=source.name):
                result = subprocess.run(
                    [sys.executable, str(script), str(source), str(self.output)],
                    capture_output=True, text=True, timeout=10,
                )
                self.assertEqual(result.returncode, 1)
                self.assertIn(message, result.stderr)
                self.assertFalse(self.output.exists())

        self.assertEqual(regular.read_bytes(), b"synthetic input")

    def test_cli_rejects_regular_file_as_output_directory(self):
        source_file = self.source / "fixture.txt"
        source_file.write_bytes(b"source")
        self.output.write_bytes(b"existing target")
        script = Path(__file__).resolve().parents[1] / "organize_files.py"

        result = subprocess.run(
            [sys.executable, str(script), str(self.source), str(self.output)],
            capture_output=True, text=True, timeout=10,
        )

        self.assertEqual(result.returncode, 1, result.stderr)
        self.assertIn("Output path is not a directory:", result.stderr)
        self.assertNotIn("Processed:", result.stdout)
        self.assertEqual(self.output.read_bytes(), b"existing target")
        self.assertEqual(source_file.read_bytes(), b"source")
        self.assertEqual(set(self.root.iterdir()), {self.source, self.output})

    def test_cli_names_output_directory_when_preparation_fails(self):
        source_file = self.source / "fixture.txt"
        source_file.write_bytes(b"synthetic input")
        stdout, stderr = StringIO(), StringIO()
        actual_mkdir = Path.mkdir

        def mkdir_until_error(path, *args, **kwargs):
            if path == self.output:
                raise OSError("synthetic directory setup failure")
            return actual_mkdir(path, *args, **kwargs)

        with (
            patch.object(sys, "argv", ["organize_files.py", str(self.source), str(self.output)]),
            patch.object(Path, "mkdir", mkdir_until_error),
            redirect_stdout(stdout),
            redirect_stderr(stderr),
        ):
            self.assertEqual(main(), 1)

        self.assertIn(f"Could not prepare output directory {self.output}", stderr.getvalue())
        self.assertIn("synthetic directory setup failure", stderr.getvalue())
        self.assertEqual(stdout.getvalue(), "")
        self.assertFalse(self.output.exists())
        self.assertEqual(source_file.read_bytes(), b"synthetic input")

    def test_cli_explains_a_file_blocking_nested_destination(self):
        self.output.mkdir()
        blocker = self.output / "folder"
        blocker.write_bytes(b"existing file")
        (self.source / "earlier.txt").write_bytes(b"completed copy")
        source_file = self.source / "folder__child__fixture.txt"
        source_file.write_bytes(b"source")
        script = Path(__file__).resolve().parents[1] / "organize_files.py"

        result = subprocess.run(
            [sys.executable, str(script), str(self.source), str(self.output)],
            capture_output=True, text=True, timeout=10,
        )

        self.assertEqual(result.returncode, 1, result.stderr)
        self.assertIn("A file blocks creation of the destination directory:", result.stderr)
        self.assertIn(str(self.output / "folder" / "child"), result.stderr)
        self.assertIn("Source file: 'folder__child__fixture.txt'", result.stderr)
        self.assertIn("Files fully copied before failure: 1.", result.stderr)
        self.assertNotIn("Processed:", result.stdout)
        self.assertEqual(blocker.read_bytes(), b"existing file")
        self.assertEqual(source_file.read_bytes(), b"source")
        earlier_copy = self.output / "earlier.txt"
        self.assertEqual(earlier_copy.read_bytes(), b"completed copy")
        self.assertEqual(set(self.output.iterdir()), {blocker, earlier_copy})

    def test_cli_refuses_existing_destination_and_keeps_both_files(self):
        source_file = self.source / "fixture.txt"
        source_file.write_bytes(b"source")
        self.output.mkdir()
        target_file = self.output / "fixture.txt"
        target_file.write_bytes(b"destination")
        script = Path(__file__).resolve().parents[1] / "organize_files.py"

        result = subprocess.run(
            [sys.executable, str(script), str(self.source), str(self.output)],
            capture_output=True, text=True, timeout=10,
        )

        self.assertEqual(result.returncode, 1)
        self.assertIn("Refusing to overwrite existing file", result.stderr)
        self.assertNotIn("Processed:", result.stdout)
        self.assertEqual(source_file.read_bytes(), b"source")
        self.assertEqual(target_file.read_bytes(), b"destination")

    def test_cli_keeps_partial_output_and_retries_into_a_new_directory(self):
        earlier = self.source / "01__pierwszy.txt"
        later = self.source / "02__drugi.txt"
        earlier.write_bytes(b"first\r\n")
        later.write_bytes(b"second\n")
        existing = self.output / "02" / "drugi.txt"
        existing.parent.mkdir(parents=True)
        existing.write_bytes(b"do not replace")
        script = Path(__file__).resolve().parents[1] / "organize_files.py"

        first_try = subprocess.run(
            [sys.executable, str(script), str(self.source), str(self.output)],
            capture_output=True, text=True, timeout=10,
        )
        self.assertEqual(first_try.returncode, 1)
        self.assertIn("Refusing to overwrite existing file", first_try.stderr)
        self.assertIn("Files fully copied before failure: 1.", first_try.stderr)
        partial = self.output / "01" / "pierwszy.txt"
        self.assertTrue(partial.is_file(), "the earlier copy must remain after the later collision")
        self.assertEqual(partial.read_bytes(), b"first\r\n")
        self.assertEqual(existing.read_bytes(), b"do not replace")

        fresh = self.root / "retry-output"
        second_try = subprocess.run(
            [sys.executable, str(script), str(self.source), str(fresh)],
            capture_output=True, text=True, timeout=10,
        )
        self.assertEqual(second_try.returncode, 0, second_try.stderr)
        self.assertEqual((fresh / "01" / "pierwszy.txt").read_bytes(), earlier.read_bytes())
        self.assertEqual((fresh / "02" / "drugi.txt").read_bytes(), later.read_bytes())
        self.assertEqual(existing.read_bytes(), b"do not replace")

    def test_rejects_parent_traversal(self):
        (self.source / "safe__..__outside.txt").write_text("must not escape", encoding="utf-8")
        with self.assertRaises(ValueError):
            organize_files(str(self.source), str(self.output))
        self.assertFalse((self.root / "outside.txt").exists())

    def test_rejects_separator_embedded_in_segment(self):
        (self.source / "safe__..\\outside.txt").write_text("must not escape", encoding="utf-8")
        with self.assertRaises(ValueError):
            organize_files(str(self.source), str(self.output))

    def test_does_not_overwrite_existing_file(self):
        (self.source / "file.txt").write_text("new", encoding="utf-8")
        self.output.mkdir()
        (self.output / "file.txt").write_text("existing", encoding="utf-8")
        with self.assertRaises(FileExistsError):
            organize_files(str(self.source), str(self.output))
        self.assertEqual((self.output / "file.txt").read_text(encoding="utf-8"), "existing")

    def test_skips_symlinks(self):
        target = self.root / "external.txt"
        target.write_text("external", encoding="utf-8")
        try:
            (self.source / "linked.txt").symlink_to(target)
        except (OSError, NotImplementedError):
            self.skipTest("Symlinks are unavailable on this platform")
        result = organize_files(str(self.source), str(self.output))
        self.assertEqual(result["processed"], 0)
        self.assertEqual(result["skipped"], 1)

    def test_counts_only_top_level_inputs_when_source_contains_a_directory(self):
        nested = self.source / "already organized"
        nested.mkdir()
        (nested / "untouched.txt").write_bytes(b"nested fixture")
        (self.source / "group__copied.txt").write_bytes(b"top-level fixture")
        (self.source / ".note").write_bytes(b"hidden fixture")

        result = organize_files(str(self.source), str(self.output))

        self.assertEqual(
            result, {"processed": 1, "skipped": 2, "output": str(self.output)}
        )
        self.assertEqual(
            sorted(p.relative_to(self.output).as_posix() for p in self.output.rglob("*")),
            ["group", "group/copied.txt"],
        )
        self.assertEqual((self.output / "group" / "copied.txt").read_bytes(), b"top-level fixture")
        self.assertEqual((nested / "untouched.txt").read_bytes(), b"nested fixture")

    def test_skips_hidden_and_manifest_files(self):
        (self.source / ".hidden").write_text("hidden", encoding="utf-8")
        (self.source / "_DIRECTORY_STRUCTURE.txt").write_text("manifest", encoding="utf-8")
        result = organize_files(str(self.source), str(self.output))
        self.assertEqual(result["processed"], 0)
        self.assertEqual(result["skipped"], 2)


if __name__ == "__main__":
    unittest.main()
