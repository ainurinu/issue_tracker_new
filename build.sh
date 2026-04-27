#!/bin/bash
# ============================================================
# IssueTracker Build Script
# ============================================================

set -e

SRC="src/main/java"
OUT="out/classes"
LIB="lib"
DIST="dist"

echo "========================================="
echo "  IssueTracker Build"
echo "========================================="

# 1. Clean
rm -rf out dist
mkdir -p "$OUT" "$DIST"

# 2. Collect all .java sources
echo "[1/4] Collecting sources..."
find "$SRC" -name "*.java" > sources.txt
wc -l sources.txt | awk '{print "    Found " $1 " source files"}'

# 3. Compile
echo "[2/4] Compiling..."
javac -encoding UTF-8 -cp "$SRC" -d "$OUT" @sources.txt
echo "    Compilation OK"

# 4. Build Server JAR
echo "[3/4] Building server JAR..."
cd out/classes
jar cfe ../../dist/server.jar server.network.IssueTrackerServer \
    common server server
cd ../..
echo "    dist/server.jar created"

# 5. Build Client JAR
echo "[4/4] Building client JAR..."
cd out/classes
jar cfe ../../dist/client.jar client.ClientApp \
    common client
cd ../..
echo "    dist/client.jar created"

rm sources.txt
echo ""
echo "========================================="
echo "  Build SUCCESS"
echo "  Run: java -jar dist/server.jar"
echo "  Run: java -jar dist/client.jar"
echo "========================================="
