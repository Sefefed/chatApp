#!/usr/bin/env bash
# ═══════════════════════════════════════════════════════════════════════════════
# NexusChat — run-server.sh
# Compiles (if needed) and launches the SERVER.
# Usage:  bash run-server.sh [port]
# Default port: 9090
# ═══════════════════════════════════════════════════════════════════════════════
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

# Determine path separator for classpath/module-path
if command -v cygpath >/dev/null 2>&1 || [[ "${OS:-}" == "Windows_NT" ]]; then
  PATHSEP=';'
else
  PATHSEP=':'
fi

PORT="${1:-9090}"

# ── Dependency paths (same as quick-run.sh) ────────────────────────────────────
LIBS="$ROOT/.javafx/libs"
GSON="$LIBS/gson-2.11.0.jar"
BCRYPT="$LIBS/jbcrypt-0.4.jar"
MYSQL="$LIBS/mysql-connector-j-8.0.33.jar"
SLF4J="$LIBS/slf4j-api-2.0.13.jar"
LOGBACK_CORE="$LIBS/logback-core-1.5.6.jar"
LOGBACK_CLASSIC="$LIBS/logback-classic-1.5.6.jar"

JFX_DIR="$ROOT/.javafx/javafx-sdk-17.0.17"
JFX_WIN="$ROOT/.javafx/win-jars"
OUT="$ROOT/out"
MVN="https://repo1.maven.org/maven2"

# ── Helper ─────────────────────────────────────────────────────────────────────
download() {
  local dest="$1" url="$2"
  if [ ! -f "$dest" ]; then
    echo "  Downloading $(basename "$dest") ..."
    if command -v curl >/dev/null 2>&1; then
      curl -fsSL -o "$dest" "$url"
    else
      powershell -NoProfile -Command "Invoke-WebRequest -Uri '$url' -OutFile '$dest'"
    fi
  fi
}

# ── 1. Download deps ───────────────────────────────────────────────────────────
echo "[1/3] Checking dependencies..."
mkdir -p "$LIBS"

download "$GSON"            "$MVN/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar"
download "$BCRYPT"          "$MVN/org/mindrot/jbcrypt/0.4/jbcrypt-0.4.jar"
download "$MYSQL"           "$MVN/com/mysql/mysql-connector-j/8.0.33/mysql-connector-j-8.0.33.jar"
download "$SLF4J"           "$MVN/org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar"
download "$LOGBACK_CORE"    "$MVN/ch/qos/logback/logback-core/1.5.6/logback-core-1.5.6.jar"
download "$LOGBACK_CLASSIC" "$MVN/ch/qos/logback/logback-classic/1.5.6/logback-classic-1.5.6.jar"

# ── 2. Compile (skip if out/ already exists from quick-run.sh) ────────────────
if [ ! -d "$OUT" ] || [ ! -f "$OUT/com/nexuschat/server/ServerApp.class" ]; then
  echo "[2/3] Compiling sources..."
  mkdir -p "$OUT"
  CP_COMPILE="$GSON${PATHSEP}$BCRYPT${PATHSEP}$MYSQL${PATHSEP}$SLF4J${PATHSEP}$LOGBACK_CORE${PATHSEP}$LOGBACK_CLASSIC"
  find src/main/java -name "*.java" > "$OUT/sources.txt"
  javac -encoding UTF-8 \
    --module-path "$JFX_DIR/lib" \
    --add-modules javafx.controls,javafx.fxml \
    -cp "$CP_COMPILE" \
    -d "$OUT" \
    @"$OUT/sources.txt"
  cp -r src/main/resources/. "$OUT/"
  echo "  Compilation successful."
else
  echo "[2/3] Using existing compiled classes in out/"
fi

# ── 3. Launch server ───────────────────────────────────────────────────────────
echo "[3/3] Starting NexusChat server on port $PORT ..."
echo "      Press Ctrl+C to stop."
echo ""

CP_RUN="$OUT${PATHSEP}$GSON${PATHSEP}$BCRYPT${PATHSEP}$MYSQL${PATHSEP}$SLF4J${PATHSEP}$LOGBACK_CORE${PATHSEP}$LOGBACK_CLASSIC"

if command -v cygpath >/dev/null 2>&1; then
  OUT_WIN=$(cygpath -w "$OUT")
  GSON_WIN=$(cygpath -w "$GSON")
  BCRYPT_WIN=$(cygpath -w "$BCRYPT")
  MYSQL_WIN=$(cygpath -w "$MYSQL")
  SLF4J_WIN=$(cygpath -w "$SLF4J")
  LOGBACK_CORE_WIN=$(cygpath -w "$LOGBACK_CORE")
  LOGBACK_CLASSIC_WIN=$(cygpath -w "$LOGBACK_CLASSIC")
  CP_RUN="$OUT_WIN;$GSON_WIN;$BCRYPT_WIN;$MYSQL_WIN;$SLF4J_WIN;$LOGBACK_CORE_WIN;$LOGBACK_CLASSIC_WIN"
fi

exec java \
  -cp "$CP_RUN" \
  com.nexuschat.server.ServerApp "$PORT"
