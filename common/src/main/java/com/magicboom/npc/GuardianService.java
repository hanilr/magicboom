package com.magicboom.npc;

import com.magicboom.MagicBoom;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.learning.Learning;
import com.magicboom.learning.LearningSource;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.network.OpenDialoguePayload;
import com.magicboom.spell.SpellRegistry;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The server side of the Island Guardian's dialogue ({@code docs/dialogue.md} section 1b). Like
 * {@link KeeperService}, a choice is accepted only for the screen last sent to that player, at the
 * same Guardian, within {@link KeeperService#MAX_DISTANCE} blocks.
 */
public final class GuardianService {
    public static final String NPC = "island_guardian";
    public static final ResourceLocation GLIDE = MagicBoom.id("glide");

    private record OpenScreen(int guardianId, GuardianDialogue.Stage shown) {
    }

    private static final Map<UUID, OpenScreen> OPEN = new HashMap<>();
    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/guardian");

    private GuardianService() {
    }

    public static void init() {
        IslandGuardianEntity.interactHandler = GuardianService::interact;
        PlayerEvent.PLAYER_QUIT.register(player -> OPEN.remove(player.getUUID()));
    }

    public static void interact(ServerPlayer player, IslandGuardianEntity guardian) {
        boolean knows = PlayerDataStore.get(player.serverLevel(), player.getUUID()).hasLearned(GLIDE);
        show(player, guardian.getId(), GuardianDialogue.open(knows));
    }

    public static void choose(ServerPlayer player, int guardianId, String option) {
        OpenScreen open = OPEN.get(player.getUUID());
        if (open == null || open.guardianId() != guardianId) {
            return;
        }
        if (!(player.serverLevel().getEntity(guardianId) instanceof IslandGuardianEntity guardian) || !guardian.isAlive()
                || player.distanceToSqr(guardian) > KeeperService.MAX_DISTANCE * KeeperService.MAX_DISTANCE) {
            OPEN.remove(player.getUUID());
            return;
        }
        Optional<GuardianDialogue.Outcome> chosen = GuardianDialogue.choose(open.shown(), option);
        if (chosen.isEmpty()) {
            return;
        }
        if (chosen.get().teach()) {
            SpellRegistry.INSTANCE.get(GLIDE).ifPresentOrElse(glide -> Learning.learn(player, glide, LearningSource.ISLAND_GUARDIAN),
                    () -> LOGGER.warn("The Island Guardian cannot teach {}: the spell is not loaded", GLIDE));
        }
        chosen.get().next().ifPresentOrElse(stage -> show(player, guardianId, stage), () -> OPEN.remove(player.getUUID()));
    }

    /**
     * The stage of the screen last sent to the player, or empty when none is open. For tests.
     */
    public static Optional<GuardianDialogue.Stage> openStage(ServerPlayer player) {
        return Optional.ofNullable(OPEN.get(player.getUUID())).map(OpenScreen::shown);
    }

    private static void show(ServerPlayer player, int guardianId, GuardianDialogue.Stage stage) {
        OPEN.put(player.getUUID(), new OpenScreen(guardianId, stage));
        MagicBoomNetwork.sendToPlayer(player, new OpenDialoguePayload(guardianId, NPC, stage.serializedName(), GuardianDialogue.options(stage)));
    }
}
