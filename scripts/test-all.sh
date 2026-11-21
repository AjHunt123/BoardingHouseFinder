#!/usr/bin/env bash
# Runs every phase test script against the running backend and prints a summary.
cd "$(dirname "$0")/.." || exit 1
fail=0
for s in 2 3 4a 4b 5; do
  echo "=== scripts/test-phase$s.sh ==="
  out=$(bash scripts/test-phase$s.sh 2>&1); echo "$out" | tail -3
  echo "$out" | grep -q "RESULT:.* 0 failed" || fail=1
done
[ $fail -eq 0 ] && echo "ALL PASSED" || { echo "SOME FAILED"; exit 1; }
