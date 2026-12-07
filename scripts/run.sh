#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

build_dir=$(mktemp -d)
trap 'rm -rf -- "$build_dir"' EXIT
javac --release 17 -encoding UTF-8 -d "$build_dir" src/main/java/recycling/*.java
java -cp "$build_dir:src/main/resources" recycling.WebApp "$@"
