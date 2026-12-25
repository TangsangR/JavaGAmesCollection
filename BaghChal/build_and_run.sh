#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"
mkdir -p out

echo "Compiling Bagh Chal Java source files..."
find src -name "*.java" > sources.txt
javac -encoding UTF-8 -d out @sources.txt
rm -f sources.txt

echo "Copying resources (PNG icons & WAV sounds)..."
cp -r resources/* out/

echo "Packaging runnable BaghChal.jar..."
jar cfm BaghChal.jar manifest.txt -C out .

echo "Launching Bagh Chal..."
exec java -Dsun.java2d.opengl=true -jar BaghChal.jar
