#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/tests
javac -d build/tests app/src/main/java/dev/glidekey/{Hid,Keys,Input,Gestures,ReportSender}.java tests/{InputTest,GesturesTest,ReportSenderTest}.java
java -cp build/tests dev.glidekey.InputTest
java -cp build/tests dev.glidekey.ReportSenderTest
java -cp build/tests dev.glidekey.GesturesTest
