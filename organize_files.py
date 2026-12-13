#!/usr/bin/env python3
# SPDX-License-Identifier: EUPL-1.2
# SPDX-FileCopyrightText: 2025-2026 Damian Fajfer <damian@fajfer.org>
"""Restore directory structure from filenames containing '__' separators.

The organizer never writes outside the resolved output directory and refuses
to overwrite existing files. Files beginning with '_' or '.' are skipped.
"""

import shutil
import sys
from pathlib import Path


def _safe_relative_path(filename: str) -> Path:
    """Convert an encoded filename to a safe relative path."""
    if not filename or "\x00" in filename:
        raise ValueError(f"Unsafe encoded path: {filename!r}")

    parts = filename.split("__") if "__" in filename else [filename]
    if not parts or any(
        part in ("", ".", "..")
        or "/" in part
        or "\\" in part
        or ":" in part
        for part in parts
    ):
        raise ValueError(f"Unsafe encoded path: {filename!r}")

    relative = Path(*parts)
    if relative.is_absolute() or relative.drive:
        raise ValueError(f"Absolute paths are not allowed: {filename!r}")
    return relative


def organize_files(source_dir: str = ".", output_dir: str = "organized") -> dict:
    """Copy source files into output_dir, rejecting traversal and collisions."""
    if source_dir == "":
        raise ValueError("Source directory must not be empty.")
    if output_dir == "":
        raise ValueError("Output directory must not be empty.")
    source_path = Path(source_dir).resolve()
    output_path = Path(output_dir).resolve()

    if not source_path.exists():
        raise NotADirectoryError(f"Source directory does not exist: {source_path}")
    if not source_path.is_dir():
        raise NotADirectoryError(f"Source path is not a directory: {source_path}")

    if source_path == output_path:
        raise ValueError("Source and output directories must be different.")

    try:
        source_entries = sorted(source_path.iterdir())
    except OSError as exc:
        raise OSError(f"Could not list source directory {source_path}: {exc}") from exc

    if output_path.exists() and not output_path.is_dir():
        raise NotADirectoryError(f"Output path is not a directory: {output_path}")

    try:
        output_path.mkdir(parents=True, exist_ok=True)
    except OSError as exc:
        raise OSError(f"Could not prepare output directory {output_path}: {exc}") from exc
    processed = 0
    skipped = 0

    for source_file in source_entries:
        if source_file.name.startswith(("_", ".")):
            skipped += 1
            continue
        if source_file.is_symlink() or not source_file.is_file():
            skipped += 1
            continue

        try:
            relative_path = _safe_relative_path(source_file.name)
        except ValueError as exc:
            raise ValueError(f"{exc}. Files fully copied before failure: {processed}.") from exc
        target_path = (output_path / relative_path).resolve()

        try:
            target_path.relative_to(output_path)
        except ValueError as exc:
            raise ValueError(
                f"Refusing to write outside output directory: {source_file.name!r}"
            ) from exc

        try:
            target_path.parent.mkdir(parents=True, exist_ok=True)
        except (FileExistsError, NotADirectoryError) as exc:
            raise NotADirectoryError(
                f"A file blocks creation of the destination directory: {target_path.parent}"
                f". Source file: {source_file.name!r}."
                f" Files fully copied before failure: {processed}."
            ) from exc
        except OSError as exc:
            raise OSError(
                f"Could not prepare destination directory {target_path.parent}"
                f" for source file {source_file.name!r}: {exc}."
                f" Files fully copied before failure: {processed}."
            ) from exc
        if target_path.exists() or target_path.is_symlink():
            target_kind = "directory" if target_path.is_dir() else "file"
            raise FileExistsError(
                f"Refusing to overwrite existing {target_kind}: {target_path}"
                f". Files fully copied before failure: {processed}."
            )

        try:
            shutil.copy2(source_file, target_path)
        except OSError as exc:
            raise OSError(
                f"Could not copy {source_file.name!r} to {relative_path.as_posix()!r}: {exc}"
                f". Files fully copied before failure: {processed}."
            ) from exc
        processed += 1

    return {"processed": processed, "skipped": skipped, "output": str(output_path)}


def main() -> int:
    usage = "Usage: organize_files.py [--] [source_dir] [output_dir]"
    arguments = sys.argv[1:]
    if arguments in (["-h"], ["--help"]):
        print(usage)
        print("Copy files from the current working directory by default.")
        print("The default output is ./organized in that directory, even with an explicit source.")
        print("Use -- before a path named -h or --help; ./--help also works.")
        return 0
    if arguments[:1] == ["--"]:
        if len(arguments) == 1:
            print(usage, file=sys.stderr)
            return 2
        arguments = arguments[1:]
    if len(arguments) > 2:
        print(usage, file=sys.stderr)
        return 2

    source_dir = arguments[0] if len(arguments) > 0 else "."
    output_dir = arguments[1] if len(arguments) > 1 else "organized"
    try:
        result = organize_files(source_dir, output_dir)
    except (OSError, ValueError) as exc:
        print(f"Error: {exc}", file=sys.stderr)
        return 1

    print(f"Processed: {result['processed']}; skipped: {result['skipped']}")
    print(f"Output: {result['output']}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
