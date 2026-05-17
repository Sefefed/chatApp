package com.nexuschat.shared.packets;

import com.nexuschat.shared.enums.PacketType;
import com.nexuschat.shared.enums.UserStatus;

/**
 * Carries user presence / status information.
 */
public class PresencePacket extends Packet {

    private String     username;
    private UserStatus status;
    private String     lastSeen;   // ISO datetime string

    public PresencePacket() { super(); }

    public PresencePacket(PacketType type) { super(type); }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String     getUsername()              { return username; }
    public void       setUsername(String u)      { this.username = u; }

    public UserStatus getStatus()                { return status; }
    public void       setStatus(UserStatus s)    { this.status = s; }

    public String     getLastSeen()              { return lastSeen; }
    public void       setLastSeen(String ls)     { this.lastSeen = ls; }
}
