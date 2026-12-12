# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
"""Verify re-signing preserves APK entry content and compression methods."""
import hashlib
import re
import sys
import zipfile


def payload(path):
    result = {}
    seen = set()
    with zipfile.ZipFile(path) as archive:
        for entry in archive.infolist():
            name = entry.filename
            if name in seen:
                raise ValueError("Duplicate APK entry: " + name)
            seen.add(name)
            if re.fullmatch(r"META-INF/(?:MANIFEST\.MF|[^/]+\.(?:SF|RSA|DSA|EC)|SIG-[^/]+)", name, re.I):
                continue
            with archive.open(entry) as source:
                digest = hashlib.file_digest(source, "sha256").hexdigest()
            result[name] = (entry.compress_type, entry.file_size, digest)
    return result


if __name__ == "__main__":
    if payload(sys.argv[1]) != payload(sys.argv[2]):
        raise SystemExit("APK payload changed during signing")
    print("APK payload unchanged (excluding signing metadata)")
