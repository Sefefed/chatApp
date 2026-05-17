package com.nexuschat.shared.packets;

import com.nexuschat.shared.enums.PacketType;

import java.util.List;

/**
 * Carries room / group management data.
 */
public class RoomPacket extends Packet {

    private String       roomName;
    private String       description;
    private String       requester;       // username performing the action
    private List<String> members;         // member list (for ROOM_MEMBERS response)
    private List<String> rooms;           // room list (for ROOM_LIST response)
    private String       invitedUser;     // for ROOM_INVITE

    public RoomPacket() { super(); }

    public RoomPacket(PacketType type) { super(type); }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String       getRoomName()                  { return roomName; }
    public void         setRoomName(String n)          { this.roomName = n; }

    public String       getDescription()               { return description; }
    public void         setDescription(String d)       { this.description = d; }

    public String       getRequester()                 { return requester; }
    public void         setRequester(String r)         { this.requester = r; }

    public List<String> getMembers()                   { return members; }
    public void         setMembers(List<String> m)     { this.members = m; }

    public List<String> getRooms()                     { return rooms; }
    public void         setRooms(List<String> r)       { this.rooms = r; }

    public String       getInvitedUser()               { return invitedUser; }
    public void         setInvitedUser(String u)       { this.invitedUser = u; }
}
