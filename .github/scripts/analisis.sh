#!/usr/bin/env bash
# Satu kaki matrix analisis (NON-BLOCKING): analisis.sh <lint|spotbugs|test|detekt|assemble>
# Keluaran di out/: <kaki>.log, <kaki>.status ("rc detik") dan salinan laporan alat. Selalu exit 0.
set +e
LEG="$1"
OUT=out
mkdir -p "$OUT"
FLAGS="--continue --no-daemon --no-build-cache"
DEP_PATTERN='Could not (find|resolve|GET)|Received status code (429|5)|Read timed out|Connection reset|was not found in any of the following sources'
MIRROR_INIT="$(dirname "$0")/mirror.init.gradle"

# run <nama> <argumen gradle...>: diulang maks 2x HANYA bila gagal karena unduhan dependensi (semua ulangan lewat cermin).
run() {
  local name="$1" try=0 rc start=$SECONDS init=()
  shift
  while :; do
    gradle "$@" $FLAGS "${init[@]}" > "$OUT/$name.log" 2>&1
    rc=$?
    [ "$rc" = 0 ] && break
    [ "$try" -ge 2 ] && break
    grep -q -E "$DEP_PATTERN" "$OUT/$name.log" || break
    try=$((try + 1))
    init=(-I "$MIRROR_INIT")
    echo "[ULANG] unduhan dependensi gagal; percobaan $((try + 1))/3"
    sleep $((try * 20))
  done
  echo "$rc $((SECONDS - start))" > "$OUT/$name.status"
  tail -n 40 "$OUT/$name.log"
}

case "$LEG" in
  lint)
    run lint lintDebug
    cp app/build/reports/lint-results-debug.xml app/build/reports/lint-results-debug.txt "$OUT/"
    ;;
  spotbugs)
    run spotbugs spotbugsDebug -Psonix.spotbugs=true
    cp app/build/reports/spotbugs/spotbugs.sarif "$OUT/"
    ;;
  test)
    SONIX_ARCH_REPORT=1 run test testDebugUnitTest
    mkdir -p "$OUT/test-results"
    cp app/build/test-results/testDebugUnitTest/*.xml "$OUT/test-results/"
    cp app/build/reports/archunit/archunit-report.txt "$OUT/"
    ;;
  detekt)
    run detekt detekt
    cp app/build/reports/detekt/detekt.xml "$OUT/"
    # Terpisah: type resolution detekt 1.23.8 (Kotlin 2.0.21) belum tentu sanggup membaca Kotlin 2.4 (dinilai dari log).
    # Batch 846: --stacktrace agar penyebab NPE analyzer tercatat di log.
    run detektDebug detektDebug --stacktrace
    cp app/build/reports/detekt/debug.xml "$OUT/detekt-debug.xml"
    ;;
  assemble)
    # Batch 848: trace agar pemanggil tiap API deprecated tercatat.
    run assemble assembleDebug --warning-mode all -Dorg.gradle.deprecation.trace=true
    ls app/build/outputs/apk/debug/*.apk > "$OUT/apk.txt" 2> /dev/null
    ;;
  *)
    echo "Kaki tak dikenal: $LEG"
    ;;
esac
exit 0
