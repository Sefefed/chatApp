package com.nexuschat.server;

/** Immutable data record representing a row in the {@code users} table. */
public record UserRecord(
        long   id,
        String username,
        String passwordHash,
        String avatarUrl,
        String status
) {}
