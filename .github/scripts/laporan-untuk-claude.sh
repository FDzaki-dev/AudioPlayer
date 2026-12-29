#!/usr/bin/env bash
# Rakit parts/ (hasil fan-in matrix) menjadi SATU berkas laporan-untuk-claude.txt.
# STRICT_VERIFY: LULUS hanya bila tugas exit 0 DAN laporannya ada; selain itu temuan atau NOT VERIFIED. Selalu exit 0.
set +e
P="${PARTS_DIR:-parts}"
OUT=laporan-untuk-claude.txt
MAX_REPORT_BYTES=600000
BODY="$(mktemp)"
: > ci-status.txt
: > ci-legs.tsv

status() { echo "$1: $2" >> ci-status.txt; }
rc_of() { cut -d' ' -f1 "$P/$1.status" 2> /dev/null; }
section() { printf '\n--- %s ---\n' "$1" >> "$BODY"; }
excerpt() {
  local log="$P/$1.log"
  [ -f "$log" ] || { echo "(log $1 tidak ada)"; return; }
  sed -n '/^FAILURE:/,/^\* Try:/p' "$log" | grep -v -E '^\s+at ' | head -n 60
  grep -E '^e: |^> Task .* FAILED' "$log" | head -n 30
  echo "-- ekor log $1 --"
  grep -v -E '^\s+at ' "$log" | tail -n 30
}
# unverified <nama> <kaki> <alasan>
unverified() { status "$1" "NOT VERIFIED ($3)"; section "$1: NOT VERIFIED"; excerpt "$2" >> "$BODY"; }
# verdict <nama> <kaki> <jumlah temuan>: nol temuan tapi exit != 0 = NOT VERIFIED
verdict() {
  if [ "$3" != 0 ]; then status "$1" "$3 temuan"
  elif [ "$(rc_of "$2")" = 0 ]; then status "$1" "LULUS"
  else unverified "$1" "$2" "tugas exit $(rc_of "$2")"; fi
}

for leg in lint spotbugs test detekt detektDebug assemble; do
  if [ -f "$P/$leg.status" ]; then
    read -r rc sec < "$P/$leg.status"
    printf '%s\t%s\t%s\n' "$leg" "$sec" "$rc" >> ci-legs.tsv
  else
    printf '%s\t-\t-\n' "$leg" >> ci-legs.tsv
  fi
done

# ArchUnit
A="$P/archunit-report.txt"
if [ -s "$A" ] && [ "$(sed -n 's/^ARCHUNIT_STATUS=//p' "$A" | head -n 1)" = OK ]; then
  V="$(sed -n 's/^VIOLATIONS=//p' "$A" | head -n 1)"
  [ "${V:-x}" = 0 ] && status ArchUnit "LULUS" || { status ArchUnit "${V:-?} pelanggaran"; section "ArchUnit"; grep -v '^\[PASS\] ' "$A" >> "$BODY"; }
else
  unverified ArchUnit test "laporan tidak terbentuk"
fi

# SpotBugs (SARIF)
S="$P/spotbugs.sarif"
if N="$(jq '[.runs[].results[]?] | length' "$S" 2> /dev/null)" && [ -n "$N" ]; then
  verdict SpotBugs spotbugs "$N"
  if [ "$N" != 0 ]; then
    section "SpotBugs"
    jq -r '.runs[].results[]? | "- \(.ruleId) @ \(.locations[0].physicalLocation.artifactLocation.uri // "?"):\(.locations[0].physicalLocation.region.startLine // 0)  \(.message.text // "")"' "$S" >> "$BODY"
  fi
else
  unverified SpotBugs spotbugs "SARIF tidak ada / tidak valid"
fi

# detekt dan detektDebug
detekt_report() {
  local name="$1" leg="$2" xml="$P/$3" n
  if [ ! -f "$xml" ]; then unverified "$name" "$leg" "XML tidak terbentuk"; return; fi
  if [ "$leg" = detektDebug ] && grep -q -E 'incompatible version of Kotlin|compiler errors found|BindingContext was created with' "$P/$leg.log"; then
    unverified "$name" "$leg" "type resolution tak andal: detekt 1.23.8 vs Kotlin proyek"
    return
  fi
  n="$(grep -c '<error ' "$xml")"
  verdict "$name" "$leg" "$n"
  if [ "$n" != 0 ]; then
    section "$name"
    awk '/<file name=/{match($0,/name="[^"]*"/);f=substr($0,RSTART+6,RLENGTH-7);sub(/.*\/com\/rudi\/audioplayer\//,"",f)} /<error /{match($0,/line="[0-9]+"/);l=substr($0,RSTART+6,RLENGTH-7);match($0,/source="[^"]*"/);s=substr($0,RSTART+8,RLENGTH-9);print "- " s " @ " f ":" l}' "$xml" >> "$BODY"
  fi
}
detekt_report detekt detekt detekt.xml
detekt_report detektDebug detektDebug detekt-debug.xml
# Batch 846: rantai penyebab bila detektDebug crash (ekor log saja tidak memuatnya).
if [ "$(rc_of detektDebug)" != 0 ] && grep -q 'Caused by:' "$P/detektDebug.log" 2> /dev/null; then
  section "detektDebug: rantai penyebab"
  awk '/Caused by:/{n=20} n>0{print;n--}' "$P/detektDebug.log" | head -n 120 >> "$BODY"
fi

# lintDebug (laporan penuh)
L="$P/lint-results-debug.xml"
if [ -f "$L" ]; then
  N="$(grep -c '<issue$\|<issue ' "$L")"
  verdict lintDebug lint "$N"
  if [ "$N" != 0 ]; then section "lintDebug (penuh)"; cat "$P/lint-results-debug.txt" >> "$BODY"; fi
else
  unverified lintDebug lint "XML tidak terbentuk"
fi

# Tes unit + stack
T="$P/test-results"
sum() { grep -h -o '<testsuite [^>]*>' "$T"/*.xml | grep -o " $1=\"[0-9]*\"" | grep -o '[0-9]*' | awk '{s+=$1} END{print s+0}'; }
if ls "$T"/*.xml > /dev/null 2>&1; then
  ALL=$(sum tests); BAD=$(( $(sum failures) + $(sum errors) ))
  if [ "$BAD" != 0 ]; then
    status "Tes unit" "$BAD gagal dari $ALL"
    section "Tes gagal + stack"
    awk '/<testcase /{t=$0} /<(failure|error)[ >]/{print t;p=1;n=0} p{print;if(++n>=25||/<\/(failure|error)>/)p=0}' "$T"/*.xml >> "$BODY"
  elif [ "$(rc_of test)" = 0 ] && [ "$ALL" -gt 0 ]; then
    status "Tes unit" "LULUS ($ALL tes)"
  else
    unverified "Tes unit" test "$ALL tes terbaca, exit $(rc_of test)"
  fi
else
  unverified "Tes unit" test "hasil tes tidak terbentuk"
fi

# assembleDebug, peringatan Kotlin, deprecation Gradle
LOG="$P/assemble.log"
if [ "$(rc_of assemble)" = 0 ] && [ -s "$P/apk.txt" ]; then
  status assembleDebug "LULUS"
else
  unverified assembleDebug assemble "build gagal / APK tidak ada"
fi
if grep -q -E '^> Task :app:compileDebugKotlin$' "$LOG" 2> /dev/null; then
  W="$(grep '^w: file://' "$LOG" | grep -v -E '/src/(test|androidTest)/' | sed -E 's#^w: file://.*/com/rudi/audioplayer/#w: #' | sort -u)"
  N="$(printf '%s' "$W" | grep -c .)"
  [ "$N" = 0 ] && status "Peringatan Kotlin" "LULUS" || { status "Peringatan Kotlin" "$N peringatan"; section "Peringatan Kotlin"; echo "$W" >> "$BODY"; }
else
  unverified "Peringatan Kotlin" assemble "compileDebugKotlin tidak dieksekusi"
fi
if grep -q -E '^BUILD SUCCESSFUL' "$LOG" 2> /dev/null; then
  D="$(grep -i 'deprecat' "$LOG" | grep -v -E '^w: |suppressGradlePluginWarnings=|^[[:space:]]+at ' | sort -u)"
  N="$(printf '%s' "$D" | grep -c .)"
  [ "$N" = 0 ] && status "Deprecation Gradle" "LULUS" || { status "Deprecation Gradle" "$N baris"; section "Deprecation Gradle (--warning-mode all)"; echo "$D" >> "$BODY"; }
  # Batch 848: frame pemanggil di luar Gradle/JDK/Groovy (maks 12 per peringatan).
  T="$(awk '/has been deprecated/{m=substr($0,1,90);n=0;p=1;next} p && /^[ \t]+at /{if($0!~/at (org\.gradle|java\.|jdk\.|org\.codehaus|groovy\.)/ && n<12){if(!n)print "## " m;print;n++};next} {p=0}' "$LOG")"
  [ -n "$T" ] && { section "Pemanggil API deprecated"; echo "$T" >> "$BODY"; }
else
  unverified "Deprecation Gradle" assemble "build tidak sukses"
fi

{
  echo "=== LAPORAN EVALUASI UNTUK CLAUDE ==="
  echo "Proyek: ${GITHUB_REPOSITORY##*/} · Commit: ${GITHUB_SHA} · Run: #${GITHUB_RUN_NUMBER} · Cabang: ${GITHUB_REF_NAME}"
  echo "Dibuat (UTC): $(date -u +%Y-%m-%dT%H:%M:%SZ)"
  printf '\n--- PROJECT_MARKERS ---\n'
  grep -m 1 '^## Batch ' CHANGELOG.md
  grep -m 1 '^\[RESUME POINT' PROJECT_STATE.md
  printf '\n--- ENV_RAW ---\n'
  echo "runner: ${ImageOS:-?} ${ImageVersion:-?} · $(nproc) vCPU"
  cat "$P/env.txt" 2> /dev/null
  printf '\n--- RINGKASAN ---\n'
  cat ci-status.txt
  echo "Catatan: NOT VERIFIED = alat tidak jalan / laporan tidak andal; BUKAN berarti bersih."
  cat "$BODY"
  printf '\n--- WAKTU COMPILE (kaki, detik, exit) ---\n'
  cat ci-legs.tsv
  bash "$(dirname "$0")/lini-masa.sh"
} | head -c "$MAX_REPORT_BYTES" > "$OUT"
rm -f "$BODY"
exit 0
