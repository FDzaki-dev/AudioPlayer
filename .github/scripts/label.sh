#!/usr/bin/env bash
# Nama artifact laporan: SNX_report_batch<B>_run<N>. B = judul teratas CHANGELOG.md.
B="$(sed -n 's/^## Batch \([0-9][0-9]*\).*/\1/p' CHANGELOG.md | head -n 1)"
echo "SNX_report_batch${B:-NA}_run${GITHUB_RUN_NUMBER:-0}"
