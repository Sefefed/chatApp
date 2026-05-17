package com.nexuschat.shared.constants;

/** Central place for all network-related constants. */
public final class NetworkConstants {

    private NetworkConstants() {}

    /** Default server host. */
    public static final String DEFAULT_HOST = "localhost";

    /** Default server port. */
    public static final int DEFAULT_PORT = 9090;

    /** Heartbeat interval in milliseconds. */
    public static final long HEARTBEAT_INTERVAL_MS = 15_000L;

    /** How long to wait before declaring a connection dead (ms). */
    public static final long CONNECTION_TIMEOUT_MS = 45_000L;

    /** Maximum reconnect attempts before giving up. */
    public static final int MAX_RECONNECT_ATTEMPTS = 5;

    /** Delay between reconnect attempts (ms). */
    public static final long RECONNECT_DELAY_MS = 3_000L;

    /** Maximum allowed file upload size in bytes (50 MB). */
    public static final long MAX_FILE_SIZE_BYTES = 50L * 1024 * 1024;

    /** Chunk size for file transfers (64 KB). */
    public static final int FILE_CHUNK_SIZE = 64 * 1024;

    /** Maximum message length in characters. */
    public static final int MAX_MESSAGE_LENGTH = 4_000;

    /** Thread pool size for the server's client handler executor. */
    public static final int SERVER_THREAD_POOL_SIZE = 100;
}
