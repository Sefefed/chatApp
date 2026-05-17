package com.nexuschat.client.models;

/**
 * Holds the currently authenticated user's session data.
 * Singleton — cleared on logout.
 */
public class UserSession {

    private static UserSession instance;

    public static synchronized UserSession getInstance() {
        if (instance == null) instance = new UserSession();
        return instance;
    }

    private String username;
    private String token;
    private String avatarUrl;
    private String currentRoom;

    private UserSession() {}

    public void login(String username, String token, String avatarUrl) {
        this.username  = username;
        this.token     = token;
        this.avatarUrl = avatarUrl;
    }

    public void logout() {
        username    = null;
        token       = null;
        avatarUrl   = null;
        currentRoom = null;
    }

    public boolean isLoggedIn() { return username != null; }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String getUsername()              { return username; }
    public String getToken()                 { return token; }
    public String getAvatarUrl()             { return avatarUrl; }
    public void   setAvatarUrl(String url)   { this.avatarUrl = url; }
    public String getCurrentRoom()           { return currentRoom; }
    public void   setCurrentRoom(String r)   { this.currentRoom = r; }
}
