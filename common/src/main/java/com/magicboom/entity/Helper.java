package com.magicboom.entity;

import com.magicboom.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.List;

/**
 * A small magical servant bound to the spot it was called at: it picks up what lies around, reaps
 * and replants ripe crops, and carries everything to the nearest container. It works only while its
 * chunk is loaded. Sneak and right-click sends it back into its charm.
 */
public class Helper extends PathfinderMob {
    private static final int WORK_RADIUS = com.magicboom.config.Balance.i("Helper.WORK_RADIUS", 8);
    private static final int THINK_INTERVAL = com.magicboom.config.Balance.i("Helper.THINK_INTERVAL", 10);
    private static final double ARM = 2.0;
    private static final double SPEED = com.magicboom.config.Balance.d("Helper.SPEED", 1.0);

    private final SimpleContainer bag = new SimpleContainer(9);
    private BlockPos home = BlockPos.ZERO;

    public Helper(EntityType<? extends Helper> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    public void bind(BlockPos spot) {
        home = spot;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % THINK_INTERVAL != 0) {
            return;
        }
        if (!bag.isEmpty() && (full() || (!pickUp() && !reap()))) {
            deliver();
        } else if (bag.isEmpty() && !pickUp() && !reap() && !blockPosition().closerThan(home, 3.0)) {
            walk(home);
        }
    }

    private boolean full() {
        for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            if (bag.getItem(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void walk(BlockPos to) {
        getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, SPEED);
    }

    /** Goes for the nearest dropped item it has room for. */
    private boolean pickUp() {
        ItemEntity item = level().getEntitiesOfClass(ItemEntity.class, new AABB(home).inflate(WORK_RADIUS),
                        found -> found.isAlive() && !found.hasPickUpDelay() && bag.canAddItem(found.getItem()))
                .stream()
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .orElse(null);
        if (item == null) {
            return false;
        }
        if (distanceToSqr(item) > ARM * ARM) {
            walk(item.blockPosition());
        } else {
            ItemStack left = bag.addItem(item.getItem().copy());
            if (left.isEmpty()) {
                item.discard();
            } else {
                item.setItem(left);
            }
        }
        return true;
    }

    /** Goes for the nearest ripe crop, takes the harvest and sows it again with one of the drops. */
    private boolean reap() {
        BlockPos ripe = BlockPos.findClosestMatch(home, WORK_RADIUS, 2, at ->
                level().getBlockState(at).getBlock() instanceof CropBlock crop && crop.isMaxAge(level().getBlockState(at)))
                .orElse(null);
        if (ripe == null) {
            return false;
        }
        if (ripe.distToCenterSqr(position()) > ARM * ARM) {
            walk(ripe);
            return true;
        }
        BlockState state = level().getBlockState(ripe);
        CropBlock crop = (CropBlock) state.getBlock();
        List<ItemStack> drops = Block.getDrops(state, (net.minecraft.server.level.ServerLevel) level(), ripe, null);
        ItemStack seed = crop.getCloneItemStack(level(), ripe, state);
        for (ItemStack drop : drops) {
            if (drop.is(seed.getItem()) && !drop.isEmpty()) {
                drop.shrink(1);
                break;
            }
        }
        level().setBlock(ripe, crop.getStateForAge(0), Block.UPDATE_ALL);
        for (ItemStack drop : drops) {
            ItemStack left = bag.addItem(drop);
            if (!left.isEmpty()) {
                spawnAtLocation(left);
            }
        }
        return true;
    }

    private void deliver() {
        BlockPos chest = BlockPos.findClosestMatch(home, WORK_RADIUS, 2, at -> level().getBlockEntity(at) instanceof Container)
                .orElse(null);
        if (chest == null) {
            return;
        }
        if (chest.distToCenterSqr(position()) > ARM * ARM + 1.0) {
            walk(chest);
            return;
        }
        Container target = (Container) level().getBlockEntity(chest);
        for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            bag.setItem(slot, HopperBlockEntity.addItem(null, target, bag.getItem(slot), null));
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide()) {
            empty();
            spawnAtLocation(new ItemStack(ModItems.HELPER_CHARM.get()));
            discard();
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    private void empty() {
        bag.removeAllItems().forEach(this::spawnAtLocation);
    }

    @Override
    protected void dropCustomDeathLoot(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source,
                                       boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        empty();
        spawnAtLocation(new ItemStack(ModItems.HELPER_CHARM.get()));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("home", home.asLong());
        tag.put("bag", bag.createTag(registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = BlockPos.of(tag.getLong("home"));
        bag.fromTag(tag.getList("bag", 10), registryAccess());
    }

    // Voices from tools/sounds.py; a creature without one keeps the vanilla sound.
    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        net.minecraft.sounds.SoundEvent voice = com.magicboom.entity.ModSounds.voice(this, "ambient");
        return voice != null ? voice : super.getAmbientSound();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        net.minecraft.sounds.SoundEvent voice = com.magicboom.entity.ModSounds.voice(this, "hurt");
        return voice != null ? voice : super.getHurtSound(source);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        net.minecraft.sounds.SoundEvent voice = com.magicboom.entity.ModSounds.voice(this, "death");
        return voice != null ? voice : super.getDeathSound();
    }
}
