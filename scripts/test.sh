#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

build_dir="$(mktemp -d)"
trap 'rm -rf -- "$build_dir"' EXIT
javac --release 17 -encoding UTF-8 -d "$build_dir" src/main/java/recycling/*.java src/test/java/recycling/*.java
java -cp "$build_dir" recycling.PickupSmokeTest
java -cp "$build_dir" recycling.RouteStoreTest
java -cp "$build_dir" recycling.MonthlyReportTest

route_file="$build_dir/route.csv"
for step in plan collect reload; do
  java -cp "$build_dir" recycling.EcoCollect "$step" "$route_file"
done
report=$(java -cp "$build_dir" recycling.EcoCollect report "$route_file")
printf '%s\n' "$report"
grep -Fq 'Correctly sorted: 8.0 kg (80.0%)' <<< "$report"
grep -Fq 'Points this month: 16.0' <<< "$report"

empty_report=$(java -cp "$build_dir" recycling.EcoCollect report "$route_file" NORD 2026-11)
grep -Fq 'North Manouba  |  2026-11' <<< "$empty_report"
grep -Fq 'Points this month: 0.0' <<< "$empty_report"

cp "$route_file" "$build_dir/original.csv"
if java -cp "$build_dir" recycling.EcoCollect collect "$route_file" > "$build_dir/duplicate.log" 2>&1; then
  echo 'Duplicate pickups were accepted.' >&2
  exit 1
fi
grep -Fq 'already been recorded' "$build_dir/duplicate.log"
cmp "$build_dir/original.csv" "$route_file"
