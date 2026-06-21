#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
JAVA_HOME="${JAVA_HOME:-/Library/Java/JavaVirtualMachines/jdk-23.jdk/Contents/Home}"

cd "$ROOT_DIR/backend"
"$JAVA_HOME/bin/java" -version >/dev/null
JAVA_HOME="$JAVA_HOME" mvn -q exec:java \
  -Dexec.mainClass=com.hld.typeahead.suggestion.RankingDemoCli
