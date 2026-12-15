#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/tests
javac -d build/tests app/src/main/java/dev/glidekey/{Hid,Keys,Input}.java tests/InputTest.java
java -cp build/tests dev.glidekey.InputTest
