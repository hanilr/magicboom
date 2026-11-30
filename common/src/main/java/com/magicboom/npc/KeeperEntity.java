package com.magicboom.npc;

import com.magicboom.world.ShrineRecord;
import com.magicboom.world.ShrineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;

import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * The Keeper of a black shrine ({@code docs/world.md} section 1). He stands still, cannot be hurt
 * or pushed, never despawns ({@link StillNpc}), and starts the dialogue when a player right-clicks
 * him.
 *
 * <p>He remembers his shrine (its origin and rotation) in his own data, because the shrine
 * structure places him during world generation, when saved data must not be touched; on his first
 * server tick he adds the shrine to the {@link ShrineRegistry}. A Keeper summoned by hand has no
 * shrine: he talks, but has nothing to collapse or build.
 */
public final class KeeperEntity extends StillNpc {
    private static final String SHRINE_ORIGIN = "shrine_origin";
    private static final String SHRINE_ROTATION = "shrine_rotation";

    /**
     * Opens the dialogue for a player. Installed by {@code KeeperService}.
     */
    public static BiConsumer<ServerPlayer, KeeperEntity> interactHandler = (player, keeper) -> {
    };

    private BlockPos shrineOrigin;
    private Rotation shrineRotation = Rotation.NONE;
    private boolean registered;

    public KeeperEntity(EntityType<? extends KeeperEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Ties the Keeper to the shrine placed at {@code origin} with {@code rotation}.
     */
    public void setShrine(BlockPos origin, Rotation rotation) {
        this.shrineOrigin = origin.immutable();
        this.shrineRotation = rotation;
        this.registered = false;
    }

    /**
     * The id of this Keeper's shrine, or empty for a Keeper without one.
     */
    public Optional<BlockPos> shrineId() {
        return Optional.ofNullable(shrineOrigin);
    }

    /**
     * This Keeper's shrine as the registry knows it, registering it first if needed.
     */
    public Optional<ShrineRecord> shrine() {
        if (shrineOrigin == null || !(level() instanceof ServerLevel serverLevel)) {
            return Optional.empty();
        }
        ShrineRegistry registry = ShrineRegistry.get(serverLevel.getServer());
        registered = true;
        return Optional.of(registry.registerIfAbsent(ShrineRecord.fresh(shrineOrigin, shrineRotation)));
    }

    @Override
    public void tick() {
        super.tick();
        if (!registered && !level().isClientSide()) {
            shrine();
        }
        // A Keeper whose shrine has fallen (an extra one from an older world, or one left behind)
        // fades away too.
        if (!level().isClientSide() && tickCount % 20 == 0 && shrine().map(ShrineRecord::collapsed).orElse(false)) {
            discard();
        }
    }

    @Override
    protected void talk(ServerPlayer player) {
        interactHandler.accept(player, this);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (shrineOrigin != null) {
            tag.putLong(SHRINE_ORIGIN, shrineOrigin.asLong());
            tag.putString(SHRINE_ROTATION, shrineRotation.getSerializedName());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(SHRINE_ORIGIN)) {
            shrineOrigin = BlockPos.of(tag.getLong(SHRINE_ORIGIN));
            for (Rotation rotation : Rotation.values()) {
                if (rotation.getSerializedName().equals(tag.getString(SHRINE_ROTATION))) {
                    shrineRotation = rotation;
                }
            }
            registered = false;
        }
    }
}
