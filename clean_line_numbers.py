#!/usr/bin/env python3
# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2025-2026 Damian Fajfer <damian@fajfer.org>
"""Safely remove sequential line-number prefixes from text files.

The default mode is a read-only preview. Use --write to apply changes.
Changed files receive a sibling .bak copy before replacement.
"""

from __future__ import annotations

import argparse
import os
import re
import shutil
import sys
import tempfile
from io import StringIO
from pathlib import Path

UTF8_BOM = "\ufeff"
SKIPPED_NUL = "Skipped input containing a NUL byte"

SKIP_DIRS = {".git", "__pycache__", "node_modules", ".venv", "venv", "build", "dist"}
BINARY_EXTENSIONS = {
    ".png", ".jpg", ".jpeg", ".gif", ".bmp", ".ico", ".svg", ".pdf",
    ".zip", ".tar", ".gz", ".bz2", ".xz", ".exe", ".dll", ".so",
    ".dylib", ".a", ".mp3", ".mp4", ".avi", ".mov", ".wav",
    ".ttf", ".otf", ".woff", ".woff2", ".eot", ".class", ".jar",
    ".war", ".ear", ".pyc", ".pyo", ".pyd",
}
PREFIX_RE = re.compile(r"^(\d+)([ \t]+)(.*)$")


def is_text_file(file_path: Path) -> bool:
    """Return whether a file is UTF-8 text and not a known binary or symlink."""
    if file_path.suffix.lower() in BINARY_EXTENSIONS or file_path.name.lower().endswith(".bak") or file_path.is_symlink() or not file_path.is_file():
        return False
    try:
        with file_path.open("r", encoding="utf-8") as stream:
            stream.read(1024)
        return True
    except (UnicodeDecodeError, PermissionError, OSError):
        return False


def _numbered_prefixes(content: str) -> tuple[list[str], list[int | None], int] | None:
    """Return lines, number-end offsets and gutter width for strict 1..N numbering."""
    # Read the same physical line boundaries as a text file opened with
    # newline="". Other Unicode separators can be ordinary line content.
    # A leading UTF-8 signature is not part of the numeric gutter.
    lines: list[str] = []
    number_ends: list[int | None] = []
    prefix_width: int | None = None
    with StringIO(content.removeprefix(UTF8_BOM), newline="") as stream:
        for expected, line in enumerate(stream, start=1):
            lines.append(line)
            body = line.rstrip("\r\n")
            match = PREFIX_RE.match(body)
            if match:
                number, separator, text = match.groups()
                try:
                    matches_expected = int(number) == expected
                except ValueError:
                    # Excessively long decimal strings are not line-number prefixes.
                    return None
                if not matches_expected or len(separator) < 2:
                    return None
                # A whitespace-only numbered row cannot tell us the gutter width.
                if text:
                    width = len(separator)
                    prefix_width = width if prefix_width is None else min(prefix_width, width)
                number_ends.append(match.end(1))
                continue
            if body == str(expected):
                number_ends.append(None)
                continue
            return None

    # Blank numbered lines have no separator. At least one nonblank line is
    # required to infer the gutter; the five-line minimum above limits false positives.
    if len(lines) < 5 or prefix_width is None:
        return None
    return lines, number_ends, prefix_width


def has_line_numbers(content: str) -> bool:
    """Detect a complete, sequential numbered listing (minimum five lines)."""
    return _numbered_prefixes(content) is not None


def remove_line_numbers(content: str) -> str:
    """Remove only a verified sequential line-number field; preserve all other text."""
    detected = _numbered_prefixes(content)
    if detected is None:
        return content
    lines, number_ends, prefix_width = detected
    output: list[str] = []
    for original, number_end in zip(lines, number_ends, strict=True):
        body = original.rstrip("\r\n")
        ending = original[len(body):]
        text = body[number_end + prefix_width:] if number_end is not None else ""
        output.append(text + ending)
    prefix = UTF8_BOM if content.startswith(UTF8_BOM) else ""
    return prefix + "".join(output)


def process_file(file_path: Path, dry_run: bool = True) -> tuple[bool, str]:
    """Preview or safely clean one file, preserving a backup before any write."""
    try:
        if file_path.name.lower().endswith(".bak"):
            return False, "Refusing to process a backup file"
        if file_path.suffix.lower() in BINARY_EXTENSIONS:
            return False, f"Skipping excluded extension: {file_path.suffix}"
        if file_path.is_symlink() or not file_path.is_file():
            return False, "Refusing to process non-regular file or symlink"
        with file_path.open("r", encoding="utf-8", newline="") as source_text:
            original = source_text.read()
        if "\x00" in original:
            return False, SKIPPED_NUL
        cleaned = remove_line_numbers(original)
        if cleaned == original:
            return False, "No strict sequential line numbering detected"
        if dry_run:
            return True, "Would clean (preview only)"

        backup = file_path.with_name(file_path.name + ".bak")
        if backup.exists() or backup.is_symlink():
            return False, f"Backup already exists; refusing to overwrite: {backup.name}"

        # Preserve the original before replacing it. Exclusive creation prevents
        # accidentally overwriting a backup made by an earlier run.
        with file_path.open("rb") as source, backup.open("xb") as destination:
            shutil.copyfileobj(source, destination)
        shutil.copystat(file_path, backup, follow_symlinks=False)

        fd, temporary_name = tempfile.mkstemp(prefix=f".{file_path.name}.", dir=file_path.parent)
        try:
            # Keep ownership of the descriptor even if fdopen fails.
            try:
                with os.fdopen(fd, "w", encoding="utf-8", newline="", closefd=False) as stream:
                    stream.write(cleaned)
            finally:
                os.close(fd)
            shutil.copystat(file_path, temporary_name, follow_symlinks=False)
            os.replace(temporary_name, file_path)
        except Exception:
            try:
                os.unlink(temporary_name)
            except OSError:
                pass
            raise
        return True, f"Cleaned; original preserved as {backup.name}"
    except (OSError, UnicodeError) as error:
        return False, f"Error: {error}"


def rename_html_files(repo_path: Path, dry_run: bool = True) -> list[tuple[Path, Path]]:
    """Preview or rename *.ext.html files, refusing collisions and skipping non-regular files."""
    renamed: list[tuple[Path, Path]] = []
    for root, dirs, files in os.walk(repo_path, followlinks=False):
        dirs[:] = sorted(name for name in dirs if name not in SKIP_DIRS)
        # Plan from the original filenames so preview and write agree even if
        # applying one rename frees another candidate's destination.
        planned = []
        for name in sorted(files):
            old_path = Path(root) / name
            if old_path.is_symlink() or not name.endswith(".html") or "." not in name[:-5]:
                continue
            if not old_path.is_file():
                continue
            new_path = old_path.with_name(name[:-5])
            if new_path.exists() or new_path.is_symlink():
                continue
            planned.append((old_path, new_path))
        for old_path, new_path in planned:
            if not dry_run:
                if new_path.exists() or new_path.is_symlink():
                    continue
                old_path.rename(new_path)
            renamed.append((old_path, new_path))
    return renamed


def main() -> int:
    parser = argparse.ArgumentParser(
        description=__doc__,
        epilog="Both preview and write scan the script's directory, not the current working directory.",
        allow_abbrev=False,
    )
    parser.add_argument("--write", action="store_true", help="apply changes (default is preview only)")
    parser.add_argument("--rename", action="store_true", help="also rename *.ext.html files")
    args = parser.parse_args()
    dry_run = not args.write
    repo_path = Path(__file__).resolve().parent
    print(f"Processing repository: {repo_path}")
    print("PREVIEW ONLY — no files will be modified" if dry_run else "WRITE MODE — backups will be created")

    if args.rename:
        try:
            renames = rename_html_files(repo_path, dry_run=dry_run)
        except OSError as error:
            print(f"Error: rename pass stopped: {error}", file=sys.stderr)
            if not dry_run:
                print("Earlier renames may already have completed; numbered content was not processed.",
                      file=sys.stderr)
            return 1
        for old, new in renames:
            print(f"{old.relative_to(repo_path)} -> {new.relative_to(repo_path)}")
        rename_status = "candidates" if dry_run else "renamed"
        print(f"Rename summary: {rename_status}={len(renames)}")

    processed = cleaned = errors = 0
    for root, dirs, files in os.walk(repo_path, followlinks=False):
        dirs[:] = sorted(name for name in dirs if name not in SKIP_DIRS)
        for name in sorted(files):
            path = Path(root) / name
            if name == Path(__file__).name or not is_text_file(path):
                continue
            processed += 1
            success, message = process_file(path, dry_run=dry_run)
            if success:
                cleaned += 1
                print(f"{path.relative_to(repo_path)}: {message}")
            elif message == SKIPPED_NUL:
                print(f"{path.relative_to(repo_path)}: {message}")
            elif message.startswith("Error:") or message.startswith("Backup already exists"):
                errors += 1
                print(f"{path.relative_to(repo_path)}: {message}")

    print(f"Summary: scanned={processed}, candidates={cleaned}, errors={errors}")
    return 1 if errors else 0


if __name__ == "__main__":
    raise SystemExit(main())
