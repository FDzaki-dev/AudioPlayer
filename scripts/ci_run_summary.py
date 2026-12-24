#!/usr/bin/env python3
"""Ringkasan run GitHub Actions: hanya status alat (✅/❌/⚠️) dan waktu compile, keduanya bisa dilipat (Batch 810).

--status  berkas satu baris per alat ("Nama: hasil"); dilewati bila opsinya tak diberikan
--timing  keluaran `ci_timing_summary.py`, atau
--legs    TSV "kaki<TAB>detik<TAB>exit" dari matrix analisis
Berkas yang hilang ditulis NOT VERIFIED (⚠️), tidak pernah dianggap lulus. Keluaran ke stdout (markdown).
"""
import argparse
import re


def read(path):
    try:
        with open(path, encoding="utf-8", errors="replace") as fh:
            return fh.read()
    except OSError:
        return ""


def mark(result):
    if "NOT VERIFIED" in result:
        return "⚠️"
    return "✅" if result.startswith("LULUS") else "❌"


def status_block(text):
    rows = [ln.split(": ", 1) for ln in text.splitlines() if ": " in ln]
    if not rows:
        head, body = "⚠️ NOT VERIFIED", ["Status alat tidak terbentuk; lihat log job."]
    else:
        marks = [mark(result) for _, result in rows]
        head = " · ".join(f"{m} {marks.count(m)}" for m in ("✅", "❌", "⚠️") if m in marks)
        body = ["| | Pemeriksaan | Hasil |", "|:-:|---|---|"]
        body += [f"| {m} | {name} | {result.replace('|', '/')} |" for m, (name, result) in zip(marks, rows)]
    return details(f"🔎 Report (non-blocking): {head}", body, opened=True)


def timing_block(text):
    builds = re.findall(r"BUILD (SUCCESSFUL|FAILED) in ((?:\d+h )?(?:\d+m )?\d+s)", text)
    steps = re.findall(r"^  ([A-Z0-9_]+_DETIK)\s+(.+?)\s+\(kumulatif", text, re.M)
    top = []
    if "Terlama" in text:
        for line in text.split("Terlama", 1)[1].splitlines()[1:]:
            m = re.fullmatch(r"\s+((?:\d+m )?[\d.]+s)\s+(:\S+)", line)
            if not m:
                break
            top.append(m.groups())
    if builds:
        result, took = builds[-1]
        head = f"{'✅' if result == 'SUCCESSFUL' else '❌'} {took}"
    else:
        head = "⚠️ NOT VERIFIED"
    body = ["| Langkah / task | Durasi |", "|---|--:|"]
    body += [f"| {name} | {dur} |" for name, dur in steps]
    body += [f"| `{task}` | {dur} |" for dur, task in top[:5]]
    if len(body) == 2:
        body = ["Rincian waktu tidak terbaca; lihat artifact."]
    return details(f"⏱️ Waktu compile: {head}", body)


def legs_block(text):
    rows = [ln.split("\t") for ln in text.splitlines() if ln.count("\t") == 2]
    done = [int(sec) for _, sec, _ in rows if sec.isdigit()]
    complete = rows and len(done) == len(rows)
    head = f"terlama {max(done) // 60}m {max(done) % 60:02d}s (paralel)" if complete else "⚠️ NOT VERIFIED"
    body = ["| | Kaki | Detik |", "|:-:|---|--:|"]
    body += [f"| {'✅' if rc == '0' else '⚠️' if rc == '-' else '❌'} | {leg} | {sec} |" for leg, sec, rc in rows]
    return details(f"⏱️ Waktu compile: {head}", body)


def details(title, body, opened=False):
    tag = "<details open>" if opened else "<details>"
    return "\n".join([tag, f"<summary><b>{title}</b></summary>", "", *body, "", "</details>", ""])


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--status")
    ap.add_argument("--timing")
    ap.add_argument("--legs")
    a = ap.parse_args()
    if a.status:
        print(status_block(read(a.status)))
    print(legs_block(read(a.legs)) if a.legs else timing_block(read(a.timing or "")))


if __name__ == "__main__":
    main()
