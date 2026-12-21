package com.suiyetr.customskincape.client;

/** Whether the local player wants their skin/cape broadcast to the server. */
public final class ShareState {

    private static boolean enabled;

    private ShareState() {
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }
}
