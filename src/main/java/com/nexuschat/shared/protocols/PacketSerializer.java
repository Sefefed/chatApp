package com.nexuschat.shared.protocols;

import com.google.gson.*;
import com.nexuschat.shared.enums.PacketType;
import com.nexuschat.shared.packets.*;

/**
 * Serializes and deserializes {@link Packet} objects to/from JSON strings.
 *
 * <p>A {@code "type"} discriminator field is embedded in every JSON object so
 * the correct subclass can be reconstructed on the receiving end.
 */
public final class PacketSerializer {

    private static final Gson GSON = new GsonBuilder()
            .serializeNulls()
            .create();

    private PacketSerializer() {}

    /** Serialize any Packet subclass to a JSON string. */
    public static String serialize(Packet packet) {
        return GSON.toJson(packet);
    }

    /**
     * Deserialize a JSON string into the appropriate Packet subclass.
     * The {@code "type"} field in the JSON drives the dispatch.
     */
    public static Packet deserialize(String json) {
        if (json == null || json.trim().isEmpty()) {
            throw new IllegalArgumentException("Cannot deserialize null or empty JSON");
        }
        
        try {
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            
            if (!obj.has("type")) {
                throw new IllegalArgumentException("Packet JSON missing 'type' field: " + json);
            }
            
            String typeStr = obj.get("type").getAsString();
            PacketType type;
            
            try {
                type = PacketType.valueOf(typeStr);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Unknown packet type: " + typeStr, e);
            }

            Packet packet = switch (type) {
                case LOGIN, LOGIN_SUCCESS, LOGIN_FAILURE,
                     REGISTER, REGISTER_SUCCESS, REGISTER_FAILURE,
                     LOGOUT                                         -> GSON.fromJson(obj, AuthPacket.class);

                case MESSAGE, MESSAGE_EDIT, MESSAGE_DELETE,
                     MESSAGE_REACTION, MESSAGE_HISTORY              -> GSON.fromJson(obj, MessagePacket.class);

                case TYPING_START, TYPING_STOP                     -> GSON.fromJson(obj, TypingPacket.class);

                case USER_ONLINE, USER_OFFLINE,
                     USER_STATUS_CHANGE                             -> GSON.fromJson(obj, PresencePacket.class);

                case ROOM_CREATE, ROOM_JOIN, ROOM_LEAVE,
                     ROOM_LIST, ROOM_MEMBERS, ROOM_INVITE           -> GSON.fromJson(obj, RoomPacket.class);

                case FILE_UPLOAD_REQUEST, FILE_UPLOAD_CHUNK,
                     FILE_UPLOAD_COMPLETE, FILE_DOWNLOAD_REQUEST,
                     FILE_DOWNLOAD_CHUNK                            -> GSON.fromJson(obj, FilePacket.class);

                case ERROR                                          -> GSON.fromJson(obj, ErrorPacket.class);

                case HEARTBEAT, HEARTBEAT_ACK                       -> GSON.fromJson(obj, Packet.class);

                default                                             -> GSON.fromJson(obj, Packet.class);
            };
            
            // Ensure the type is set (in case GSON didn't populate it)
            if (packet.getType() == null) {
                packet.setType(type);
            }
            
            return packet;
        } catch (JsonSyntaxException e) {
            throw new RuntimeException("Invalid JSON syntax: " + json, e);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize packet: " + json + " - " + e.getMessage(), e);
        }
    }
}
