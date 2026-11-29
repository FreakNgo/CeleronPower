#!/bin/sh
# Compiles and runs the Minecraft-independent logic tests. Needs a JDK 17+.
set -e
cd "$(dirname "$0")"
rm -rf build-tests && mkdir build-tests
if command -v javac >/dev/null 2>&1; then JAVAC=javac; else JAVAC="java -m jdk.compiler/com.sun.tools.javac.Main"; fi
$JAVAC -d build-tests src/main/java/com/celeronpower/core/*.java tools/LogicTests.java
java -cp build-tests LogicTests
