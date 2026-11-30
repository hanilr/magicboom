package com.magicboom.client;

/**
 * Geometry of the wand's radial menu: three 120-degree segments around the screen centre, slot 0
 * at the top, slot 1 lower right, slot 2 lower left. Pure math, so it is unit tested.
 */
public final class RadialLayout {
    /**
     * Distance from the centre, in GUI pixels, inside which the pointer selects nothing.
     */
    public static final int DEAD_ZONE = 16;

    private static final int SLOTS = 3;
    private static final double SEGMENT_DEGREES = 360.0 / SLOTS;

    private RadialLayout() {
    }

    /**
     * The slot under a pointer offset from the centre (screen y grows downward), or -1 inside the
     * dead zone.
     */
    public static int segment(double dx, double dy) {
        if (Math.hypot(dx, dy) < DEAD_ZONE) {
            return -1;
        }
        // Clockwise from straight up, 0-360.
        double angle = Math.toDegrees(Math.atan2(dx, -dy));
        if (angle < 0) {
            angle += 360.0;
        }
        return (int) Math.floor((angle + SEGMENT_DEGREES / 2) / SEGMENT_DEGREES) % SLOTS;
    }

    /**
     * Horizontal offset of a slot's label from the centre at the given radius.
     */
    public static int labelX(int slot, int radius) {
        return (int) Math.round(Math.sin(Math.toRadians(slot * SEGMENT_DEGREES)) * radius);
    }

    /**
     * Vertical offset of a slot's label from the centre at the given radius.
     */
    public static int labelY(int slot, int radius) {
        return (int) Math.round(-Math.cos(Math.toRadians(slot * SEGMENT_DEGREES)) * radius);
    }
}
