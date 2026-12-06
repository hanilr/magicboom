package com.magicboom.spell.effect;

import com.magicboom.entity.Familiar;
import com.magicboom.entity.ModEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * {@code magicboom:familiar} ({@code familiar}, Suetus): calls a {@link Familiar} wolf beside the
 * caster for {@code duration_ticks}. A caster has one familiar; casting again replaces it.
 */
public final class FamiliarEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        EntityType<Familiar> type = ModEntities.FAMILIAR.get();
        Familiar familiar = type.create(context.level());
        if (familiar == null) {
            return false;
        }
        List<Familiar> old = context.level().getEntities(type, caster.getBoundingBox().inflate(256.0),
                other -> caster.getUUID().equals(other.ownerId()));
        old.forEach(Familiar::discard);
        Vec3 spot = Targets.groundSpot(caster, context.scaled(context.spell().range()), type.getWidth(), type.getHeight())
                .orElse(caster.position());
        familiar.moveTo(spot.x, spot.y, spot.z, caster.getYRot(), 0.0F);
        familiar.bind(caster, context.spell().durationTicks());
        context.level().addFreshEntity(familiar);
        return true;
    }
}
