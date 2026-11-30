package com.magicboom.gametest;

/**
 * Switches for the stand-in claim mod each loader's GameTest class registers: while a switch is on,
 * that loader's block permission event is refused, as a claim mod would refuse it inside a claim.
 * Tests turn a switch on and off around one synchronous cast.
 */
public final class ClaimDenial {
    // Refuse using (right-clicking) blocks.
    public static volatile boolean use;
    // Refuse placing blocks (NeoForge only; Fabric has no place event).
    public static volatile boolean place;

    private ClaimDenial() {
    }
}
