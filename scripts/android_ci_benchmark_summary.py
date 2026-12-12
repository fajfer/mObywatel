# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
import csv
import statistics
import sys
from pathlib import Path


def main():
    root = Path(sys.argv[1])
    paths = sorted(root.glob("android-benchmark-*/measurements.csv"))
    if len(paths) != 3:
        raise SystemExit("Expected three complete independent measurement pairs")
    rows = []
    for path in paths:
        with path.open(newline="") as file:
            pair = list(csv.DictReader(file))
        if [row["phase"] for row in pair] != ["cold", "warm"]:
            raise SystemExit(f"Incomplete pair: {path}")
        cold, warm = (int(row["seconds"]) for row in pair)
        if cold < 1 or warm < 1:
            raise SystemExit("Invalid timing")
        rows.append((path.parent.name, cold, warm, int(pair[1]["from_cache"]), int(pair[1]["up_to_date"])))
    print("### Android CI compilation benchmark")
    print("| Sample | Cold (s) | Warm (s) | Warm FROM-CACHE | Warm UP-TO-DATE |")
    print("|---|---:|---:|---:|---:|")
    for row in rows:
        print("| " + " | ".join(map(str, row)) + " |")
    cold = statistics.median(row[1] for row in rows)
    warm = statistics.median(row[2] for row in rows)
    print(f"\nMedian cold: {cold}s; median warm: {warm}s; paired speedup ratio (medians): {cold / warm:.2f}x.")
    print("Compilation only; excludes queue time, emulator tests and publication. Cold means empty task/native-object cache, not necessarily empty dependency cache.")


if __name__ == "__main__":
    main()
