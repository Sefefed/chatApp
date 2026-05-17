#!/bin/bash
# NexusChat Diagnostic Script

echo "========================================="
echo "  NexusChat - System Diagnostics"
echo "========================================="
echo ""

# Check Java
echo "[1/6] Checking Java installation..."
if command -v java &> /dev/null; then
    JAVA_VERSION=$(java -version 2>&1 | head -n 1)
    echo "✓ Java found: $JAVA_VERSION"
else
    echo "✗ Java not found! Please install Java 17 or higher."
fi
echo ""

# Check MySQL/MariaDB
echo "[2/6] Checking MySQL/MariaDB..."
if netstat -an | grep -q ":3306.*LISTENING"; then
    echo "✓ MySQL/MariaDB is running on port 3306"
else
    echo "✗ MySQL/MariaDB not detected on port 3306"
    echo "  Please start XAMPP MySQL service"
fi
echo ""

# Check if port 9090 is available
echo "[3/6] Checking port 9090 availability..."
if netstat -an | grep -q ":9090.*LISTENING"; then
    echo "⚠ Port 9090 is already in use"
    echo "  Run: netstat -ano | grep :9090"
    echo "  Then: taskkill //F //PID <PID>"
else
    echo "✓ Port 9090 is available"
fi
echo ""

# Check compiled classes
echo "[4/6] Checking compiled classes..."
if [ -d "out/com/nexuschat" ]; then
    CLASS_COUNT=$(find out/com/nexuschat -name "*.class" | wc -l)
    echo "✓ Found $CLASS_COUNT compiled classes"
else
    echo "⚠ No compiled classes found"
    echo "  Classes will be compiled on first run"
fi
echo ""

# Check dependencies
echo "[5/6] Checking dependencies..."
DEPS_FOUND=0
DEPS_MISSING=0

for jar in .javafx/libs/*.jar .javafx/win-jars/*.jar; do
    if [ -f "$jar" ]; then
        ((DEPS_FOUND++))
    fi
done

if [ $DEPS_FOUND -gt 0 ]; then
    echo "✓ Found $DEPS_FOUND dependency JARs"
else
    echo "⚠ No dependency JARs found"
    echo "  Dependencies will be downloaded on first run"
fi
echo ""

# Check database connection
echo "[6/6] Checking database connection..."
if command -v mysql &> /dev/null; then
    if mysql -u root -h localhost -P 3306 -e "USE nexuschat; SHOW TABLES;" 2>/dev/null | grep -q "users"; then
        echo "✓ Database 'nexuschat' exists with tables"
        TABLE_COUNT=$(mysql -u root -h localhost -P 3306 -e "USE nexuschat; SHOW TABLES;" 2>/dev/null | wc -l)
        echo "  Found $((TABLE_COUNT - 1)) tables"
    else
        echo "⚠ Database 'nexuschat' not found or empty"
        echo "  Schema will be created on first server run"
    fi
else
    echo "⚠ MySQL client not found in PATH"
    echo "  Cannot verify database (but server can still connect)"
fi
echo ""

# Summary
echo "========================================="
echo "  Diagnostic Summary"
echo "========================================="
echo ""
echo "If all checks passed, you can run:"
echo "  bash run-all.sh"
echo ""
echo "If there are issues:"
echo "  1. Install Java 17+ if missing"
echo "  2. Start XAMPP MySQL if not running"
echo "  3. Stop any process using port 9090"
echo ""
echo "For detailed logs, check:"
echo "  - server.log (server output)"
echo "  - Terminal output (client output)"
echo ""
