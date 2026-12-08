package com.magicboom.npc;

import com.magicboom.MagicBoom;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.learning.Learning;
import com.magicboom.learning.LearningSource;
import com.magicboom.mana.ManaService;
import com.magicboom.network.DialogueChoicePayload;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.network.OpenDialoguePayload;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.world.PortalBuilder;
import com.magicboom.world.ShrineCollapse;
import com.magicboom.world.ShrineRecord;
import com.magicboom.world.ShrineRegistry;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The server side of the Keeper's dialogue ({@code docs/dialogue.md} section 1). It asks
 * {@link KeeperDialogue} what to show and what a choice means, carries out the action, stores the
 * player's progress, and sends the screens.
 *
 * <p>It remembers which screen each player was last sent, so a choice is accepted only for the
 * screen that offered it, at the same Keeper, while the player still stands within
 * {@link #MAX_DISTANCE} blocks.
 */
public final class KeeperService {
    public static final double MAX_DISTANCE = com.magicboom.config.Balance.d("KeeperService.MAX_DISTANCE", 6.0);
    public static final String NPC = "keeper";

    private record OpenScreen(int keeperId, KeeperStage shown) {
    }

    private static final Map<UUID, OpenScreen> OPEN = new HashMap<>();

    private KeeperService() {
    }

    public static void init() {
        KeeperEntity.interactHandler = KeeperService::interact;
        NetworkManager.registerReceiver(NetworkManager.c2s(), DialogueChoicePayload.TYPE, DialogueChoicePayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        // One payload serves every talking NPC; the speaker decides who answers.
                        if (player.serverLevel().getEntity(payload.npcEntityId()) instanceof IslandGuardianEntity) {
                            GuardianService.choose(player, payload.npcEntityId(), payload.option());
                        } else if (player.serverLevel().getEntity(payload.npcEntityId()) instanceof SchoolMasterEntity) {
                            com.magicboom.quest.MasterService.choose(player, payload.npcEntityId(), payload.option());
                        } else {
                            choose(player, payload.npcEntityId(), payload.option());
                        }
                    }
                }));
        PlayerEvent.PLAYER_QUIT.register(player -> OPEN.remove(player.getUUID()));
        // The shrine's lectern starts the dialogue too (docs/world.md section 2).
        InteractionEvent.RIGHT_CLICK_BLOCK.register((player, hand, pos, face) -> {
            if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer serverPlayer && useLectern(serverPlayer, pos)) {
                return EventResult.interruptTrue();
            }
            return EventResult.pass();
        });
    }

    /**
     * A player used a block: when it is the lectern of a standing shrine whose Keeper is near,
     * that Keeper speaks. Returns whether it was such a lectern.
     */
    public static boolean useLectern(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD || !level.getBlockState(pos).is(Blocks.LECTERN)) {
            return false;
        }
        Optional<ShrineRecord> shrine = ShrineRegistry.get(level.getServer()).all().stream()
                .filter(record -> !record.collapsed() && record.lecternPos().equals(pos))
                .findFirst();
        if (shrine.isEmpty()) {
            return false;
        }
        AABB area = AABB.of(shrine.get().bounds()).inflate(4.0);
        Optional<KeeperEntity> keeper = level.getEntitiesOfClass(KeeperEntity.class, area,
                found -> found.shrineId().equals(Optional.of(shrine.get().id()))).stream().findFirst();
        keeper.ifPresent(found -> interact(player, found));
        return keeper.isPresent();
    }

    /**
     * A player right-clicked the Keeper: show the screen that fits their progress and this shrine.
     */
    public static void interact(ServerPlayer player, KeeperEntity keeper) {
        PlayerData data = data(player);
        Optional<ShrineRecord> shrine = keeper.shrine();
        if (shrine.isPresent() && shrine.get().collapsed()) {
            return;
        }
        boolean refusedHere = shrine.isPresent() && data.refusedShrines().contains(shrine.get().id());
        if (!refusedHere && data.joinedKeeper() && !data.darkLesson() && allSchoolsMastered(player)) {
            show(player, keeper, new KeeperDialogue.View(KeeperStage.DARK_CALL, KeeperDialogue.options(KeeperStage.DARK_CALL)));
            return;
        }
        Optional<KeeperDialogue.View> view = KeeperDialogue.open(data.keeperStage(), data.joinedKeeper(), portal(shrine), refusedHere);
        if (view.isEmpty()) {
            // He no longer speaks to this player; a shake of the head is all they get.
            OPEN.remove(player.getUUID());
            player.serverLevel().playSound(null, keeper.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0F, 0.6F);
            return;
        }
        show(player, keeper, view.get());
    }

    /**
     * The player picked an option. Ignored unless it was offered on the screen last sent to this
     * player, by this Keeper, and the player is close enough.
     */
    public static void choose(ServerPlayer player, int keeperId, String option) {
        OpenScreen open = OPEN.get(player.getUUID());
        if (open == null || open.keeperId() != keeperId) {
            return;
        }
        if (!(player.serverLevel().getEntity(keeperId) instanceof KeeperEntity keeper) || !keeper.isAlive()
                || player.distanceToSqr(keeper) > MAX_DISTANCE * MAX_DISTANCE) {
            OPEN.remove(player.getUUID());
            return;
        }
        if (open.shown() == KeeperStage.DARK_CALL || open.shown() == KeeperStage.DARK_PRICE || open.shown() == KeeperStage.DARK_LESSON) {
            darkChoice(player, keeper, open.shown(), option);
            return;
        }
        PlayerData data = data(player);
        Optional<ShrineRecord> shrine = keeper.shrine();
        boolean hasMaterials = PortalBuilder.hasMaterials(player.getInventory());
        Optional<KeeperDialogue.Outcome> chosen = KeeperDialogue.choose(open.shown(), option, data.keeperStage(),
                data.joinedKeeper(), portal(shrine), hasMaterials);
        if (chosen.isEmpty()) {
            return;
        }
        KeeperDialogue.Outcome outcome = chosen.get();
        ServerLevel level = player.serverLevel();

        if (outcome.action() == KeeperDialogue.Action.TAKE_MATERIALS_AND_BUILD && !build(player, shrine)) {
            // The frame cannot stand there (or this Keeper has no shrine): nothing is taken, and he
            // asks again.
            player.displayClientMessage(Component.translatable("message.magicboom.keeper.cannot_build"), true);
            show(player, keeper, new KeeperDialogue.View(KeeperStage.TAUGHT, KeeperDialogue.options(KeeperStage.TAUGHT)));
            return;
        }

        PlayerDataStore.setKeeper(level, player.getUUID(), outcome.joined(), outcome.stored());
        switch (outcome.action()) {
            case TEACH_LUX -> teachLux(player);
            case REFUSE -> refuse(player, keeper, shrine);
            default -> {
            }
        }

        if (outcome.next().isPresent() && keeper.isAlive()) {
            show(player, keeper, outcome.next().get());
        } else if (outcome.next().isPresent()) {
            // The shrine fell and took the Keeper with it; the last line still shows, from nowhere.
            send(player, keeperId, outcome.next().get());
            OPEN.remove(player.getUUID());
        } else {
            OPEN.remove(player.getUUID());
        }
    }

    /** The Dread Essence the Keeper asks for the forbidden lesson. */
    public static final int LESSON_PRICE = com.magicboom.config.Balance.i("KeeperService.LESSON_PRICE", 8);

    /** Tells a pupil who has just mastered the last school that the Keeper wants them back. */
    public static void callIfReady(ServerPlayer player) {
        PlayerData data = data(player);
        if (data.joinedKeeper() && !data.darkLesson() && allSchoolsMastered(player)) {
            player.sendSystemMessage(Component.translatable("message.magicboom.keeper.calls"));
        }
    }

    private static boolean allSchoolsMastered(ServerPlayer player) {
        for (com.magicboom.spell.SpellSchool school : com.magicboom.spell.SpellSchool.values()) {
            if (com.magicboom.quest.MasterService.progress(player, school).stage() != com.magicboom.quest.QuestStage.MASTERED) {
                return false;
            }
        }
        return true;
    }

    private static void darkChoice(ServerPlayer player, KeeperEntity keeper, KeeperStage shown, String option) {
        if (!KeeperDialogue.options(shown).contains(option)) {
            return;
        }
        if (shown == KeeperStage.DARK_CALL) {
            show(player, keeper, new KeeperDialogue.View(KeeperStage.DARK_PRICE, KeeperDialogue.options(KeeperStage.DARK_PRICE)));
            return;
        }
        if (shown == KeeperStage.DARK_PRICE && option.equals(KeeperDialogue.GIVE)) {
            net.minecraft.world.item.Item essence = com.magicboom.item.ModItems.DREAD_ESSENCE.get();
            if (player.getInventory().countItem(essence) >= LESSON_PRICE) {
                player.getInventory().clearOrCountMatchingItems(stack -> stack.is(essence), LESSON_PRICE, player.inventoryMenu.getCraftSlots());
                PlayerDataStore.learnDarkLesson(player.serverLevel(), player.getUUID());
                // The first forbidden word comes from his own mouth, with its mark; the altar gives the rest.
                com.magicboom.progression.ForbiddenRitual.available(player).stream().findFirst().ifPresent(spell -> {
                    Learning.learn(player, spell, LearningSource.KEEPER);
                    com.magicboom.progression.ForbiddenPoints.add(player, 1);
                });
                show(player, keeper, new KeeperDialogue.View(KeeperStage.DARK_LESSON, KeeperDialogue.options(KeeperStage.DARK_LESSON)));
                return;
            }
            player.displayClientMessage(Component.translatable("message.magicboom.keeper.dark_price", LESSON_PRICE), true);
        }
        OPEN.remove(player.getUUID());
    }

    private static void show(ServerPlayer player, KeeperEntity keeper, KeeperDialogue.View view) {
        PlayerData data = data(player);
        KeeperStage stored = KeeperDialogue.storedAfterViewing(data.keeperStage(), view.stage());
        if (stored != data.keeperStage()) {
            PlayerDataStore.setKeeper(player.serverLevel(), player.getUUID(), data.joinedKeeper(), stored);
        }
        OPEN.put(player.getUUID(), new OpenScreen(keeper.getId(), view.stage()));
        send(player, keeper.getId(), view);
    }

    private static void send(ServerPlayer player, int keeperId, KeeperDialogue.View view) {
        MagicBoomNetwork.sendToPlayer(player, new OpenDialoguePayload(keeperId, NPC, view.stage().serializedName(), view.options()));
    }

    /**
     * The stage of the screen last sent to the player, or empty when none is open. For tests.
     */
    public static Optional<KeeperStage> openStage(ServerPlayer player) {
        return Optional.ofNullable(OPEN.get(player.getUUID())).map(OpenScreen::shown);
    }

    private static void teachLux(ServerPlayer player) {
        SpellRegistry.INSTANCE.get(MagicBoom.id("light")).ifPresent(light -> Learning.learn(player, light, LearningSource.KEEPER));
        PlayerData data = data(player);
        if (!data.shrineBonusClaimed()) {
            ServerLevel level = player.serverLevel();
            PlayerDataStore.setShrineBonusClaimed(level, player.getUUID(), true);
            PlayerDataStore.setMaxManaBonus(level, player.getUUID(), data.maxManaBonus() + 1);
            ManaService.refreshMax(player);
        }
    }

    private static void refuse(ServerPlayer player, KeeperEntity keeper, Optional<ShrineRecord> shrine) {
        if (shrine.isEmpty() || shrine.get().collapsed()) {
            return;
        }
        PlayerDataStore.addRefusedShrine(player.serverLevel(), player.getUUID(), shrine.get().id());
        if (shrine.get().portal() == KeeperDialogue.Portal.NONE) {
            ShrineCollapse.collapse(player.serverLevel(), shrine.get(), keeper);
        }
    }

    private static boolean build(ServerPlayer player, Optional<ShrineRecord> shrine) {
        if (shrine.isEmpty() || shrine.get().collapsed()) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        if (!PortalBuilder.canBuild(level, shrine.get().portalFrame()) || !PortalBuilder.takeMaterials(player.getInventory())) {
            return false;
        }
        PortalBuilder.build(level, shrine.get().portalFrame());
        ShrineRegistry.get(level.getServer()).update(shrine.get().withPortal(KeeperDialogue.Portal.BUILT));
        return true;
    }

    private static KeeperDialogue.Portal portal(Optional<ShrineRecord> shrine) {
        return shrine.map(ShrineRecord::portal).orElse(KeeperDialogue.Portal.NONE);
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerDataStore.get(player.serverLevel(), player.getUUID());
    }
}
