#!/usr/bin/env bash
set -euo pipefail
mkdir -p src/main/java/ru/hellycore
base64 --decode source/HellyCore.java.gz.b64 | gzip --decompress > src/main/java/ru/hellycore/HellyCore.java
test -s src/main/java/ru/hellycore/HellyCore.java
