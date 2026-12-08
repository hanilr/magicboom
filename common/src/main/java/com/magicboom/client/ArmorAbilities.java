package com.magicboom.client;

import com.magicboom.item.ForbiddenArmor;
import com.magicboom.network.ToggleArmorPayload;
import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/** The forbidden armor on the client: the key and its four switches, and the sparks around a wearer. */
public final class ArmorAbilities {
    public static final KeyMapping KEY = new KeyMapping("key.magicboom.armor", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V, "key.categories.magicboom");
    // The six schools' colours.
    private static final int[] COLORS = {0x9B4FD0, 0xE8602A, 0x5CC840, 0xE8C040, 0xFFF4B0, 0x40D8C8};

    private ArmorAbilities() {
    }

    public static void init() {
        KeyMappingRegistry.register(KEY);
        ClientTickEvent.CLIENT_POST.register(ArmorAbilities::tick);
    }

    private static void tick(Minecraft minecraft) {
        while (KEY.consumeClick()) {
            if (minecraft.screen == null && minecraft.player != null) {
                minecraft.setScreen(new Switches());
            }
        }
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        for (Player player : minecraft.level.players()) {
            // Own sparks would only be in the way in first person.
            if (player.isInvisible() || player == minecraft.player && minecraft.options.getCameraType().isFirstPerson()) {
                continue;
            }
            sparks(minecraft, player);
        }
    }

    private static void sparks(Minecraft minecraft, Player player) {
        int worn = 0;
        int on = 0;
        for (EquipmentSlot slot : ForbiddenArmor.SLOTS) {
            worn += ForbiddenArmor.isPiece(player.getItemBySlot(slot), slot) ? 1 : 0;
            on += ForbiddenArmor.isOn(player, slot) ? 1 : 0;
        }
        if (worn == 0) {
            return;
        }
        // Six motes circle the wearer, one per school; faster and brighter with abilities awake.
        double turn = player.tickCount * (0.08 + on * 0.04);
        for (int i = player.tickCount % 2; i < COLORS.length; i += on > 0 ? 1 : 2) {
            double angle = turn + i * Math.PI / 3;
            double height = 0.3 + 1.3 * (0.5 + 0.5 * Math.sin(turn * 0.7 + i));
            int color = COLORS[i];
            minecraft.level.addParticle(new DustParticleOptions(new Vector3f((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F,
                            (color & 255) / 255.0F), 0.6F + on * 0.1F), player.getX() + Math.cos(angle) * 0.7,
                    player.getY() + height, player.getZ() + Math.sin(angle) * 0.7, 0, 0, 0);
        }
        if (ForbiddenArmor.isOn(player, EquipmentSlot.FEET) && player.isSprinting()) {
            minecraft.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 0.1, player.getZ(), 0, 0.02, 0);
        }
        if (player.tickCount % 5 == 0) {
            minecraft.level.addParticle(ParticleTypes.REVERSE_PORTAL, player.getRandomX(0.6), player.getY(), player.getRandomZ(0.6), 0, 0.05, 0);
        }
    }

    /** Four switches, one per piece. */
    private static final class Switches extends Screen {
        Switches() {
            super(Component.translatable("screen.magicboom.armor"));
        }

        @Override
        protected void init() {
            for (int i = 0; i < ForbiddenArmor.SLOTS.size(); i++) {
                int slot = i;
                addRenderableWidget(Button.builder(label(slot), button -> NetworkManager.sendToServer(new ToggleArmorPayload(slot)))
                        .bounds(width / 2 - 80, height / 2 - 44 + i * 24, 160, 20).build());
            }
        }

        private Component label(int slot) {
            EquipmentSlot equipment = ForbiddenArmor.SLOTS.get(slot);
            Component name = Component.translatable("screen.magicboom.armor." + equipment.getName().toLowerCase(Locale.ROOT));
            Player player = Minecraft.getInstance().player;
            String state = !ForbiddenArmor.isPiece(player.getItemBySlot(equipment), equipment) ? "missing"
                    : ForbiddenArmor.isOn(player, equipment) ? "on"
                    : ForbiddenArmor.isSwitchedOn(player, equipment) ? "resting" : "off";
            return Component.translatable("screen.magicboom.armor." + state, name);
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            // The labels follow what the server accepted.
            for (int i = 0; i < children().size(); i++) {
                if (children().get(i) instanceof Button button) {
                    button.setMessage(label(i));
                    button.active = ForbiddenArmor.isPiece(Minecraft.getInstance().player.getItemBySlot(ForbiddenArmor.SLOTS.get(i)),
                            ForbiddenArmor.SLOTS.get(i));
                }
            }
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(font, title, width / 2, height / 2 - 60, GuiStyle.GOLD);
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (KEY.matches(keyCode, scanCode)) {
                onClose();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
