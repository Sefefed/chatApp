package com.nexuschat.shared.packets;

import com.nexuschat.shared.enums.PacketType;

/** Signals that a user started or stopped typing in a room. */
public class TypingPacket extends Packet {

    private String username;
    private String room;

    public TypingPacket() { super(); }

    public TypingPacket(PacketType type) { super(type); }

    public String getUsername()           { return username; }
    public void   setUsername(String u)   { this.username = u; }

    public String getRoom()               { return room; }
    public void   setRoom(String r)       { this.room = r; }
}
