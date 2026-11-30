package com.magicboom.data;

import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.Set;

/**
 * Builds {@link PlayerData} for tests in other packages, which cannot reach the package-private
 * mutators.
 */
public final class PlayerDataTestData {
    private PlayerDataTestData() {
    }

    public static PlayerData with(Set<ResourceLocation> learned, Map<ResourceLocation, Long> cooldownEnds) {
        PlayerData data = PlayerData.newPlayer(10.0, 45.0);
        learned.forEach(data::learn);
        cooldownEnds.forEach(data::setCooldownEnd);
        return data;
    }
}
