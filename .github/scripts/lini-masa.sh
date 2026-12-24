#!/usr/bin/env bash
# Telemetri durasi (gh api): job run ini + riwayat run terakhir (RIWAYAT_DURASI, tanpa commit ke repo). Selalu exit 0.
set +e
echo "[Job run ini]"
gh api "repos/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID/jobs?per_page=30" \
  --jq '.jobs[] | select(.completed_at != null) | "  \((.completed_at|fromdateiso8601) - (.started_at|fromdateiso8601))s  \(.name)"' \
  || echo "  NOT VERIFIED: API job tak terjangkau"
echo "[RIWAYAT_DURASI: 10 run terakhir]"
gh api "repos/$GITHUB_REPOSITORY/actions/workflows/android-artifact.yml/runs?branch=main&status=completed&per_page=10" \
  --jq '.workflow_runs[] | "  run #\(.run_number)  \((.updated_at|fromdateiso8601) - (.run_started_at|fromdateiso8601))s  \(.conclusion)"' \
  || echo "  NOT VERIFIED: API run tak terjangkau"
exit 0
