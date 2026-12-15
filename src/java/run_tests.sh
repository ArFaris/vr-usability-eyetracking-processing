#!/usr/bin/env bash
# Run from any directory: bash src/java/run_tests.sh [unit|integration|all] [path/to/.env]
set -euo pipefail
cd "$(dirname "$0")/../.."
mode="${1:-unit}"
envfile="${2:-.env}"
case "$mode" in unit|integration|all) ;; *) echo 'Usage: run_tests.sh [unit|integration|all] [path/to/.env]' >&2; exit 2 ;; esac
case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) sep=';' ;; *) sep=':' ;; esac
out=out/kt4-tests
mkdir -p "$out/classes" "$out/artifacts"
# No external dependency is needed at compile time. JDK 8+.
mapfile -d '' sources < <(find src/java -name '*.java' -print0)
javac -source 8 -target 8 -encoding UTF-8 -d "$out/classes" "${sources[@]}"
cp="$out/classes${sep}lib/*${sep}src/java/lib/*"
if [[ "$mode" == unit || "$mode" == all ]]; then
    java -Dfile.encoding=UTF-8 -cp "$cp" tests.UnitTests "$out/artifacts" 2>&1 | tee "$out/unit_results.txt"
fi
if [[ "$mode" == integration || "$mode" == all ]]; then
    java -Dfile.encoding=UTF-8 "-Ddb.env=$envfile" -cp "$cp" tests.IntegrationTests 2>&1 | tee "$out/integration_results.txt"
fi
