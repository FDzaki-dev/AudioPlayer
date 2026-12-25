#!/usr/bin/env python3
"""Batch 822 — jalankan asersi teks-sumber dari tes unit tanpa JDK/Gradle (detik, bukan menit).

Sumber kebenaran tetap berkas tes. Hanya pola sederhana yang dievaluasi (contains, hitungan Regex) pada
`val src = read("X.kt")`; asersi lain dilewati dan tetap dijaga `gradle test...`. Exit 1 bila ada yang gagal.
"""
import pathlib
import re
import sys

LIT = r'(?:"""(?P<raw{0}>.*?)"""|"(?P<esc{0}>(?:[^"\\\n]|\\.)*)")'
MSG = r'(?:"(?:[^"\\\n]|\\.)*",\s*)?'
SRC = r'src(?:!!)?'
CONTAINS = re.compile(r'assert(?P<kind>True|False)\(' + MSG + SRC + r'\.contains\(' + LIT.format(1) + r'\)\)')
EQUALS = re.compile(r'assertEquals\(' + MSG + r'(?P<n>\d+), Regex\(' + LIT.format(1) + r'\)\.findAll\(' + SRC + r'\)\.count\(\)\)')
AT_LEAST = re.compile(r'assertTrue\(' + MSG + r'Regex\(' + LIT.format(1) + r'\)\.findAll\(' + SRC + r'\)\.count\(\) >= (?P<n>\d+)\)')


DOLLAR = "${'$'}"


def lit(m):
    """Isi literal Kotlin; None bila memuat template `$x` / `${...}` (nilainya tak diketahui di sini)."""
    raw = m["raw1"] is not None
    text = (m["raw1"] if raw else m["esc1"]).replace(DOLLAR, "\x00").replace("\\$", "\x00")
    if re.search(r"\$[A-Za-z_{]", text):
        return None
    if not raw:
        text = re.sub(r'\\(.)', lambda e: {"n": "\n", "t": "\t"}.get(e[1], e[1]), text)
    return text.replace("\x00", "$")


def main():
    main_dir = pathlib.Path("app/src/main/java")
    sources = {p.name: p.read_text(encoding="utf-8") for p in main_dir.rglob("*.kt")}
    checked, failed = 0, []
    for test in sorted(pathlib.Path("app/src/test").rglob("*.kt")):
        for body in re.split(r'(?m)^\s*@Test\b', test.read_text(encoding="utf-8"))[1:]:
            names = re.findall(r'val src = read\("([\w.]+\.kt)"\)', body)
            if len(names) != 1 or names[0] not in sources:
                continue
            src = sources[names[0]]
            usable = lambda rx: ((m, lit(m)) for m in rx.finditer(body) if lit(m) is not None)
            results = [(m, (text in src) == (m["kind"] == "True")) for m, text in usable(CONTAINS)]
            results += [(m, len(re.findall(text, src)) == int(m["n"])) for m, text in usable(EQUALS)]
            results += [(m, len(re.findall(text, src)) >= int(m["n"])) for m, text in usable(AT_LEAST)]
            checked += len(results)
            failed += [f"{test.name} -> {names[0]}: {m[0]}" for m, ok in results if not ok]
    for line in failed:
        print("GAGAL", line)
    print(f"Penjaga sumber: {checked} asersi diperiksa, {len(failed)} gagal")
    return 1 if failed or not checked else 0


if __name__ == "__main__":
    sys.exit(main())
