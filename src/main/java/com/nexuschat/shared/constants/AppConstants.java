package com.nexuschat.shared.constants;

/** Application-wide constants. */
public final class AppConstants {

    private AppConstants() {}

    public static final String APP_NAME    = "NexusChat";
    public static final String APP_VERSION = "1.0.0";

    /** Global / lobby room name. */
    public static final String GLOBAL_ROOM = "General";

    /** Prefix for direct-message room IDs. */
    public static final String DM_PREFIX = "dm_";

    /** Date-time format used in packets. */
    public static final String DATETIME_FORMAT = "yyyy-MM-dd'T'HH:mm:ss";

    /** Maximum username length. */
    public static final int MAX_USERNAME_LENGTH = 32;

    /** Minimum password length. */
    public static final int MIN_PASSWORD_LENGTH = 6;
}
