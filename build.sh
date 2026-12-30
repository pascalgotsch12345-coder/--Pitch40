#!/usr/bin/env bash
set -euo pipefail
command -v java >/dev/null || { echo "Java 21 oder neuer wird benoetigt."; exit 1; }
command -v gradle >/dev/null || { echo "Gradle 8.12 oder neuer wird benoetigt."; exit 1; }
gradle --version
gradle clean build
echo "Fertige JAR-Datei(en): build/libs/"
