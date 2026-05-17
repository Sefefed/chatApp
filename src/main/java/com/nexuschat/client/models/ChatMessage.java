package com.nexuschat.client.models;

import com.nexuschat.shared.enums.MessageStatus;
import javafx.beans.property.*;

/**
 * JavaFX-observable model for a single chat message displayed in the UI.
 */
public class ChatMessage {

    private final LongProperty    messageId = new SimpleLongProperty();
    private final StringProperty  sender    = new SimpleStringProperty();
    private final StringProperty  content   = new SimpleStringProperty();
    private final StringProperty  timestamp = new SimpleStringProperty();
    private final BooleanProperty edited    = new SimpleBooleanProperty(false);
    private final ObjectProperty<MessageStatus> status =
            new SimpleObjectProperty<>(MessageStatus.SENT);
    private final StringProperty  replyToId = new SimpleStringProperty();
    private final StringProperty  reaction  = new SimpleStringProperty();

    public ChatMessage() {}

    public ChatMessage(long id, String sender, String content, String timestamp) {
        this.messageId.set(id);
        this.sender.set(sender);
        this.content.set(content);
        this.timestamp.set(timestamp);
    }

    // ── Properties ────────────────────────────────────────────────────────────

    public LongProperty    messageIdProperty() { return messageId; }
    public StringProperty  senderProperty()    { return sender; }
    public StringProperty  contentProperty()   { return content; }
    public StringProperty  timestampProperty() { return timestamp; }
    public BooleanProperty editedProperty()    { return edited; }
    public ObjectProperty<MessageStatus> statusProperty() { return status; }
    public StringProperty  replyToIdProperty() { return replyToId; }
    public StringProperty  reactionProperty()  { return reaction; }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public long          getMessageId()              { return messageId.get(); }
    public void          setMessageId(long id)       { messageId.set(id); }

    public String        getSender()                 { return sender.get(); }
    public void          setSender(String s)         { sender.set(s); }

    public String        getContent()                { return content.get(); }
    public void          setContent(String c)        { content.set(c); }

    public String        getTimestamp()              { return timestamp.get(); }
    public void          setTimestamp(String t)      { timestamp.set(t); }

    public boolean       isEdited()                  { return edited.get(); }
    public void          setEdited(boolean e)        { edited.set(e); }

    public MessageStatus getStatus()                 { return status.get(); }
    public void          setStatus(MessageStatus s)  { status.set(s); }

    public String        getReplyToId()              { return replyToId.get(); }
    public void          setReplyToId(String id)     { replyToId.set(id); }

    public String        getReaction()               { return reaction.get(); }
    public void          setReaction(String r)       { reaction.set(r); }
}
