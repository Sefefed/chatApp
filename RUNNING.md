# NexusChat - Running Instructions

## Prerequisites

1. **Java 17 or higher** installed
2. **XAMPP** with MariaDB/MySQL running on port 3306
3. **Git Bash** (for running bash scripts on Windows)

## Database Setup

1. Start XAMPP and ensure MySQL/MariaDB is running
2. The database `nexuschat` should already exist with all tables
3. If not, the server will auto-create the schema on first run

## Running the Application

### Option 1: Run Everything at Once (Recommended)

Open Git Bash and run:

```bash
bash run-all.sh
```

This will:
- Start the server on port 9090 in the background
- Wait for server initialization
- Launch the client GUI

### Option 2: Run Server and Client Separately

**Terminal 1 - Start Server:**
```bash
bash run-server.sh 9090
```

Wait until you see:
```
Server listening on port 9090
Database connection established
```

**Terminal 2 - Start Client:**
```bash
bash quick-run.sh
```

### Option 3: Run Multiple Clients for Testing

**Terminal 1 - Server:**
```bash
bash run-server.sh 9090
```

**Terminal 2 - Client 1:**
```bash
bash quick-run.sh
```

**Terminal 3 - Client 2:**
```bash
bash quick-run.sh
```

## Troubleshooting

### Port Already in Use

If you see "Address already in use" error:

```bash
# Find the process using port 9090
netstat -ano | grep :9090

# Kill the process (replace <PID> with actual PID)
taskkill //F //PID <PID>
```

### Database Connection Failed

1. Verify XAMPP MySQL is running
2. Check database credentials in `src/main/java/com/nexuschat/server/database/DatabaseManager.java`
3. Default settings:
   - Host: localhost
   - Port: 3306
   - Database: nexuschat
   - User: root
   - Password: (empty)

### Client Stuck on "Connecting..."

Check the logs:

**Server logs:**
```bash
tail -f server.log
```

**Client logs:**
Look for errors in the terminal where you ran `quick-run.sh`

The logs will show:
- Packet serialization/deserialization
- Login attempts
- Connection status
- Any errors

### Compilation Errors

If you get compilation errors, clean and rebuild:

```bash
# Remove compiled classes
rm -rf out/

# Run the server (will recompile)
bash run-server.sh 9090
```

## Testing the Application

1. **Register a new account:**
   - Click "Create Account" tab
   - Enter username and password
   - Click "Create Account"
   - You should see "Account created! You can now log in."

2. **Login:**
   - Switch to "Sign In" tab
   - Enter your credentials
   - Click "Sign In"
   - Dashboard should open

3. **Test with multiple users:**
   - Run two clients
   - Register and login with different users
   - Send messages between them

## Default Connection Settings

- **Host:** localhost
- **Port:** 9090

You can change these in the login screen before connecting.

## Stopping the Application

### Stop Client
- Close the GUI window, or
- Press Ctrl+C in the terminal

### Stop Server
```bash
# If running in foreground
Press Ctrl+C

# If running in background
pkill -f ServerApp

# Or kill specific PID
kill <SERVER_PID>
```

## Log Files

- **Server logs:** `server.log` (if using run-all.sh)
- **Client logs:** Terminal output where quick-run.sh was run

## Features to Test

✅ User registration and login
✅ Real-time messaging
✅ Multiple concurrent users
✅ Typing indicators
✅ User presence (online/offline)
✅ Room management
✅ Message persistence
✅ Secure password hashing (BCrypt)
✅ Automatic reconnection
✅ Heartbeat monitoring

## UI Features

- **Premium dark theme** with glassmorphism effects
- **Gradient animations** on buttons and inputs
- **Smooth transitions** and hover effects
- **Responsive design** with minimum window size
- **Professional typography** with custom fonts
- **Glowing effects** on focused elements

## Known Issues

- If the client crashes on login, check server logs for packet serialization errors
- First-time database connection may take a few seconds
- Windows Defender may flag the application - this is a false positive

## Need Help?

Check the logs first - they contain detailed information about what's happening:
- Connection status
- Packet transmission
- Authentication attempts
- Database queries
- Error messages

All logs use SLF4J with Logback for structured logging.
