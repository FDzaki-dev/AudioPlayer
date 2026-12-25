#!/usr/bin/env bash
# Nama artifact seragam: SNX_<jenis>_batch<B>_run<N> (jenis: report | gagal | waktu | apk). B = judul teratas CHANGELOG.md.
B="$(sed -n 's/^## Batch \([0-9][0-9]*\).*/\1/p' CHANGELOG.md | head -n 1)"
echo "SNX_${1:-report}_batch${B:-NA}_run${GITHUB_RUN_NUMBER:-0}"
