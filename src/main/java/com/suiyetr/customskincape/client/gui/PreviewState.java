package com.suiyetr.customskincape.client.gui;

/** Shared spin angle so the pause-menu model and the library preview both rotate. */
public final class PreviewState {

    private static float angle = 200.0F;
    private static boolean autoRotate = true;

    private PreviewState() {
    }

    public static void tick() {
        if (autoRotate) {
            angle += 3.0F;
            if (angle > 360.0F) {
                angle -= 360.0F;
            }
        }
    }

    public static float angle() {
        return angle;
    }

    public static void drag(float deltaX) {
        angle += deltaX * 2.0F;
        if (angle > 360.0F) {
            angle -= 360.0F;
        }
        if (angle < 0.0F) {
            angle += 360.0F;
        }
    }

    public static void setAutoRotate(boolean value) {
        autoRotate = value;
    }

    public static boolean autoRotate() {
        return autoRotate;
    }
}
