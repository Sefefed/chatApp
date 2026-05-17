#!/usr/bin/env bash
# ═══════════════════════════════════════════════════════════════════════════════
# NexusChat — quick-run.sh
# Compiles and launches the CLIENT without Gradle.
# Usage:  bash quick-run.sh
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

# ── JavaFX SDK location ────────────────────────────────────────────────────────
JFX_DIR="$ROOT/.javafx/javafx-sdk-17.0.17"
JFX_WIN="$ROOT/.javafx/win-jars"

# ── Dependency jars ────────────────────────────────────────────────────────────
LIBS="$ROOT/.javafx/libs"
GSON="$LIBS/gson-2.11.0.jar"
BCRYPT="$LIBS/jbcrypt-0.4.jar"
MYSQL="$LIBS/mysql-connector-j-8.0.33.jar"
SLF4J="$LIBS/slf4j-api-2.0.13.jar"
LOGBACK_CORE="$LIBS/logback-core-1.5.6.jar"
LOGBACK_CLASSIC="$LIBS/logback-classic-1.5.6.jar"

OUT="$ROOT/out"
SOURCES_FILE="$OUT/sources.txt"

# ── Maven Central base URL ─────────────────────────────────────────────────────
MVN="https://repo1.maven.org/maven2"

# ── Helper: download a jar if it doesn't exist ────────────────────────────────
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

# ── 1. Download missing dependencies ──────────────────────────────────────────
echo "[1/4] Checking dependencies..."
mkdir -p "$LIBS" "$JFX_WIN"

download "$GSON"           "$MVN/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar"
download "$BCRYPT"         "$MVN/org/mindrot/jbcrypt/0.4/jbcrypt-0.4.jar"
download "$MYSQL"          "$MVN/com/mysql/mysql-connector-j/8.0.33/mysql-connector-j-8.0.33.jar"
download "$SLF4J"          "$MVN/org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar"
download "$LOGBACK_CORE"   "$MVN/ch/qos/logback/logback-core/1.5.6/logback-core-1.5.6.jar"
download "$LOGBACK_CLASSIC" "$MVN/ch/qos/logback/logback-classic/1.5.6/logback-classic-1.5.6.jar"

# JavaFX Windows platform jars (needed for Glass/Prism on Windows)
JFX_VER="17.0.17"
JFX_MVN="$MVN/org/openjfx"
download "$JFX_WIN/javafx-base-$JFX_VER-win.jar"     "$JFX_MVN/javafx-base/$JFX_VER/javafx-base-$JFX_VER-win.jar"
download "$JFX_WIN/javafx-graphics-$JFX_VER-win.jar"  "$JFX_MVN/javafx-graphics/$JFX_VER/javafx-graphics-$JFX_VER-win.jar"
download "$JFX_WIN/javafx-controls-$JFX_VER-win.jar"  "$JFX_MVN/javafx-controls/$JFX_VER/javafx-controls-$JFX_VER-win.jar"
download "$JFX_WIN/javafx-fxml-$JFX_VER-win.jar"      "$JFX_MVN/javafx-fxml/$JFX_VER/javafx-fxml-$JFX_VER-win.jar"

# ── 2. Compile ─────────────────────────────────────────────────────────────────
# Compilation block
echo "[2/4] Compiling sources (skips if existing compiled classes found)..."
# Skip expensive compile if classes already exist (useful for quick runs)
if [ ! -d "$OUT" ] || [ ! -f "$OUT/com/nexuschat/client/ClientApp.class" ]; then
  mkdir -p "$OUT"

  # Build classpath for compilation
  CP_COMPILE="$(cygpath -w "$GSON")${PATHSEP}$(cygpath -w "$BCRYPT")${PATHSEP}$(cygpath -w "$MYSQL")${PATHSEP}$(cygpath -w "$SLF4J")${PATHSEP}$(cygpath -w "$LOGBACK_CORE")${PATHSEP}$(cygpath -w "$LOGBACK_CLASSIC")"

  # Collect all .java files
  find src/main/java -name "*.java" > "$SOURCES_FILE"
  javac -encoding UTF-8 \
    --module-path "$JFX_DIR/lib" \
    --add-modules javafx.controls,javafx.fxml \
    -cp "$CP_COMPILE" \
    -d "$OUT" \
    @"$SOURCES_FILE"

else
  echo "  Using existing compiled classes in out/"
fi

# ── 3. Copy resources ──────────────────────────────────────────────────────────
echo "[3/4] Copying resources..."
if [ -d "src/main/resources" ]; then
  cp -r src/main/resources/. "$OUT/"
fi

# ── 4. Launch client ───────────────────────────────────────────────────────────
echo "[4/4] Launching NexusChat client..."

# Build module path and classpath
MODULE_PATH="$JFX_DIR/lib${PATHSEP}$JFX_WIN"
CP_RUN="$OUT${PATHSEP}$GSON${PATHSEP}$(cygpath -w "$BCRYPT")${PATHSEP}$(cygpath -w "$MYSQL")${PATHSEP}$(cygpath -w "$SLF4J")${PATHSEP}$(cygpath -w "$LOGBACK_CORE")${PATHSEP}$(cygpath -w "$LOGBACK_CLASSIC")"

# Convert paths for Windows if running under MSYS/Git Bash
if command -v cygpath >/dev/null 2>&1; then
  JFX_LIB_WIN=$(cygpath -w "$JFX_DIR/lib")
  JFX_WIN_WIN=$(cygpath -w "$JFX_WIN")
  OUT_WIN=$(cygpath -w "$OUT")
  GSON_WIN=$(cygpath -w "$GSON")
  BCRYPT_WIN=$(cygpath -w "$BCRYPT")
  MYSQL_WIN=$(cygpath -w "$MYSQL")
  SLF4J_WIN=$(cygpath -w "$SLF4J")
  LOGBACK_CORE_WIN=$(cygpath -w "$LOGBACK_CORE")
  LOGBACK_CLASSIC_WIN=$(cygpath -w "$LOGBACK_CLASSIC")
  MODULE_PATH="$JFX_LIB_WIN;$JFX_WIN_WIN"
  CP_RUN="$OUT_WIN;$GSON_WIN;$BCRYPT_WIN;$MYSQL_WIN;$SLF4J_WIN;$LOGBACK_CORE_WIN;$LOGBACK_CLASSIC_WIN"
fi

exec java \
  --module-path "$MODULE_PATH" \
  --add-modules javafx.graphics,javafx.controls,javafx.fxml \
  -Djava.library.path="$JFX_DIR/bin" \
  -Dprism.order=sw \
  -cp "$CP_RUN" \
  com.nexuschat.client.ClientApp
