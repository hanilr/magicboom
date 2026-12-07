package com.magicboom.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * The magic golem (owner decision, 2026-12-07): an iron golem's body and temper in crying
 * obsidian. The villages have them as protectors; a player builds one like an iron golem, with
 * crying obsidian for the iron and a jack o'lantern on top.
 */
public final class MagicGolem extends IronGolem {
    public MagicGolem(EntityType<? extends MagicGolem> type, Level level) {
        super(type, level);
    }

    /** A village golem's post; none for one a player built, who may lead it anywhere. */
    private BlockPos home;

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(this, 0.9));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && !isPlayerCreated() && !hasRestriction()) {
            if (home == null) {
                home = blockPosition();
            }
            restrictTo(home, 16);
        }
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.putLong("Home", home.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = tag.contains("Home") ? BlockPos.of(tag.getLong("Home")) : null;
    }

    /** If the jack o'lantern at {@code top} completes the shape, turns it into a golem; true when it did. */
    public static boolean tryBuild(Level level, BlockPos top) {
        for (BlockPos side : List.of(new BlockPos(1, 0, 0), new BlockPos(0, 0, 1))) {
            BlockPos chest = top.below();
            List<BlockPos> body = new ArrayList<>(List.of(chest, chest.below(), chest.offset(side), chest.subtract(side)));
            if (!body.stream().allMatch(p -> level.getBlockState(p).is(Blocks.CRYING_OBSIDIAN))) {
                continue;
            }
            MagicGolem golem = ModEntities.MAGIC_GOLEM.get().create(level);
            if (golem == null) {
                return false;
            }
            body.add(top);
            body.forEach(p -> {
                level.levelEvent(2001, p, Block.getId(level.getBlockState(p)));
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            });
            golem.setPlayerCreated(true);
            golem.moveTo(top.getX() + 0.5, top.getY() - 1.95, top.getZ() + 0.5, 0.0F, 0.0F);
            level.addFreshEntity(golem);
            body.forEach(p -> level.blockUpdated(p, Blocks.AIR));
            return true;
        }
        return false;
    }
}
