package com.magicboom.plant;

import java.util.Locale;

/**
 * The eight Regnum plants whose wood makes wands (owner decision, 2026-11-30): four give the wand's
 * size, four its texture. Which input each supplies is data ({@code wand_parts/}); this enum only
 * knows what kind of plant it is.
 */
public enum WandPlant {
    /** A tiny sugar herb; the mini size. */
    STEVIA(Kind.BUSH),
    /** A little yellowish broom bush; the small size. */
    GENISTA(Kind.BUSH),
    /** A saltbush; the medium size. */
    ATRIPLEX(Kind.BUSH),
    /** A big hackberry tree; the large size. */
    CELTIS(Kind.TREE),
    /** A slender ash-family tree; the thin texture. */
    FRAXINUS(Kind.TREE),
    /** A reddish branchy shrub; the branchy texture. */
    PHOTINIA(Kind.BUSH),
    /** A flower; the smooth texture. */
    ECHINACEA(Kind.FLOWER),
    /** A purplish tree with rough bark; the thick texture. */
    VITEX(Kind.TREE);

    /** How the plant grows: trees and bushes have logs, leaves, and saplings; a flower has none. */
    public enum Kind {
        TREE,
        BUSH,
        FLOWER
    }

    private final Kind kind;

    WandPlant(Kind kind) {
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    public boolean hasWood() {
        return kind != Kind.FLOWER;
    }

    /** The lowercase name used in every id of this plant ({@code celtis_log}, {@code celtis_branch}). */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
