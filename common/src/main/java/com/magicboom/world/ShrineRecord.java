package com.magicboom.world;

import com.magicboom.npc.KeeperDialogue;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * One black shrine the server knows about ({@code docs/tech.md} section 2.2). The shrine id is its
 * template origin; everything else about its shape follows from the origin and the rotation
 * through {@link ShrineLayout}.
 */
public record ShrineRecord(BlockPos origin, Rotation rotation, boolean collapsed, KeeperDialogue.Portal portal) {
    public ShrineRecord {
        origin = origin.immutable();
    }

    public static ShrineRecord fresh(BlockPos origin, Rotation rotation) {
        return new ShrineRecord(origin, rotation, false, KeeperDialogue.Portal.NONE);
    }

    public BlockPos id() {
        return origin;
    }

    public BoundingBox bounds() {
        return ShrineLayout.bounds(rotation, origin);
    }

    public BlockPos keeperPos() {
        return ShrineLayout.transform(ShrineLayout.KEEPER, rotation, origin);
    }

    public BlockPos lecternPos() {
        return ShrineLayout.transform(ShrineLayout.LECTERN, rotation, origin);
    }

    public BlockPos chestPos() {
        return ShrineLayout.transform(ShrineLayout.CHEST, rotation, origin);
    }

    public PortalFrame.Frame portalFrame() {
        return ShrineLayout.portalFrame(rotation, origin);
    }

    public ShrineRecord withCollapsed() {
        return new ShrineRecord(origin, rotation, true, portal);
    }

    public ShrineRecord withPortal(KeeperDialogue.Portal state) {
        return new ShrineRecord(origin, rotation, collapsed, state);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("origin", origin.asLong());
        tag.putString("rotation", rotation.getSerializedName());
        tag.putBoolean("collapsed", collapsed);
        tag.putString("portal", portal.name().toLowerCase(java.util.Locale.ROOT));
        return tag;
    }

    static ShrineRecord load(CompoundTag tag) {
        Rotation rotation = Rotation.NONE;
        for (Rotation candidate : Rotation.values()) {
            if (candidate.getSerializedName().equals(tag.getString("rotation"))) {
                rotation = candidate;
            }
        }
        KeeperDialogue.Portal portal = KeeperDialogue.Portal.NONE;
        for (KeeperDialogue.Portal candidate : KeeperDialogue.Portal.values()) {
            if (candidate.name().toLowerCase(java.util.Locale.ROOT).equals(tag.getString("portal"))) {
                portal = candidate;
            }
        }
        return new ShrineRecord(BlockPos.of(tag.getLong("origin")), rotation, tag.getBoolean("collapsed"), portal);
    }
}
