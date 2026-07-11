#!/bin/bash
# Compiles FestBuddy into the out/ directory.
set -e
mkdir -p out
javac -d out $(find src test -name "*.java")
echo "Build complete. Classes are in out/"
