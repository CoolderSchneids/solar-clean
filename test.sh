#!/bin/sh
# Kompiliert den Spielkern und führt die Tests aus (nur ein JDK nötig).
set -e
rm -rf build/sh && mkdir -p build/sh
javac -d build/sh -Xlint:all $(find core/src -name '*.java')
java -cp build/sh de.solarclean.core.CoreTests
