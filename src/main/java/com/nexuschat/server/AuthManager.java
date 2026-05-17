package com.nexuschat.server;

import com.nexuschat.server.database.DatabaseManager;
import com.nexuschat.server.database.UserRepository;
import com.nexuschat.shared.constants.AppConstants;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles registration, login, and session tokens.
 *
 * Automatically uses MySQL when the database is reachable.
 * Falls back to an in-memory store when it is not, so the server
 * still works during development without a running database.
 */
public class AuthManager {

    private static final Logger LOG = LoggerFactory.getLogger(AuthManager.class);

    private final UserRepository userRepo = new UserRepository();
    private final boolean        dbAvailable;

    // ── In-memory fallback (used when DB is offline) ──────────────────────────
    /** username → BCrypt hash */
    private final ConcurrentHashMap<String, String> memUsers  = new ConcurrentHashMap<>();
    /** token → username */
    private final ConcurrentHashMap<String, String> memTokens = new ConcurrentHashMap<>();

    public AuthManager() {
        dbAvailable = DatabaseManager.getInstance().isAvailable();
        if (dbAvailable) {
            LOG.info("AuthManager: using MySQL persistence");
        } else {
            LOG.warn("AuthManager: database unavailable — using in-memory store (data will not persist)");
        }
    }

    // ── Register ──────────────────────────────────────────────────────────────

    public AuthResult register(String username, String plainPassword) {
        // Validate input
        if (username == null || username.isBlank())
            return AuthResult.failure("Username cannot be empty");
        if (username.length() > AppConstants.MAX_USERNAME_LENGTH)
            return AuthResult.failure("Username too long (max " + AppConstants.MAX_USERNAME_LENGTH + " chars)");
        if (plainPassword == null || plainPassword.length() < AppConstants.MIN_PASSWORD_LENGTH)
            return AuthResult.failure("Password must be at least " + AppConstants.MIN_PASSWORD_LENGTH + " characters");
        if (!username.matches("[a-zA-Z0-9_\\-]+"))
            return AuthResult.failure("Username may only contain letters, numbers, _ and -");

        if (dbAvailable) {
            if (userRepo.usernameExists(username))
                return AuthResult.failure("Username already taken");
            boolean ok = userRepo.createUser(username, plainPassword);
            return ok ? AuthResult.success(null) : AuthResult.failure("Database error — try again");
        } else {
            if (memUsers.containsKey(username))
                return AuthResult.failure("Username already taken");
            memUsers.put(username, BCrypt.hashpw(plainPassword, BCrypt.gensalt(12)));
            return AuthResult.success(null);
        }
    }

    // ── Login ─────────────────────────────────────────────────────────────────

    public AuthResult login(String username, String plainPassword) {
        if (username == null || plainPassword == null)
            return AuthResult.failure("Credentials required");

        boolean valid;

        if (dbAvailable) {
            Optional<UserRecord> user = userRepo.findByUsername(username);
            if (user.isEmpty()) return AuthResult.failure("Invalid username or password");
            valid = BCrypt.checkpw(plainPassword, user.get().passwordHash());
            if (valid) userRepo.updateStatus(username, "ONLINE");
        } else {
            String hash = memUsers.get(username);
            if (hash == null) return AuthResult.failure("Invalid username or password");
            valid = BCrypt.checkpw(plainPassword, hash);
        }

        if (!valid) return AuthResult.failure("Invalid username or password");

        String token = UUID.randomUUID().toString();
        memTokens.put(token, username);
        LOG.info("User logged in: {}", username);
        return AuthResult.success(token);
    }

    // ── Logout ────────────────────────────────────────────────────────────────

    public void logout(String username, String token) {
        memTokens.remove(token);
        if (dbAvailable) userRepo.updateStatus(username, "OFFLINE");
    }

    // ── Token validation ──────────────────────────────────────────────────────

    public boolean validateToken(String token) {
        return token != null && memTokens.containsKey(token);
    }

    // ── Result record ─────────────────────────────────────────────────────────

    public record AuthResult(boolean success, String token, String reason) {
        static AuthResult success(String token) { return new AuthResult(true, token, null); }
        static AuthResult failure(String reason) { return new AuthResult(false, null, reason); }
    }
}
