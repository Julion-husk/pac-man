#!/usr/bin/env bash
# Compile and launch Pac-Man.
set -e
DIR="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$DIR/out"
javac -d "$DIR/out" "$DIR"/src/pacman/*.java
java -cp "$DIR/out" pacman.Main
