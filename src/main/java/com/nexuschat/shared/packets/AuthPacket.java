package com.nexuschat.shared.packets;

import com.nexuschat.shared.enums.PacketType;

/**
 * Carries login / register credentials or the server's auth response.
 */
public class AuthPacket extends Packet {

    private String username;
    private String password;   // plain-text only on the wire during login/register
    private String token;      // session token returned on success
    private String message;    // human-readable success / failure reason
    private String avatarUrl;  // optional, returned on LOGIN_SUCCESS

    public AuthPacket() { super(); }

    public AuthPacket(PacketType type) { super(type); }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String getUsername()              { return username; }
    public void   setUsername(String u)      { this.username = u; }

    public String getPassword()              { return password; }
    public void   setPassword(String p)      { this.password = p; }

    public String getToken()                 { return token; }
    public void   setToken(String t)         { this.token = t; }

    public String getMessage()               { return message; }
    public void   setMessage(String m)       { this.message = m; }

    public String getAvatarUrl()             { return avatarUrl; }
    public void   setAvatarUrl(String url)   { this.avatarUrl = url; }
}
