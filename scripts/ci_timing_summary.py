#!/usr/bin/env python3
"""Ringkas waktu compile/build CI (Batch 737).

Dipakai build.yml dan android-artifact.yml. Membaca (semua opsional, tak pernah gagal keras):
  --steps   berkas `KEY=detik` (SECONDS kumulatif bash; selisih antar baris = lama tiap langkah)
  --log     log Gradle (baris `BUILD ... in Xm Ys` + `N actionable tasks: ...`)
  --profile-dir  folder `gradle --profile` (profile-*.html): tabel "Task Execution" diurutkan terlama
  --kotlin-dir   folder laporan build Kotlin (`kotlin.build.report.output=file`): baris `finished in`
  --extra        `Judul=berkas` (boleh berulang): isi berkas teks disalin apa adanya di bawah judulnya (Batch 794: durasi
                 langkah Actions run sebelumnya, termasuk restore/simpan cache Gradle yang tak terukur dari dalam job)
Menulis `<out>/ringkasan-waktu-compile.txt` dan menyalin profile + laporan Kotlin mentah ke `<out>/`.
Bagian yang tak terbaca ditulis `NOT VERIFIED`; berkas mentah tetap ada di artifact untuk dibaca manual.
"""
import argparse
import glob
import html
import os
import re
import shutil

DUR = re.compile(r"(?:(\d+)h\s*)?(?:(\d+)m\s*)?(?:([\d.]+)s)?")
GROUPS = [
    ("Kotlin compile", re.compile(r":compile\w*Kotlin$")),
    ("KSP", re.compile(r":ksp\w*Kotlin$")),
    ("R8/minify", re.compile(r":minify\w*|:r8\w*|:optimize\w*", re.I)),
    ("Resource/manifest", re.compile(r"Resources?$|Manifest$|:merge\w*Resources$|:process\w*Resources$")),
    ("Lint", re.compile(r":lint\w*")),
    ("detekt", re.compile(r":detekt\w*")),
    ("SpotBugs", re.compile(r":spotbugs\w*")),
    ("Tes unit", re.compile(r":test\w*UnitTest$")),
    ("Dex/package", re.compile(r":dex\w*|:package\w*|:mergeExtDex\w*|:mergeDex\w*|:mergeProjectDex\w*")),
]


def parse_dur(text):
    t = text.strip()
    m = DUR.fullmatch(t)
    if not t or not m or not any(m.groups()):
        return None
    h, mi, s = m.groups()
    return int(h or 0) * 3600 + int(mi or 0) * 60 + float(s or 0)


def fmt(sec):
    sec = float(sec)
    return f"{int(sec // 60)}m {sec % 60:04.1f}s" if sec >= 60 else f"{sec:.1f}s"


def parse_profile(path):
    """[(task, detik)] dari bagian 'Task Execution' (fallback: seluruh dokumen)."""
    with open(path, encoding="utf-8", errors="replace") as fh:
        text = fh.read()
    sections = re.split(r"(?i)<h2[^>]*>", text)
    chosen = [sec for sec in sections if sec.lstrip().lower().startswith("task execution")]
    body = "\n".join(chosen) if chosen else text
    out = []
    for row in re.findall(r"(?is)<tr[^>]*>(.*?)</tr>", body):
        cells = [html.unescape(re.sub(r"<[^>]+>", "", c)).strip() for c in re.findall(r"(?is)<td[^>]*>(.*?)</td>", row)]
        if len(cells) >= 2 and cells[0].startswith(":"):
            # Batch 794 — baris total proyek (`:app` ... `(total)`) = jumlah task-nya; dihitung lagi = waktu task 2x (run #220: 3m 22,5 dtk
            # padahal 1m 41,2 dtk).
            if len(cells) >= 3 and cells[2].strip() == "(total)":
                continue
            dur = parse_dur(cells[1])
            if dur is not None:
                out.append((cells[0], dur))
    return out


def read_steps(path):
    rows = []
    with open(path, encoding="utf-8", errors="replace") as fh:
        for line in fh:
            m = re.fullmatch(r"\s*([A-Za-z0-9_]+)=(\d+)\s*", line)
            if m:
                rows.append((m.group(1), int(m.group(2))))
    return rows


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", required=True)
    ap.add_argument("--label", default="build")
    ap.add_argument("--steps")
    ap.add_argument("--log", action="append", default=[])
    ap.add_argument("--profile-dir", action="append", default=[])
    ap.add_argument("--kotlin-dir", action="append", default=[])
    ap.add_argument("--extra", action="append", default=[])
    ap.add_argument("--top", type=int, default=20)
    a = ap.parse_args()
    os.makedirs(a.out, exist_ok=True)
    lines = [f"=== Ringkasan waktu compile/build: {a.label} ==="]

    if a.steps and os.path.isfile(a.steps):
        lines.append("\n[Jam dinding per langkah (skrip CI)]")
        prev = 0
        for key, cum in read_steps(a.steps):
            lines.append(f"  {key:<28} {fmt(max(cum - prev, 0))}  (kumulatif {fmt(cum)})")
            prev = cum
    else:
        lines.append("\n[Jam dinding per langkah] NOT VERIFIED: berkas langkah tak ada")

    lines.append("\n[Log Gradle]")
    found_log = False
    for log in a.log:
        if not os.path.isfile(log):
            continue
        found_log = True
        with open(log, encoding="utf-8", errors="replace") as fh:
            text = fh.read()
        builds = re.findall(r"BUILD (?:SUCCESSFUL|FAILED) in [^\n]+", text)
        tasks = re.findall(r"\d+ actionable tasks?: [^\n]+", text)
        lines.append(f"  {os.path.basename(log)}: " + ("; ".join(builds[-2:]) or "tanpa baris BUILD") + (" | " + tasks[-1] if tasks else ""))
    if not found_log:
        lines.append("  NOT VERIFIED: log Gradle tak ada")

    for pdir in a.profile_dir:
        for path in sorted(glob.glob(os.path.join(pdir, "profile-*.html"))):
            shutil.copy(path, a.out)
            tasks = parse_profile(path)
            lines.append(f"\n[Profile Gradle] {os.path.basename(path)}")
            if not tasks:
                lines.append("  NOT VERIFIED: tabel 'Task Execution' tak terbaca (format HTML berubah?); buka berkas HTML mentah di artifact")
                continue
            total = sum(d for _, d in tasks)
            lines.append(f"  {len(tasks)} task, jumlah waktu task {fmt(total)} (dijumlah tiap task; bukan jam dinding bila paralel)")
            for name, rx in GROUPS:
                got = [d for t, d in tasks if rx.search(t)]
                if got:
                    lines.append(f"  - {name:<18} {fmt(sum(got)):>10}  ({len(got)} task)")
            lines.append(f"  Terlama {a.top}:")
            for task, dur in sorted(tasks, key=lambda x: -x[1])[: a.top]:
                lines.append(f"    {fmt(dur):>10}  {task}")

    for kdir in a.kotlin_dir:
        files = sorted(glob.glob(os.path.join(kdir, "**", "*"), recursive=True))
        files = [f for f in files if os.path.isfile(f)]
        lines.append(f"\n[Laporan build Kotlin] {len(files)} berkas di {kdir}")
        for path in files:
            with open(path, encoding="utf-8", errors="replace") as fh:
                for line in fh:
                    if re.search(r"finished in|Time metrics|COMPILE_ITERATION|Total (compiler )?time", line, re.I):
                        lines.append("  " + line.rstrip()[:200])
        if not files:
            lines.append("  NOT VERIFIED: tak ada laporan (properti kotlin.build.report.output tak berlaku?)")

    for spec in a.extra:
        title, _, path = spec.rpartition("=")
        title = title or os.path.basename(path)
        lines.append(f"\n[{title}]")
        if os.path.isfile(path):
            with open(path, encoding="utf-8", errors="replace") as fh:
                body = [ln.rstrip() for ln in fh.read().splitlines() if ln.strip()]
            lines.extend(body[:40] or ["  NOT VERIFIED: berkas kosong"])
        else:
            lines.append(f"  NOT VERIFIED: berkas {path} tak ada")

    summary = os.path.join(a.out, "ringkasan-waktu-compile.txt")
    with open(summary, "w", encoding="utf-8") as fh:
        fh.write("\n".join(lines) + "\n")
    print("\n".join(lines[:60]))


if __name__ == "__main__":
    main()
