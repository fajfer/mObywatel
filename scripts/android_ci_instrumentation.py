# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
"""Run already-built Android instrumentation APKs; fail closed on incomplete runs."""
import argparse
import re
import subprocess
import sys
from pathlib import Path


def validate_result(output):
    codes = re.findall(r"^INSTRUMENTATION_STATUS_CODE:\s*(-?\d+)\s*$", output, re.M)
    final = re.findall(r"^INSTRUMENTATION_CODE:\s*(-?\d+)\s*$", output, re.M)
    success = re.findall(r"^OK \((\d+) tests?\)\s*$", output, re.M)
    if final != ["-1"] or len(success) != 1 or int(success[0]) < 1:
        raise ValueError("Missing successful nonempty instrumentation completion")
    if any(code not in {"0", "1", "-3", "-4"} for code in codes):
        raise ValueError("Instrumentation reported a failing status")
    if codes.count("0") < 1 or codes.count("1") != codes.count("0") + codes.count("-3") + codes.count("-4"):
        raise ValueError("Incomplete or empty instrumentation status sequence")
    if re.search(r"FAILURES!!!|INSTRUMENTATION_FAILED|INSTRUMENTATION_ABORTED|Process crashed", output):
        raise ValueError("Instrumentation reported failure")
    if int(success[0]) != codes.count("0"):
        raise ValueError("Successful test count does not match completion report")
    return int(success[0])


def adb(*args, **kwargs):
    return subprocess.run(["adb", *args], check=True, text=True, **kwargs)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--target-apk", type=Path)
    parser.add_argument("--test-apk", type=Path, required=True)
    parser.add_argument("--runner", required=True)
    parser.add_argument("--class-filter")
    parser.add_argument("--report", type=Path, required=True)
    parser.add_argument("--timeout", type=int, default=1800)
    args = parser.parse_args()
    args.report.parent.mkdir(parents=True, exist_ok=True)
    if args.target_apk:
        adb("install", "-r", "-t", str(args.target_apk), timeout=300)
    adb("install", "-r", "-t", str(args.test_apk), timeout=300)
    command = ["shell", "am", "instrument", "-w", "-r"]
    if args.class_filter:
        command += ["-e", "class", args.class_filter]
    command += [args.runner]
    try:
        completed = subprocess.run(
            ["adb", *command], text=True, stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT, timeout=args.timeout,
        )
        output = completed.stdout
    except subprocess.TimeoutExpired as exc:
        output = exc.stdout or b""
        if isinstance(output, bytes):
            output = output.decode(errors="replace")
        args.report.write_text(output, encoding="utf-8")
        raise
    args.report.write_text(output, encoding="utf-8")
    print(output)
    if completed.returncode:
        raise RuntimeError("adb instrumentation failed")
    print(f"Verified {validate_result(output)} successful tests")


if __name__ == "__main__":
    try:
        main()
    except (ValueError, RuntimeError, subprocess.SubprocessError) as exc:
        print(str(exc), file=sys.stderr)
        sys.exit(1)
