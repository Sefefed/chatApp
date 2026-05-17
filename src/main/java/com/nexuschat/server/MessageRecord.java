package com.nexuschat.server;

/** Immutable data record representing a row in the {@code messages} table. */
public record MessageRecord(
        long    id,
        String  sender,
        String  room,
        String  content,
        String  sentAt,
        boolean edited
) {}
