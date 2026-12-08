package com.magicboom.mana;

/**
 * One online player's live mana, plus the bookkeeping that decides when the value is sent to the
 * client and when it is written back to the saved data. It holds no Minecraft objects, so the
 * rules are covered by unit tests; {@link ManaService} owns one tracker per online player.
 */
public final class ManaTracker {
    /**
     * Regeneration alone never syncs more often than this, which keeps traffic low while the bar
     * still looks smooth.
     */
    public static final int SYNC_INTERVAL_TICKS = 5;

    // The smallest drift worth sending; the bar is a few pixels per mana point.
    private static final double SYNC_THRESHOLD = 0.1;

    private ManaPool pool;
    private double lastSentCurrent;
    private double lastSentMax;
    private long lastSyncTick;
    // Set by spends and direct changes, which the player should see right away.
    private boolean forceSync = true;
    private boolean dirty;
    // Ticks left before regeneration starts again after a spend.
    private int resting;
    private int delayTicks;

    /** Sets how long regeneration waits after a spend, in ticks. */
    public void regenDelay(int ticks) {
        delayTicks = ticks;
    }

    public ManaTracker(ManaPool start) {
        this.pool = start;
    }

    public ManaPool pool() {
        return pool;
    }

    /**
     * Applies one tick of regeneration or overcharge drain.
     */
    public void tick(ManaRegen regen) {
        // Overcharge still drains while resting; only refilling waits.
        if (resting > 0) {
            resting--;
            if (pool.current() <= pool.max()) {
                return;
            }
        }
        ManaPool next = regen.tick(pool);
        if (!next.equals(pool)) {
            pool = next;
            dirty = true;
        }
    }

    /**
     * Replaces the pool, for commands, sleep, and maximum changes. The change is sent right away.
     */
    public void set(ManaPool next) {
        if (!next.equals(pool)) {
            pool = next;
            dirty = true;
        }
        forceSync = true;
    }

    /**
     * Spends mana if the pool can afford it. Returns false and leaves the pool unchanged otherwise.
     */
    public boolean spend(double cost) {
        if (!pool.canSpend(cost)) {
            return false;
        }
        pool = pool.spend(cost);
        if (cost > 0) {
            resting = delayTicks;
        }
        dirty = true;
        forceSync = true;
        return true;
    }

    public boolean needsSync(long tick) {
        if (forceSync) {
            return true;
        }
        if (tick - lastSyncTick < SYNC_INTERVAL_TICKS) {
            return false;
        }
        return pool.max() != lastSentMax || Math.abs(pool.current() - lastSentCurrent) >= SYNC_THRESHOLD;
    }

    public void markSynced(long tick) {
        lastSentCurrent = pool.current();
        lastSentMax = pool.max();
        lastSyncTick = tick;
        forceSync = false;
    }

    public boolean needsSave() {
        return dirty;
    }

    public void markSaved() {
        dirty = false;
    }
}
