package com.magicboom.block;

/** The four liquids of the Regnum's pools (owner decision, 2026-12-07): what standing in each does, and its color. */
public enum PoolKind {
    /** Purple: mana climbs past the maximum. */
    MANA("mana_pool", 0xE09B4DE0),
    /** Red: drains mana. */
    BLOOD("blood_pool", 0xE0C8202A),
    /** Green: heals. */
    LIFE("life_pool", 0xE03CC85A),
    /** Blue: fills the food bar. */
    TIDE("tide_pool", 0xE0308CF0);

    private final String id;
    private final int color;

    PoolKind(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String id() {
        return id;
    }

    public int color() {
        return color;
    }
}
