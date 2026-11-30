package com.magicboom.world;

import com.magicboom.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The Keeper's side of the portal ({@code docs/world.md} section 3): the materials he asks for and
 * the frame he builds from them.
 */
public final class PortalBuilder {
    /** What the Keeper asks for, in the order the dialogue names them. */
    public static final Map<Item, Integer> MATERIALS = materials();

    private PortalBuilder() {
    }

    private static Map<Item, Integer> materials() {
        Map<Item, Integer> materials = new LinkedHashMap<>();
        materials.put(Items.POLISHED_BLACKSTONE, 14);
        materials.put(Items.CRYING_OBSIDIAN, 4);
        materials.put(Items.AMETHYST_SHARD, 1);
        return java.util.Collections.unmodifiableMap(materials);
    }

    /**
     * Whether the inventory holds every material, counted across all stacks.
     */
    public static boolean hasMaterials(Inventory inventory) {
        return MATERIALS.entrySet().stream().allMatch(entry -> inventory.countItem(entry.getKey()) >= entry.getValue());
    }

    /**
     * Takes every material from the inventory, or nothing when one is short. Returns whether they
     * were taken.
     */
    public static boolean takeMaterials(Inventory inventory) {
        if (!hasMaterials(inventory)) {
            return false;
        }
        for (Map.Entry<Item, Integer> entry : MATERIALS.entrySet()) {
            int left = entry.getValue();
            for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.is(entry.getKey())) {
                    int taken = Math.min(left, stack.getCount());
                    stack.shrink(taken);
                    left -= taken;
                }
            }
        }
        inventory.setChanged();
        return true;
    }

    /**
     * Whether the frame can stand where it should: no unbreakable block and no block entity (a
     * chest, a spawner) in its 5×6 area, and no creature standing there to be walled in.
     */
    public static boolean canBuild(ServerLevel level, PortalFrame.Frame frame) {
        AABB area = new AABB(Vec3.atLowerCornerOf(frame.at(0, 0)), Vec3.atLowerCornerOf(frame.at(PortalFrame.WIDTH - 1, PortalFrame.HEIGHT - 1)).add(1.0, 1.0, 1.0));
        if (!level.getEntitiesOfClass(LivingEntity.class, area).isEmpty()) {
            return false;
        }
        for (int up = 0; up < PortalFrame.HEIGHT; up++) {
            for (int along = 0; along < PortalFrame.WIDTH; along++) {
                BlockPos pos = frame.at(along, up);
                BlockState state = level.getBlockState(pos);
                if (state.getDestroySpeed(level, pos) < 0.0F || level.getBlockEntity(pos) != null) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Builds the frame with an empty interior, with sparkles and a sound. The caller checks
     * {@link #canBuild} first.
     */
    public static void build(ServerLevel level, PortalFrame.Frame frame) {
        for (BlockPos cell : frame.interior()) {
            level.setBlockAndUpdate(cell, Blocks.AIR.defaultBlockState());
        }
        for (PortalFrame.FrameBlock block : frame.frameBlocks()) {
            level.setBlockAndUpdate(block.pos(), block.cell() == PortalFrame.Cell.CORNER
                    ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                    : Blocks.POLISHED_BLACKSTONE.defaultBlockState());
            level.sendParticles(ModParticles.ARCANE.get(), block.pos().getX() + 0.5, block.pos().getY() + 0.5,
                    block.pos().getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.02);
        }
        BlockPos middle = frame.at(2, 2);
        level.playSound(null, middle, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 0.8F);
    }
}
