<!--
SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
SPDX-License-Identifier: CC0-1.0
-->

# Lokalny organizator: osobno sprawdź treść i metadane kopii

Po komunikacie `Could not copy` sam fakt, że plik istnieje albo przechodzi `cmp`,
nie dowodzi zakończenia kopiowania. Treść może być kompletna, ale zapis trybu lub
czasu modyfikacji mógł się nie udać. Nie nadpisuj oryginału ani poprzedniego wyniku.
Jeśli ponawiasz pracę, użyj nowego pustego katalogu i najpierw sprawdź kod wyjścia.

Poniższa próba jest przeznaczona dla Linuksa na lokalnym systemie plików.
Uruchom ją z katalogu repozytorium. Sama tworzy i usuwa tylko fikcyjny plik
w katalogu tymczasowym. Porównuje bajty, tryb POSIX i czas modyfikacji.

```sh
python3 - <<'PY'
import os
import stat
import subprocess
import sys
import tempfile
from pathlib import Path

script = Path("organize_files.py").resolve(strict=True)
with tempfile.TemporaryDirectory() as tmp:
    root = Path(tmp)
    source, output = root / "wejscie", root / "wynik"
    source.mkdir()
    original = source / "grupa__test.txt"
    original.write_bytes(b"dane testowe\n")
    original.chmod(0o640)
    os.utime(original, (1700000000, 1700000000))
    subprocess.run([sys.executable, str(script), str(source), str(output)], check=True)
    copy = output / "grupa" / "test.txt"
    assert copy.read_bytes() == original.read_bytes(), "inna tresc"
    assert stat.S_IMODE(copy.stat().st_mode) == stat.S_IMODE(original.stat().st_mode), "inny tryb"
    assert copy.stat().st_mtime_ns == original.stat().st_mtime_ns, "inny czas modyfikacji"
    print("Zgodna tresc, tryb i czas modyfikacji.")
PY
```

To nie jest próba właściciela, ACL ani innych atrybutów. Rozbieżność na innym
systemie plików może wynikać z jego obsługi uprawnień lub dokładności czasu.

Zobacz [kod kopiowania](../../organize_files.py),
[test trybu](../../tests/test_organizer_copy_mode.py) oraz
[test czasu modyfikacji](../../tests/test_organizer_copy_timestamp.py).
