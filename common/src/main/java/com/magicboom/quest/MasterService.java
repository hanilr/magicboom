package com.magicboom.quest;

import com.magicboom.MagicBoom;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.learning.Learning;
import com.magicboom.learning.LearningSource;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.network.OpenDialoguePayload;
import com.magicboom.npc.KeeperService;
import com.magicboom.npc.SchoolMasterEntity;
import com.magicboom.progression.WizardXp;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.SpellSchool;
import com.magicboom.world.RegnumArrivals;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The server side of the school quests ({@code docs/world.md} section 5.3): the master's dialogue,
 * the kill and cast counters, turning a trial in, and the quest board's report. Like the Keeper's
 * dialogue, a choice is accepted only for the screen last sent to that player, at the same master,
 * within {@link KeeperService#MAX_DISTANCE} blocks.
 *
 * <p>Turning in takes the materials from the inventory, teaches the trial's spells (skipping those
 * already known), gives its items (dropped at the player's feet when the inventory is full), and
 * the quest XP.
 */
public final class MasterService {
    /** Where the master teaches spells from; learning from him gives the learn XP. */
    public static final LearningSource SCHOOL_MASTER = new LearningSource(MagicBoom.id("school_master"), true);

    private record OpenScreen(int masterId, MasterDialogue.Stage shown, boolean offeredTurnIn) {
    }

    private static final Map<UUID, OpenScreen> OPEN = new HashMap<>();
    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/quests");

    private MasterService() {
    }

    public static void init() {
        SchoolMasterEntity.interactHandler = MasterService::interact;
        PlayerEvent.PLAYER_QUIT.register(player -> OPEN.remove(player.getUUID()));
        EntityEvent.LIVING_DEATH.register(MasterService::onDeath);
        dev.architectury.event.events.common.BlockEvent.BREAK.register((level, pos, state, player, xp) -> {
            if (player instanceof ServerPlayer serverPlayer && state.is(net.minecraft.tags.BlockTags.LOGS)) {
                logBroken(serverPlayer);
            }
            return EventResult.pass();
        });
    }

    /** The dialogue's NPC key: the master's entity id path, such as {@code master_arcanum}. */
    public static String npc(SpellSchool school) {
        return "master_" + school.getSerializedName();
    }

    public static QuestProgress progress(ServerPlayer player, SpellSchool school) {
        return PlayerDataStore.get(player.serverLevel(), player.getUUID()).quest(school);
    }

    private static void setProgress(ServerPlayer player, SpellSchool school, QuestProgress progress) {
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), school, progress);
    }

    public static void interact(ServerPlayer player, SchoolMasterEntity master) {
        Optional<SchoolQuest.Chain> chain = SchoolQuest.chain(master.school());
        if (chain.isEmpty()) {
            return;
        }
        if (master.school() == SpellSchool.UMBRA && !umbraUnlocked(player)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.magicboom.umbra.locked"));
            return;
        }
        QuestProgress before = progress(player, master.school());
        revealDistrict(player, master.school());
        setProgress(player, master.school(), SchoolQuest.meet(before));
        show(player, master, MasterDialogue.open(before.stage()));
    }

    /**
     * A player who has mastered Umbra learns of the forbidden district: its bridge is laid (once) and
     * the master says where it lies.
     */
    public static void revealDistrict(ServerPlayer player, SpellSchool school) {
        if (school != SpellSchool.UMBRA || progress(player, school).stage() != QuestStage.MASTERED) {
            return;
        }
        var regnum = player.getServer().getLevel(com.magicboom.world.RegnumHub.REGNUM);
        if (regnum != null) {
            com.magicboom.world.ForbiddenDistrict.reveal(regnum);
        }
        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.magicboom.district.revealed",
                com.magicboom.world.ForbiddenDistrict.CENTER.getX(), com.magicboom.world.ForbiddenDistrict.CENTER.getZ()));
    }

    /** Whether the player has learned a spell from every school but Umbra, which opens its master. */
    public static boolean umbraUnlocked(ServerPlayer player) {
        java.util.Set<SpellSchool> schools = new java.util.HashSet<>();
        for (net.minecraft.resources.ResourceLocation id : PlayerDataStore.get(player.serverLevel(), player.getUUID()).learnedSpells()) {
            com.magicboom.spell.SpellRegistry.INSTANCE.get(id).ifPresent(spell -> schools.add(spell.school()));
        }
        return SchoolQuest.umbraUnlocked(schools);
    }

    public static void choose(ServerPlayer player, int masterId, String option) {
        OpenScreen open = OPEN.get(player.getUUID());
        if (open == null || open.masterId() != masterId) {
            return;
        }
        if (!(player.serverLevel().getEntity(masterId) instanceof SchoolMasterEntity master) || !master.isAlive()
                || player.distanceToSqr(master) > KeeperService.MAX_DISTANCE * KeeperService.MAX_DISTANCE) {
            OPEN.remove(player.getUUID());
            return;
        }
        SpellSchool school = master.school();
        Optional<MasterDialogue.Outcome> chosen = MasterDialogue.choose(open.shown(), open.offeredTurnIn(), option,
                progress(player, school).stage());
        if (chosen.isEmpty()) {
            return;
        }
        if (chosen.get().turnIn() && !turnIn(player, school)) {
            // Something changed since the screen was sent (materials dropped); show the trial again.
            show(player, master, MasterDialogue.forQuest(progress(player, school).stage()));
            return;
        }
        chosen.get().next().ifPresentOrElse(stage -> show(player, master, stage), () -> OPEN.remove(player.getUUID()));
    }

    /**
     * Whether the player's current trial of this school can be turned in right now.
     */
    public static boolean ready(ServerPlayer player, SpellSchool school) {
        Optional<SchoolQuest.Chain> chain = SchoolQuest.chain(school);
        if (chain.isEmpty()) {
            return false;
        }
        QuestProgress progress = progress(player, school);
        return SchoolQuest.ready(chain.get(), progress, held(player, item(chain.get().material())),
                bossDefeated(player, chain.get(), progress));
    }

    /**
     * Turns the current trial in: takes the materials, gives the rewards, and moves on. Returns
     * false, changing nothing, when the trial is not ready.
     */
    public static boolean turnIn(ServerPlayer player, SpellSchool school) {
        Optional<SchoolQuest.Chain> chain = SchoolQuest.chain(school);
        if (chain.isEmpty() || !ready(player, school)) {
            return false;
        }
        QuestProgress progress = progress(player, school);
        SchoolQuest.Trial trial = chain.get().trial(progress.stage()).orElseThrow();
        take(player, item(chain.get().material()), trial.materials());
        QuestProgress after = SchoolQuest.turnIn(progress);
        setProgress(player, school, after);
        revealDistrict(player, school);
        if (after.stage() == QuestStage.MASTERED) {
            com.magicboom.npc.KeeperService.callIfReady(player);
            // The next school is found by compass; Umbra's is given once it is unlocked.
            RegnumArrivals.next(school).filter(next -> next != SpellSchool.UMBRA || umbraUnlocked(player))
                    .ifPresent(next -> give(player, RegnumArrivals.compass(next)));
        }

        List<Spell> spells = new ArrayList<>();
        for (ResourceLocation id : trial.spells()) {
            SpellRegistry.INSTANCE.get(id).ifPresentOrElse(spells::add,
                    () -> LOGGER.warn("The {} master cannot teach {}: the spell is not loaded", school.getSerializedName(), id));
        }
        Learning.learnAll(player, spells, SCHOOL_MASTER);
        for (ResourceLocation id : trial.items()) {
            Item reward = item(id);
            if (reward == Items.AIR) {
                LOGGER.warn("The {} master cannot give {}: the item does not exist yet", school.getSerializedName(), id);
                continue;
            }
            give(player, new ItemStack(reward));
        }
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                com.magicboom.entity.ModSounds.QUEST_COMPLETE.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.0F);
        WizardXp.grant(player, ServerConfigLoader.get().xpQuest());
        return true;
    }

    // The trial's boss counts whenever the player helped defeat it, before the trial too (M7c
    // design, call 8); the arena records it in the player's boss kills.
    private static boolean bossDefeated(ServerPlayer player, SchoolQuest.Chain chain, QuestProgress progress) {
        Optional<ResourceLocation> boss = chain.trial(progress.stage()).flatMap(SchoolQuest.Trial::boss);
        return boss.isPresent() && PlayerDataStore.get(player.serverLevel(), player.getUUID()).bossKills().contains(boss.get());
    }

    private static Item item(ResourceLocation id) {
        return BuiltInRegistries.ITEM.get(id);
    }

    private static int held(ServerPlayer player, Item item) {
        return item == Items.AIR ? 0 : player.getInventory().countItem(item);
    }

    private static void take(ServerPlayer player, Item item, int count) {
        Inventory inventory = player.getInventory();
        int left = count;
        for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                int taken = Math.min(left, stack.getCount());
                stack.shrink(taken);
                left -= taken;
            }
        }
        inventory.setChanged();
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack) && !stack.isEmpty()) {
            player.drop(stack, false);
        }
    }

    /**
     * A school creature killed by a player (directly, by their spell, projectile, or turret, or by a
     * fall or the void after they hit it, the way vanilla credits kills) counts for that player's
     * Trial of Entry of its school.
     */
    private static EventResult onDeath(LivingEntity entity, DamageSource source) {
        if (entity.level().isClientSide() || !(entity.getKillCredit() instanceof ServerPlayer killer)) {
            return EventResult.pass();
        }
        for (SpellSchool school : SpellSchool.values()) {
            SchoolQuest.chain(school).ifPresent(chain -> {
                if (entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, chain.mobs()))) {
                    setProgress(killer, school, SchoolQuest.kill(chain, progress(killer, school)));
                }
                if (killDeed(killer, entity, SchoolQuest.deed(school))) {
                    setProgress(killer, school, SchoolQuest.deed(chain, progress(killer, school)));
                }
            });
        }
        return EventResult.pass();
    }

    /** Whether this kill is a deed of the given kind (any creature, not only the school's own). */
    static boolean killDeed(ServerPlayer killer, LivingEntity entity, SchoolQuest.Deed deed) {
        return switch (deed) {
            case BURN_CREATURES -> entity.isOnFire();
            case AIRBORNE_KILLS -> !killer.onGround() && !killer.isInWater();
            case BANISH_UNDEAD -> entity.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD);
            case SHADOW_KILLS -> killer.level().getMaxLocalRawBrightness(killer.blockPosition()) <= 7;
            default -> false;
        };
    }

    /** A log the player broke counts for Terra's Trial of Mastery. */
    static void logBroken(ServerPlayer player) {
        SchoolQuest.chain(SpellSchool.TERRA).ifPresent(chain ->
                setProgress(player, SpellSchool.TERRA, SchoolQuest.deed(chain, progress(player, SpellSchool.TERRA))));
    }

    /**
     * A spell the player cast successfully: the school's basic spell (or one of its wand
     * variants) counts for the Trial of Knowledge, whatever the casting path.
     */
    public static void spellCast(ServerPlayer player, Spell spell) {
        for (SpellSchool school : SpellSchool.values()) {
            SchoolQuest.chain(school).ifPresent(chain -> {
                if (spell.baseId().equals(chain.basicSpell()) && castCounts(player, school)) {
                    setProgress(player, school, SchoolQuest.cast(chain, progress(player, school)));
                }
            });
        }
    }

    /**
     * Each school's Trial of Knowledge counts only casts made in its own way (owner decision,
     * 2026-12-06): Ignis beside fire or lava, Terra on natural ground, Aer in the air, Lumen when
     * hurt, Umbra sneaking. Arcanum counts every cast.
     */
    public static boolean castCounts(ServerPlayer player, SpellSchool school) {
        net.minecraft.world.level.Level level = player.level();
        net.minecraft.core.BlockPos feet = player.blockPosition();
        return switch (school) {
            case IGNIS -> net.minecraft.core.BlockPos.betweenClosedStream(feet.offset(-3, -1, -3), feet.offset(3, 2, 3))
                    .anyMatch(pos -> {
                        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
                        return state.is(net.minecraft.tags.BlockTags.FIRE) || state.is(net.minecraft.world.level.block.Blocks.LAVA)
                                || state.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK);
                    });
            case TERRA -> level.getBlockState(feet.below()).is(net.minecraft.tags.BlockTags.DIRT);
            case AER -> !player.onGround();
            case LUMEN -> player.getHealth() < player.getMaxHealth();
            case UMBRA -> player.isShiftKeyDown();
            default -> true;
        };
    }

    /**
     * The quest board's report of the player's progress in a school, one line.
     */
    public static Component report(ServerPlayer player, SpellSchool school) {
        String key = "message.magicboom.quest_board." + school.getSerializedName() + ".";
        QuestProgress progress = progress(player, school);
        Optional<SchoolQuest.Chain> chain = SchoolQuest.chain(school);
        if (chain.isEmpty()) {
            return Component.translatable("message.magicboom.quest_board.none");
        }
        int fragments = held(player, item(chain.get().material()));
        return switch (progress.stage()) {
            case NONE -> Component.translatable(key + "none");
            case ENTRY -> {
                SchoolQuest.Trial trial = chain.get().trial(QuestStage.ENTRY).orElseThrow();
                yield Component.translatable(key + "entry", progress.kills(), trial.kills(),
                        Math.min(fragments, trial.materials()), trial.materials());
            }
            case KNOWLEDGE -> {
                SchoolQuest.Trial trial = chain.get().trial(QuestStage.KNOWLEDGE).orElseThrow();
                yield Component.translatable(key + "knowledge", progress.casts(), trial.casts(),
                        Math.min(fragments, trial.materials()), trial.materials());
            }
            case MASTERY -> Component.translatable(key + "mastery", progress.deeds(),
                    chain.get().trial(QuestStage.MASTERY).map(SchoolQuest.Trial::deeds).orElse(0));
            case MASTERED -> Component.translatable(key + "mastered");
        };
    }

    /**
     * The stage of the screen last sent to the player, or empty when none is open. For tests.
     */
    public static Optional<MasterDialogue.Stage> openStage(ServerPlayer player) {
        return Optional.ofNullable(OPEN.get(player.getUUID())).map(OpenScreen::shown);
    }

    private static void show(ServerPlayer player, SchoolMasterEntity master, MasterDialogue.Stage stage) {
        boolean ready = ready(player, master.school());
        OPEN.put(player.getUUID(), new OpenScreen(master.getId(), stage, ready));
        MagicBoomNetwork.sendToPlayer(player, new OpenDialoguePayload(master.getId(), npc(master.school()),
                stage.serializedName(), MasterDialogue.options(stage, ready)));
    }
}
