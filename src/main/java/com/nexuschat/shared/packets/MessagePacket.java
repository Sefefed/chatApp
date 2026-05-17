package com.nexuschat.shared.packets;

import com.nexuschat.shared.enums.MessageStatus;
import com.nexuschat.shared.enums.PacketType;

/**
 * Carries a chat message (new, edit, delete, reaction).
 */
public class MessagePacket extends Packet {

    private long          messageId;
    private String        sender;
    private String        room;        // room name or DM room id
    private String        content;
    private MessageStatus status;
    private boolean       edited;
    private String        replyToId;   // optional: id of the message being replied to
    private String        reaction;    // emoji string, used for MESSAGE_REACTION

    public MessagePacket() { super(); }

    public MessagePacket(PacketType type) { super(type); }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public long          getMessageId()              { return messageId; }
    public void          setMessageId(long id)       { this.messageId = id; }

    public String        getSender()                 { return sender; }
    public void          setSender(String s)         { this.sender = s; }

    public String        getRoom()                   { return room; }
    public void          setRoom(String r)           { this.room = r; }

    public String        getContent()                { return content; }
    public void          setContent(String c)        { this.content = c; }

    public MessageStatus getStatus()                 { return status; }
    public void          setStatus(MessageStatus st) { this.status = st; }

    public boolean       isEdited()                  { return edited; }
    public void          setEdited(boolean e)        { this.edited = e; }

    public String        getReplyToId()              { return replyToId; }
    public void          setReplyToId(String id)     { this.replyToId = id; }

    public String        getReaction()               { return reaction; }
    public void          setReaction(String r)       { this.reaction = r; }
}
