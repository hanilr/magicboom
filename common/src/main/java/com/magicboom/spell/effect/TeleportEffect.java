package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.network.SpellFxPayload;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import com.magicboom.spell.SpellSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * {@code magicboom:teleport}: moves the caster up to {@code range} blocks along the look direction,
 * stopping in front of the first block in the way. The whole body is checked at every step, so a
 * gap the eyes could see through but the body could not pass (a hole in a wall) stops the blink
 * too. The caster is never placed inside a block; when there is less than one block of room the
 * spell fails and costs nothing. The first cast only marks the spot, which then follows the aim;
 * casting again within {@link #AIM_TICKS} jumps there.
 */
public final class TeleportEffect implements SpellEffect {
    // Distance between the spots that are tried, walking out from the caster.
    private static final double STEP = 0.25;
    // A blink shorter than this is not worth its mana, so it counts as finding no room.
    private static final double MIN_DISTANCE = 1.0;

    private static final int AIM_TICKS = 200;
    private static final int MARK_INTERVAL = 3;

    private record Aim(ServerLevel level, long end, double range) {
    }

    // Server thread only.
    private static final Map<UUID, Aim> AIMING = new HashMap<>();

    public static void init() {
        TickEvent.SERVER_POST.register(server -> {
            if (AIMING.isEmpty() || server.getTickCount() % MARK_INTERVAL != 0) {
                return;
            }
            AIMING.entrySet().removeIf(entry -> {
                Aim aim = entry.getValue();
                ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                if (player == null || player.serverLevel() != aim.level() || aim.level().getGameTime() >= aim.end()) {
                    return true;
                }
                destination(player, aim.range()).ifPresent(spot -> mark(player, spot));
                return false;
            });
        });
        LifecycleEvent.SERVER_STOPPED.register(server -> AIMING.clear());
    }

    /**
     * Whether this cast should jump. The first cast with somewhere to go starts the aim and answers
     * false; with nowhere to go it answers true, so that {@link #apply} reports the miss.
     */
    public boolean confirm(SpellContext context) {
        ServerPlayer caster = context.caster();
        Aim aim = AIMING.remove(caster.getUUID());
        if (aim != null && aim.level() == context.level() && context.level().getGameTime() < aim.end()) {
            return true;
        }
        double range = context.scaled(context.spell().range());
        Optional<Vec3> spot = destination(caster, range);
        if (spot.isEmpty()) {
            return true;
        }
        AIMING.put(caster.getUUID(), new Aim(context.level(), context.level().getGameTime() + AIM_TICKS, range));
        mark(caster, spot.get());
        return false;
    }

    // Only the caster sees the mark.
    private static void mark(ServerPlayer player, Vec3 spot) {
        MagicBoomNetwork.sendToPlayer(player, new SpellFxPayload(MagicBoom.id("blink_aim"), false, player.getId(),
                spot, spot, List.of(), 0.0F, 0));
    }

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        Optional<Vec3> spot = destination(caster, context.scaled(context.spell().range()));
        if (spot.isEmpty()) {
            return false;
        }

        Vec3 start = caster.position();
        Vec3 target = spot.get();
        playSound(level, context, start);
        caster.teleportTo(target.x, target.y, target.z);
        caster.resetFallDistance();
        playSound(level, context, target);
        return true;
    }

    private static Optional<Vec3> destination(ServerPlayer caster, double range) {
        ServerLevel level = caster.serverLevel();
        // A rider is snapped straight back to the mount.
        if (caster.isPassenger()) {
            return Optional.empty();
        }
        Vec3 look = caster.getLookAngle();

        // The free distance ends where the eye line first meets a block.
        Vec3 eye = caster.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        double free = hit.getType() == HitResult.Type.MISS ? range : hit.getLocation().distanceTo(eye);

        // Walk out step by step and keep the last spot the body fits in; the first blocked step
        // ends the walk, so nothing beyond an obstacle is ever reached.
        double reached = 0.0;
        for (double distance = STEP; distance <= free; distance += STEP) {
            if (!level.noCollision(caster, caster.getBoundingBox().move(look.scale(distance)))) {
                break;
            }
            reached = distance;
        }
        if (reached < MIN_DISTANCE) {
            return Optional.empty();
        }
        return Optional.of(caster.position().add(look.scale(reached)));
    }

    private static void playSound(ServerLevel level, SpellContext context, Vec3 at) {
        SpellSounds.resolve(context.spell().sound())
                .map(BuiltInRegistries.SOUND_EVENT::get)
                .ifPresent(sound -> level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, 1.0F, 1.0F));
    }
}
