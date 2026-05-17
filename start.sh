#!/bin/bash
# NexusChat - Quick Start Script

clear
echo "╔════════════════════════════════════════╗"
echo "║                                        ║"
echo "║          NexusChat v1.0.0              ║"
echo "║   Enterprise Real-Time Chat Platform   ║"
echo "║                                        ║"
echo "╚════════════════════════════════════════╝"
echo ""

# Run diagnostics first
echo "Running system diagnostics..."
echo ""
bash diagnose.sh

echo ""
echo "╔════════════════════════════════════════╗"
echo "║         Choose an option:              ║"
echo "╚════════════════════════════════════════╝"
echo ""
echo "  1) Start Server + Client (Recommended)"
echo "  2) Start Server Only"
echo "  3) Start Client Only"
echo "  4) Run Diagnostics Again"
echo "  5) View Server Logs"
echo "  6) Stop All Servers"
echo "  7) Exit"
echo ""
read -p "Enter your choice [1-7]: " choice

case $choice in
    1)
        echo ""
        echo "Starting server and client..."
        bash run-all.sh
        ;;
    2)
        echo ""
        echo "Starting server on port 9090..."
        bash run-server.sh 9090
        ;;
    3)
        echo ""
        echo "Starting client..."
        bash quick-run.sh
        ;;
    4)
        echo ""
        bash diagnose.sh
        echo ""
        read -p "Press Enter to continue..."
        bash start.sh
        ;;
    5)
        echo ""
        if [ -f "server.log" ]; then
            echo "=== Last 50 lines of server.log ==="
            tail -n 50 server.log
            echo ""
            echo "=== End of log ==="
            echo ""
            read -p "Press Enter to continue..."
            bash start.sh
        else
            echo "No server.log file found."
            echo "Server hasn't been started yet."
            echo ""
            read -p "Press Enter to continue..."
            bash start.sh
        fi
        ;;
    6)
        echo ""
        echo "Stopping all NexusChat servers..."
        pkill -f "ServerApp" 2>/dev/null && echo "✓ Servers stopped" || echo "No servers running"
        
        # Also try to kill by port
        if netstat -an | grep -q ":9090.*LISTENING"; then
            echo "Attempting to free port 9090..."
            PID=$(netstat -ano | grep ":9090.*LISTENING" | awk '{print $5}' | head -n 1)
            if [ ! -z "$PID" ]; then
                taskkill //F //PID $PID 2>/dev/null
                echo "✓ Port 9090 freed"
            fi
        fi
        
        echo ""
        read -p "Press Enter to continue..."
        bash start.sh
        ;;
    7)
        echo ""
        echo "Goodbye!"
        exit 0
        ;;
    *)
        echo ""
        echo "Invalid choice. Please try again."
        sleep 2
        bash start.sh
        ;;
esac
