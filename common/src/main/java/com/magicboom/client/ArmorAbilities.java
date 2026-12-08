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

    // The server's costs, asked for each time the screen opens.
    private static com.magicboom.network.ArmorCostsPayload costs;

    private ArmorAbilities() {
    }

    static void costs(com.magicboom.network.ArmorCostsPayload payload) {
        costs = payload;
    }

    public static void init() {
        KeyMappingRegistry.register(KEY);
        ClientTickEvent.CLIENT_POST.register(ArmorAbilities::tick);
    }

    private static void tick(Minecraft minecraft) {
        while (KEY.consumeClick()) {
            if (minecraft.screen == null && minecraft.player != null) {
                NetworkManager.sendToServer(new ToggleArmorPayload(-1));
                minecraft.setScreen(new Switches());
            }
        }
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        climb(minecraft);
        for (Player player : minecraft.level.players()) {
            // Own sparks would only be in the way in first person.
            if (player.isInvisible() || player == minecraft.player && minecraft.options.getCameraType().isFirstPerson()) {
                continue;
            }
            sparks(minecraft, player);
        }
    }

    /**
     * The robe's climbing speed. Movement is the client's: vanilla has just added its own push of
     * three times the flying speed, damped to 0.6 each tick, so adding the difference scales it.
     */
    private static void climb(Minecraft minecraft) {
        net.minecraft.client.player.LocalPlayer player = minecraft.player;
        if (player == null || player.isCreative() || player.isSpectator() || !player.getAbilities().flying
                || !ForbiddenArmor.isOn(player, EquipmentSlot.CHEST)) {
            return;
        }
        int direction = (player.input.jumping ? 1 : 0) - (player.input.shiftKeyDown ? 1 : 0);
        if (direction != 0) {
            // Climbing keeps its own speed, whatever the forward speed is.
            double extra = (0.05 * ForbiddenArmor.value(player, ForbiddenArmor.Knob.CLIMB) / 100.0
                    - player.getAbilities().getFlyingSpeed()) * 3.0 * direction;
            player.setDeltaMovement(player.getDeltaMovement().add(0, extra, 0));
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

    /** Four switches, each with its strength sliders and what that strength costs. */
    private static final class Switches extends Screen {
        private static final int ROW = 24;
        // One row per slider: the piece, whether it is the climb slider, and its name.
        private static final int[] PIECE = {0, 1, 1, 2, 3};
        // In the order of ForbiddenArmor.Knob.
        private static final String[] SLIDER = {"range", "forward", "climb", "height", "speed"};
        private final Button[] toggles = new Button[4];
        private final Strength[] sliders = new Strength[SLIDER.length];

        Switches() {
            super(Component.translatable("screen.magicboom.armor"));
        }

        private int left() {
            return width / 2 - 160;
        }

        private int top() {
            return height / 2 - 70;
        }

        @Override
        protected void init() {
            for (int row = 0; row < SLIDER.length; row++) {
                int slot = PIECE[row];
                boolean climb = "climb".equals(SLIDER[row]);
                if (!climb) {
                    toggles[slot] = addRenderableWidget(Button.builder(label(slot),
                                    button -> NetworkManager.sendToServer(new ToggleArmorPayload(slot)))
                            .bounds(left(), top() + row * ROW, 130, 20).build());
                }
                sliders[row] = addRenderableWidget(new Strength(left() + 134, top() + row * ROW, slot, ForbiddenArmor.Knob.values()[row], SLIDER[row]));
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

        /** Mana per second of one piece at what its sliders show now. */
        private double cost(int slot) {
            if (costs == null) {
                return 0;
            }
            return switch (slot) {
                case 0 -> ForbiddenArmor.cost(costs.sight(), sliders[0].factor());
                case 1 -> ForbiddenArmor.cost(costs.flight(), sliders[1].factor(), sliders[2].factor());
                case 2 -> ForbiddenArmor.cost(costs.leap(), sliders[3].factor());
                default -> ForbiddenArmor.cost(costs.swift(), sliders[4].factor());
            };
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            Player player = Minecraft.getInstance().player;
            // The labels follow what the server accepted.
            for (int slot = 0; slot < toggles.length; slot++) {
                toggles[slot].setMessage(label(slot));
                toggles[slot].active = ForbiddenArmor.isPiece(player.getItemBySlot(ForbiddenArmor.SLOTS.get(slot)),
                        ForbiddenArmor.SLOTS.get(slot));
            }
            for (int row = 0; row < sliders.length; row++) {
                sliders[row].active = toggles[PIECE[row]].active;
            }
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(font, title, width / 2, top() - 16, GuiStyle.GOLD);
            double total = 0;
            for (int row = 0; row < SLIDER.length; row++) {
                int slot = PIECE[row];
                if (!"climb".equals(SLIDER[row])) {
                    graphics.drawString(font, Component.translatable("screen.magicboom.armor.cost", format(cost(slot))),
                            left() + 268, top() + row * ROW + 6, 0xFF80B0FF, true);
                    total += ForbiddenArmor.isSwitchedOn(player, ForbiddenArmor.SLOTS.get(slot)) ? cost(slot) : 0;
                }
            }
            if (costs == null) {
                return;
            }
            double net = total - costs.regen();
            int below = top() + SLIDER.length * ROW + 6;
            graphics.drawCenteredString(font, Component.translatable("screen.magicboom.armor.total", format(total),
                    format(costs.regen())), width / 2, below, 0xFFFFFFFF);
            graphics.drawCenteredString(font, net > 0.0001
                    ? Component.translatable("screen.magicboom.armor.lasts", (int) (ClientManaState.max() / net))
                    : Component.translatable("screen.magicboom.armor.endless"), width / 2, below + 12, 0xFFD890F0);
        }

        private static String format(double mana) {
            return String.format(Locale.ROOT, "%.2f", mana);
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

    /** One setting over its range, in its steps, sent when let go. */
    private static final class Strength extends net.minecraft.client.gui.components.AbstractSliderButton {
        private final int slot;
        private final ForbiddenArmor.Knob knob;
        private final String name;

        Strength(int x, int y, int slot, ForbiddenArmor.Knob knob, String name) {
            super(x, y, 130, 20, Component.empty(),
                    (ForbiddenArmor.value(Minecraft.getInstance().player, knob) - knob.min) / (double) (knob.max - knob.min));
            this.slot = slot;
            this.knob = knob;
            this.name = name;
            updateMessage();
        }

        int setting() {
            int steps = (int) Math.round(value * (knob.max - knob.min) / knob.step);
            return Math.min(knob.max, knob.min + steps * knob.step);
        }

        double factor() {
            return knob.factor(setting());
        }

        @Override
        protected void updateMessage() {
            boolean tenths = knob == ForbiddenArmor.Knob.JUMP || knob == ForbiddenArmor.Knob.RUN;
            setMessage(Component.translatable("screen.magicboom.armor.slider." + name,
                    tenths ? String.format(Locale.ROOT, "%.1f", setting() / 10.0) : String.valueOf(setting())));
        }

        @Override
        protected void applyValue() {
        }

        private void send() {
            NetworkManager.sendToServer(new com.magicboom.network.TuneArmorPayload(slot, knob == ForbiddenArmor.Knob.CLIMB, setting()));
        }

        @Override
        public void onRelease(double mouseX, double mouseY) {
            super.onRelease(mouseX, mouseY);
            send();
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            boolean used = super.keyPressed(keyCode, scanCode, modifiers);
            if (used && (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT)) {
                send();
            }
            return used;
        }
    }
}
