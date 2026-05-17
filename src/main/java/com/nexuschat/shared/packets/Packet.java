package com.nexuschat.shared.packets;

import com.nexuschat.shared.enums.PacketType;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Base packet transmitted over the wire as a JSON string.
 * Every packet has a type and a timestamp; subclasses carry the payload.
 */
public class Packet implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private PacketType type;
    private String     timestamp;

    public Packet() {
        this.timestamp = LocalDateTime.now().format(FMT);
    }

    public Packet(PacketType type) {
        this();
        this.type = type;
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public PacketType getType()                  { return type; }
    public void       setType(PacketType type)   { this.type = type; }

    public String     getTimestamp()             { return timestamp; }
    public void       setTimestamp(String ts)    { this.timestamp = ts; }

    @Override
    public String toString() {
        return "Packet{type=" + type + ", ts=" + timestamp + "}";
    }
}
