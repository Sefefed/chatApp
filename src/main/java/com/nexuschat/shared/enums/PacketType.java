package com.nexuschat.shared.enums;

/**
 * All packet types exchanged between client and server.
 */
public enum PacketType {
    // ── Authentication ────────────────────────────────────────────────────────
    LOGIN,
    LOGIN_SUCCESS,
    LOGIN_FAILURE,
    REGISTER,
    REGISTER_SUCCESS,
    REGISTER_FAILURE,
    LOGOUT,

    // ── Messaging ─────────────────────────────────────────────────────────────
    MESSAGE,           // new chat message
    MESSAGE_EDIT,      // edit an existing message
    MESSAGE_DELETE,    // delete a message
    MESSAGE_REACTION,  // add/remove emoji reaction
    MESSAGE_HISTORY,   // bulk history response

    // ── Typing indicators ─────────────────────────────────────────────────────
    TYPING_START,
    TYPING_STOP,

    // ── Read receipts ─────────────────────────────────────────────────────────
    READ_RECEIPT,

    // ── Presence ──────────────────────────────────────────────────────────────
    USER_ONLINE,
    USER_OFFLINE,
    USER_STATUS_CHANGE,

    // ── Rooms / Groups ────────────────────────────────────────────────────────
    ROOM_CREATE,
    ROOM_JOIN,
    ROOM_LEAVE,
    ROOM_LIST,
    ROOM_MEMBERS,
    ROOM_INVITE,

    // ── File transfer ─────────────────────────────────────────────────────────
    FILE_UPLOAD_REQUEST,
    FILE_UPLOAD_CHUNK,
    FILE_UPLOAD_COMPLETE,
    FILE_DOWNLOAD_REQUEST,
    FILE_DOWNLOAD_CHUNK,

    // ── Connection management ─────────────────────────────────────────────────
    HEARTBEAT,
    HEARTBEAT_ACK,
    ERROR,
    SERVER_INFO
}
