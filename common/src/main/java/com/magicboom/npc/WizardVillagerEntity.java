package com.magicboom.npc;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * A wizard of the Regnum ground's villages (owner decision, 2026-12-06). He strolls round the
 * spot the village put him on and runs from raiders, says one of a few lines, and trades by his {@link WizardRole}.
 */
public final class WizardVillagerEntity extends StillNpc implements Merchant, Npc {
    /** How many lines there are ({@code dialogue.magicboom.wizard_villager.1} and on). */
    public static final int LINES = 6;
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(WizardVillagerEntity.class, EntityDataSerializers.INT);

    /** Ticks until a wanderer packs up and leaves; 0 for a wizard who lives here. */
    private int lifetime;
    @Nullable
    private Player tradingPlayer;
    @Nullable
    private MerchantOffers offers;

    public WizardVillagerEntity(EntityType<? extends WizardVillagerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ROLE, WizardRole.ELDER.ordinal());
    }

    public WizardRole role() {
        return WizardRole.byOrdinal(entityData.get(ROLE));
    }

    public void setLifetime(int ticks) {
        lifetime = ticks;
    }

    /** Where he lives: he strolls round it and comes back after running from raiders. */
    @Nullable
    private net.minecraft.core.BlockPos home;

    public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
        return StillNpc.createAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, 0.5);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
        goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>(this, com.magicboom.entity.DreadRaider.class, 10.0F, 0.6, 0.75));
        goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.PanicGoal(this, 0.75));
        goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(this, 0.5));
        goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.4) {
            @Override
            public boolean canUse() {
                return tradingPlayer == null && super.canUse();
            }
        });
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount % 20 == 1) {
            if (home == null) {
                home = blockPosition();
            }
            // Under siege he may run much farther: the flee goals only pick spots inside this.
            restrictTo(home, com.magicboom.world.VillageRaids.underSiege(home) ? 32 : 8);
        }
        if (lifetime > 0 && --lifetime == 0 && !level().isClientSide()) {
            discard();
        }
    }

    public void setRole(WizardRole role) {
        entityData.set(ROLE, role.ordinal());
        offers = null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Role", entityData.get(ROLE));
        tag.putInt("Lifetime", lifetime);
        if (home != null) {
            tag.putLong("Home", home.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ROLE, tag.getInt("Role"));
        lifetime = tag.getInt("Lifetime");
        home = tag.contains("Home") ? net.minecraft.core.BlockPos.of(tag.getLong("Home")) : null;
    }

    /** Nothing but a marauder can hurt a wizard (and the operator's /kill, as for any still NPC). */
    @Override
    public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
        return !(source.getEntity() instanceof com.magicboom.entity.DreadRaider) && super.isInvulnerableTo(source);
    }

    @Override
    protected void talk(ServerPlayer player) {
        if (com.magicboom.world.VillageRaids.underSiege(blockPosition())) {
            player.displayClientMessage(Component.translatable("dialogue.magicboom.wizard_siege"), false);
            return;
        }
        int line = 1 + random.nextInt(LINES);
        player.displayClientMessage(Component.translatable("dialogue.magicboom.wizard_villager." + line), false);
        if (tradingPlayer == null && !getOffers().isEmpty()) {
            discountFor(player);
            setTradingPlayer(player);
            openTradingScreen(player, Component.translatable("entity.magicboom.wizard_" + role().id()), 1);
        }
    }

    @Override
    public Component getName() {
        return Component.translatable("entity.magicboom.wizard_" + role().id());
    }

    /** A raid rescuer pays 30% less (vanilla's Hero of the Village rate); everyone else pays full price. */
    public void discountFor(Player player) {
        for (MerchantOffer offer : getOffers()) {
            offer.resetSpecialPriceDiff();
            if (player.hasEffect(net.minecraft.world.effect.MobEffects.HERO_OF_THE_VILLAGE)) {
                offer.addToSpecialPriceDiff(-Math.max(1, (int) (0.3 * offer.getBaseCostA().getCount())));
            }
        }
    }

    // --- Merchant ---

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        tradingPlayer = player;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return tradingPlayer;
    }

    @Override
    public MerchantOffers getOffers() {
        if (offers == null) {
            offers = role().offers();
        }
        return offers;
    }

    @Override
    public void overrideOffers(@Nullable MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        playSound(getNotifyTradeSound(), getSoundVolume(), getVoicePitch());
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
    }

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide();
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        setTradingPlayer(null);
        super.die(source);
    }
}
