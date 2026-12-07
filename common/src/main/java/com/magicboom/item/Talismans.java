package com.magicboom.item;

import com.magicboom.MagicBoom;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.LinkedHashMap;
import java.util.Map;

/** Small charms of boss materials: carried like a school artifact, each keeps one mild effect up. */
public final class Talismans {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.ITEM);
    private static final Map<RegistrySupplier<Item>, Holder<MobEffect>> EFFECTS = new LinkedHashMap<>();
    // Longer than night vision's flicker window (200 ticks), renewed every second.
    private static final int DURATION = 260;

    private Talismans() {
    }

    public static void init() {
        add("ember_talisman", MobEffects.FIRE_RESISTANCE);
        add("root_talisman", MobEffects.REGENERATION);
        add("light_talisman", MobEffects.NIGHT_VISION);
        ITEMS.register();
        EFFECTS.keySet().forEach(item -> CreativeTabRegistry.append(CreativeModeTabs.TOOLS_AND_UTILITIES, item));
        TickEvent.PLAYER_POST.register(player -> {
            if (player instanceof ServerPlayer server && server.tickCount % 20 == 0) {
                refresh(server);
            }
        });
    }

    private static void add(String name, Holder<MobEffect> effect) {
        EFFECTS.put(ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(1))), effect);
    }

    public static void refresh(ServerPlayer player) {
        EFFECTS.forEach((item, effect) -> {
            if (!SchoolArtifacts.carries(player, item.get())) {
                return;
            }
            // Regeneration restarts its own clock when renewed, so it is only given again once it runs out.
            if (!effect.equals(MobEffects.REGENERATION) || !player.hasEffect(effect)) {
                player.addEffect(new MobEffectInstance(effect, DURATION, 0, true, false, true));
            }
        });
    }
}
