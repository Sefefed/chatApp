#!/bin/bash
# NexusChat - Run Server and Client
# This script starts the server and then the client

echo "========================================="
echo "  NexusChat - Starting Application"
echo "========================================="
echo ""

# Check if server is already running
if lsof -Pi :9090 -sTCP:LISTEN -t >/dev/null 2>&1 ; then
    echo "[WARNING] Port 9090 is already in use!"
    echo "Please stop the existing server first:"
    echo "  netstat -ano | grep :9090"
    echo "  taskkill //F //PID <PID>"
    echo ""
    read -p "Press Enter to continue anyway or Ctrl+C to exit..."
fi

# Start server in background
echo "[1/2] Starting NexusChat server on port 9090..."
bash run-server.sh 9090 > server.log 2>&1 &
SERVER_PID=$!
echo "Server PID: $SERVER_PID"
echo "Server logs: tail -f server.log"
echo ""

# Wait for server to start
echo "Waiting for server to initialize..."
sleep 3

# Check if server is running
if ! ps -p $SERVER_PID > /dev/null 2>&1; then
    echo "[ERROR] Server failed to start! Check server.log for details."
    cat server.log
    exit 1
fi

echo "[2/2] Starting NexusChat client..."
echo ""
bash quick-run.sh

echo ""
echo "========================================="
echo "  Application closed"
echo "========================================="
echo ""
echo "To stop the server:"
echo "  kill $SERVER_PID"
echo "  or: pkill -f ServerApp"
