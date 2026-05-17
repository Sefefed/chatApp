package com.nexuschat.shared.packets;

import com.nexuschat.shared.enums.PacketType;

/** Carries an error code and human-readable message from server to client. */
public class ErrorPacket extends Packet {

    private int    code;
    private String message;

    public ErrorPacket() { super(PacketType.ERROR); }

    public ErrorPacket(int code, String message) {
        super(PacketType.ERROR);
        this.code    = code;
        this.message = message;
    }

    public int    getCode()              { return code; }
    public void   setCode(int c)         { this.code = c; }

    public String getMessage()           { return message; }
    public void   setMessage(String m)   { this.message = m; }
}
