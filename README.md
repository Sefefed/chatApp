# NexusChat — Modern, Professional Desktop Chat (JavaFX)

NexusChat is a JavaFX desktop chat application focused on a clean, professional UI and reliable real-time communication. This README highlights how to run the project and documents the UI/interaction philosophy used across the app so contributors can keep the experience consistent.

## Quick Start

Prerequisites

- Java 17+
- MySQL / MariaDB (default port 3306)

Run (basic)

```bash
# start server + client (interactive)
bash start.sh

# start server only
bash run-server.sh 9090

# start client only (interactive client launcher)
bash quick-run.sh
```

See `RUNNING.md` for more advanced deployment and troubleshooting steps.

## Features (high level)

- Secure user registration & authentication (BCrypt)
- Real-time messaging with persistence and optimistic local rendering
- Presence, typing indicators, read receipts
- Room management (public/private/invitations)
- File attachments and basic upload progress
- JavaFX-based desktop UI with light/dark themes and polished interactions

## 🏗️ Architecture

### Client-Server Model

```
┌─────────────┐         TCP/JSON         ┌─────────────┐
│   Client    │ ◄──────────────────────► │   Server    │
│  (JavaFX)   │    Packet Protocol       │  (Multi-    │
│             │                          │  threaded)  │
└─────────────┘                          └──────┬──────┘
                                                │
                                                ▼
                                         ┌─────────────┐
                                         │   MySQL/    │
                                         │  MariaDB    │
                                         └─────────────┘
```

### Package Structure

```
com.nexuschat
├── client
│   ├── controllers/      # JavaFX controllers
│   ├── models/          # Client-side models
│   ├── services/        # Client services
│   └── NetworkClient    # TCP client
├── server
│   ├── database/        # Database layer
│   ├── ServerApp        # Main server
│   ├── ClientHandler    # Per-client handler
│   ├── AuthManager      # Authentication
│   ├── MessageRouter    # Message routing
│   └── RoomService      # Room management
└── shared
    ├── packets/         # Packet definitions
    ├── protocols/       # Serialization
    ├── enums/          # Shared enums
    └── constants/      # Network constants
```

## Running options (quick)

Interactive menu (recommended):

```bash
bash start.sh
```

Manual (server/client):

```bash
bash run-server.sh 9090
bash quick-run.sh
```

## 🔍 Diagnostics

Run system diagnostics to check if everything is ready:

```bash
bash diagnose.sh
```

This checks:

- Java installation
- MySQL/MariaDB status
- Port availability
- Compiled classes
- Dependencies
- Database connection

## 📊 Database Schema

The application uses 6 tables:

1. **users** - User accounts and credentials
2. **messages** - Chat messages
3. **rooms** - Chat rooms
4. **room_members** - Room membership
5. **sessions** - Active sessions
6. **reactions** - Message reactions

Schema is auto-created on first server run.

## 🐛 Troubleshooting

### Port Already in Use

```bash
# Find process using port 9090
netstat -ano | grep :9090

# Kill the process
taskkill //F //PID <PID>
```

### Database Connection Failed

1. Verify XAMPP MySQL is running
2. Check port 3306 is not blocked
3. Verify credentials in DatabaseManager.java

### Client Stuck on "Connecting..."

1. Check server is running: `tail -f server.log`
2. Verify port 9090 is accessible
3. Check firewall settings
4. Review client terminal output for errors

### Compilation Errors

```bash
# Clean and rebuild
rm -rf out/
bash run-server.sh 9090
```

## 📝 Logging

### Server Logs

```bash
# View live logs
tail -f server.log

# View last 50 lines
tail -n 50 server.log
```

### Client Logs

Client logs appear in the terminal where you ran `quick-run.sh`.

### Log Levels

- **INFO**: Normal operations, packet flow
- **WARN**: Non-critical issues
- **ERROR**: Critical errors with stack traces

## 🧪 Testing

### Test Registration

1. Launch client
2. Click "Create Account" tab
3. Enter username and password
4. Click "Create Account"
5. Should see success message

### Test Login

1. Switch to "Sign In" tab
2. Enter credentials
3. Click "Sign In"
4. Dashboard should open

### Test Multi-User Chat

1. Run server
2. Run two clients
3. Register different users in each
4. Login both users
5. Send messages between them

## UI & Design Guidelines (keep these consistent)

Overview

- NexusChat follows a 3-panel professional layout: left navigation, center chat workspace, right info pane, with a top nav and status bar. Aim for a clean, consistent, and subtle motion-driven interface.

Color system (recommended)

- Background: `#0f172a`
- Panels: `#111827` (primary panel), `#1e293b` (secondary)
- Accent: `#3b82f6` (use for buttons, highlights)
- Success: `#22c55e`
- Danger: `#ef4444`
- Text primary: `#f8fafc`
- Text secondary: `#cbd5e1`
- Muted text: `#64748b`

Implementation hints (JavaFX)

- Use a central stylesheet: `src/main/resources/styles/dark-theme.css` and apply consistent class names for components (`.sidebar`, `.chat-header`, `.message-bubble`, `.input-area`).
- Prefer CSS-driven animations and JavaFX `Timeline` transitions for small motion (150–300ms).
- Use optimistic UI updates: render outgoing messages immediately with a `sending` state, then update delivery status when confirmed by server.

For contributors: keep new UI work focused in `src/main/resources/styles/` and `src/main/java/.../controllers` so behavior and style stay separate.

## 📚 Documentation

- **RUNNING.md** - Detailed running instructions
- **FIXES_APPLIED.md** - Bug fixes and improvements
- **CONTRIBUTING.md** - Development guidelines (coming soon)

## 🔐 Security

- ✅ BCrypt password hashing
- ✅ Session token authentication
- ✅ SQL injection prevention (prepared statements)
- ✅ Input validation
- ✅ Secure connection handling

## Future Enhancements

- End-to-end encryption
- Rich message search
- Media preview and gallery
- Voice / video calls (optional)
- Improved accessibility and i18n

## 📄 License

This project is for educational purposes.

## 👥 Credits

Built with:

- JavaFX 17
- Gson (JSON serialization)
- BCrypt (password hashing)
- MySQL/MariaDB (database)
- SLF4J + Logback (logging)

## 🆘 Support

If you encounter issues:

1. Run diagnostics: `bash diagnose.sh`
2. Check logs: `tail -f server.log`
3. Review FIXES_APPLIED.md for known issues
4. Check RUNNING.md for detailed instructions

## 🎯 Quick Commands Reference

```bash
# Start everything
bash start.sh

# Run diagnostics
bash diagnose.sh

# Start server
bash run-server.sh 9090

# Start client
bash quick-run.sh

# View logs
tail -f server.log

# Stop servers
pkill -f ServerApp

# Clean build
rm -rf out/
```

---

**NexusChat v1.0.0** — UI-focused baseline

If you'd like, I can also:

- update `dark-theme.css` to the recommended color palette (I already changed core colors here),
- adjust key JavaFX layouts to match the 3-panel layout, or
- add a short `DEVELOPMENT.md` listing UI component classes and CSS mapping.

Tell me which of those you'd like next.
