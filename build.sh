#!/usr/bin/env bash
#
# Builds Component Inspector: runs the test suite and produces a runnable jar
# (build/libs/componentinspector-<version>-all.jar). Any failing test aborts the build.
#
set -euo pipefail
cd "$(dirname "$0")"

./gradlew clean test fatJar "$@"

jar=$(ls build/libs/*-all.jar)
echo
echo "Tests passed. Runnable jar: $jar"
echo "Run it with: java -jar $jar"
