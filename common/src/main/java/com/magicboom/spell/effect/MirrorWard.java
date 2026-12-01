package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellCaster;
import com.magicboom.spell.SpellRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * {@code magicboom:mirror_ward} ({@code mirror_ward}, Reddo; owner decision, 2026-12-01): while the
 * caster bears the {@code mirror_ward} effect, the next spell another player lands on them still
 * lands, and the same spell is then cast back at that player, for free, at power 1. The ward is
 * used up by that one copy.
 *
 * <p>Every effect that lands a spell on another entity reports it through {@link #landed}. The copy
 * is cast on the next server tick, never inside the hit that caused it, facing the attacker; it
 * pays no mana, starts no cooldown, and gives no XP or forbidden points. Since each ward copies
 * once, two players with Reddo trade one copy each and stop. Self spells never land on anyone, so
 * they are never copied.
 */
public final class MirrorWard implements SpellEffect {
    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/mirror_ward");
    // Copies waiting for the next server tick. Server thread only.
    private static final List<Copy> PENDING = new ArrayList<>();

    private record Copy(UUID warded, UUID attacker, ResourceLocation spell) {
    }

    public static void init() {
        TickEvent.SERVER_POST.register(MirrorWard::castPending);
        LifecycleEvent.SERVER_STOPPED.register(server -> PENDING.clear());
    }

    @Override
    public boolean apply(SpellContext context) {
        StatusEffects.apply(context, context.caster());
        return true;
    }

    /**
     * Reports that a spell landed on a target. When the target is a warded player and the caster
     * another player, the ward is used up and the copy is queued.
     */
    public static void landed(LivingEntity target, Entity caster, ResourceLocation spell) {
        if (!(target instanceof ServerPlayer warded) || !(caster instanceof ServerPlayer attacker) || warded == attacker
                || !ArcaneEffects.MIRROR_WARD.isPresent() || !warded.hasEffect(ArcaneEffects.mirrorWard())
                || SpellRegistry.INSTANCE.get(spell).filter(MirrorWard::copiable).isEmpty()) {
            return;
        }
        warded.removeEffect(ArcaneEffects.mirrorWard());
        PENDING.add(new Copy(warded.getUUID(), attacker.getUUID(), spell));
    }

    private static void castPending(MinecraftServer server) {
        if (PENDING.isEmpty()) {
            return;
        }
        List<Copy> copies = List.copyOf(PENDING);
        PENDING.clear();
        for (Copy copy : copies) {
            ServerPlayer warded = server.getPlayerList().getPlayer(copy.warded());
            ServerPlayer attacker = server.getPlayerList().getPlayer(copy.attacker());
            Optional<Spell> spell = SpellRegistry.INSTANCE.get(copy.spell());
            if (warded == null || attacker == null || spell.isEmpty() || !warded.isAlive() || !attacker.isAlive()
                    || warded.level() != attacker.level() || !copiable(spell.get())) {
                continue;
            }
            castBack(warded, attacker, spell.get());
        }
    }

    /**
     * Only spells aimed at a creature are copied; a turret that happened to land a hit (the Vigil
     * sentry's shots) would otherwise be cast back as a turret.
     */
    private static boolean copiable(Spell spell) {
        return switch (spell.target()) {
            case PROJECTILE, RAYCAST, TARGET, AREA -> true;
            default -> false;
        };
    }

    /**
     * Casts the spell from the warded player straight at the attacker. The player is turned toward
     * the attacker for the cast only and turned back afterwards, in the same tick, so their view
     * never moves.
     */
    private static void castBack(ServerPlayer warded, ServerPlayer attacker, Spell spell) {
        Optional<SpellEffect> effect = SpellEffects.get(spell.effect());
        if (effect.isEmpty()) {
            return;
        }
        float yRot = warded.getYRot();
        float xRot = warded.getXRot();
        float headRot = warded.getYHeadRot();
        float yRotO = warded.yRotO;
        float xRotO = warded.xRotO;
        try {
            // Set directly: ServerPlayer.lookAt would also turn the player's camera on their client.
            Vec3 toAttacker = attacker.getBoundingBox().getCenter().subtract(warded.getEyePosition());
            double flat = Math.sqrt(toAttacker.x * toAttacker.x + toAttacker.z * toAttacker.z);
            warded.setYRot((float) (Mth.atan2(toAttacker.z, toAttacker.x) * Mth.RAD_TO_DEG) - 90.0F);
            warded.setXRot((float) -(Mth.atan2(toAttacker.y, flat) * Mth.RAD_TO_DEG));
            if (effect.get().apply(new SpellContext(warded, spell, 1.0))) {
                SpellCaster.playCastEffects(warded, spell);
            }
        } catch (RuntimeException exception) {
            LOGGER.error("Reddo could not copy {}", spell.id(), exception);
        } finally {
            warded.setYRot(yRot);
            warded.setXRot(xRot);
            warded.setYHeadRot(headRot);
            warded.yRotO = yRotO;
            warded.xRotO = xRotO;
        }
    }
}
