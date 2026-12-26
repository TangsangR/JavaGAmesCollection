#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p out

echo "Compiling Cosmos Scale..."
find src -name "*.java" > sources.txt
javac -encoding UTF-8 -d out @sources.txt
rm -f sources.txt

echo "Copying photorealistic PNG models & WAV audio..."
cp -r resources/* out/

echo "Packaging CosmosScale.jar..."
jar cfm CosmosScale.jar manifest.txt -C out .

echo "Launching Cosmos Scale..."
exec java -Dsun.java2d.opengl=true -jar CosmosScale.jar
