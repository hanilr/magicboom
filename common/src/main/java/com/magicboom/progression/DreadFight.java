package com.magicboom.progression;

import com.magicboom.entity.DreadEnemy;
import com.magicboom.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The daily forbidden fight ({@code docs/balance.md} section 3): sends a {@link DreadEnemy} of the
 * player's tier at them, 14 to 20 blocks away on the ground, in whatever dimension they are in.
 */
public final class DreadFight {
    private DreadFight() {
    }

    /** Installs the fight on the daily check. */
    public static void init() {
        ForbiddenPoints.fightHook = DreadFight::start;
    }

    public static void start(ServerPlayer player, int tier) {
        ServerLevel level = player.serverLevel();
        DreadEnemy enemy = ModEntities.DREAD_ENEMY.get().create(level);
        if (enemy == null) {
            return;
        }
        double angle = level.getRandom().nextDouble() * Math.PI * 2.0;
        double distance = 14.0 + level.getRandom().nextDouble() * 6.0;
        int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
        int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        // Under a roof or over the void the surface may be far from the player: stand beside them.
        if (Math.abs(y - player.getY()) > 12.0) {
            BlockPos near = player.blockPosition();
            x = near.getX() + 3;
            y = near.getY();
            z = near.getZ();
        }
        enemy.moveTo(x + 0.5, y, z + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        enemy.send(player, tier);
        level.addFreshEntity(enemy);
        player.sendSystemMessage(Component.translatable("message.magicboom.dread.arrives", tier));
    }
}
