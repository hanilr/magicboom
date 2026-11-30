package com.magicboom.wand;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * What one wand attribute means, as loaded from {@code data/magicboom/wand_parts/<kind>_<name>.json}
 * ({@code docs/tech.md} section 1.3). A wand's three parts give its three spells; its size part
 * also gives the power and the cooldown multiplier, and each part names the item that goes into
 * the matching slot of the wand crafting table.
 *
 * @param kind               which attribute this part describes
 * @param name               the attribute value, such as {@code mini} or {@code purple}
 * @param spell              the spell the attribute grants
 * @param ingredient         the crafting table input for this attribute
 * @param power              the cast power multiplier; only read from size parts
 * @param cooldownMultiplier the cooldown multiplier; only read from size parts
 */
public record WandPart(Kind kind, String name, ResourceLocation spell, IngredientRef ingredient, double power,
                       double cooldownMultiplier) {
    /**
     * The three wand attributes, in the order of a wand's spells and crafting slots.
     */
    public enum Kind implements StringRepresentable {
        SIZE(Arrays.stream(WandSize.values()).map(WandSize::getSerializedName).toList()),
        TEXTURE(Arrays.stream(WandTexture.values()).map(WandTexture::getSerializedName).toList()),
        COLOR(Arrays.stream(WandColor.values()).map(WandColor::getSerializedName).toList());

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        private final List<String> names;

        Kind(List<String> names) {
            this.names = names;
        }

        /**
         * The attribute values that exist for this kind.
         */
        public List<String> names() {
            return names;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * An item id, or an item tag written {@code #namespace:path}. Kept as plain data so the part
     * files can be checked without a running game; {@link #test} matches a stack in game.
     */
    public record IngredientRef(boolean tag, ResourceLocation id) {
        public static final Codec<IngredientRef> CODEC = Codec.STRING.comapFlatMap(IngredientRef::parse, IngredientRef::toString);

        static DataResult<IngredientRef> parse(String text) {
            boolean tag = text.startsWith("#");
            ResourceLocation id = ResourceLocation.tryParse(tag ? text.substring(1) : text);
            if (id == null) {
                return DataResult.error(() -> "ingredient is not an item id or #tag: " + text);
            }
            return DataResult.success(new IngredientRef(tag, id));
        }

        public boolean test(ItemStack stack) {
            if (stack.isEmpty()) {
                return false;
            }
            if (tag) {
                return stack.is(TagKey.create(Registries.ITEM, id));
            }
            return stack.getItemHolder().unwrapKey().map(key -> key.location().equals(id)).orElse(false);
        }

        @Override
        public String toString() {
            return tag ? "#" + id : id.toString();
        }
    }

    private static final Codec<WandPart> FIELDS_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Kind.CODEC.fieldOf("kind").forGetter(WandPart::kind),
            Codec.STRING.fieldOf("name").forGetter(WandPart::name),
            ResourceLocation.CODEC.fieldOf("spell").forGetter(WandPart::spell),
            IngredientRef.CODEC.fieldOf("ingredient").forGetter(WandPart::ingredient),
            Codec.DOUBLE.optionalFieldOf("power", 1.0).forGetter(WandPart::power),
            Codec.DOUBLE.optionalFieldOf("cooldown_multiplier", 1.0).forGetter(WandPart::cooldownMultiplier)
    ).apply(instance, WandPart::new));

    /**
     * Reads a part file; one that breaks a rule is rejected with every problem listed.
     */
    public static final Codec<WandPart> CODEC = FIELDS_CODEC.validate(WandPart::validate);

    private DataResult<WandPart> validate() {
        List<String> problems = new ArrayList<>();
        if (!kind.names().contains(name)) {
            problems.add("name '" + name + "' is not a wand " + kind.getSerializedName() + "; expected one of " + kind.names());
        }
        if (power <= 0.0) {
            problems.add("power must be positive: " + power);
        }
        if (cooldownMultiplier <= 0.0) {
            problems.add("cooldown_multiplier must be positive: " + cooldownMultiplier);
        }
        if (problems.isEmpty()) {
            return DataResult.success(this);
        }
        String message = "Invalid wand part " + kind.getSerializedName() + " " + name + ": " + String.join("; ", problems);
        return DataResult.error(() -> message);
    }

    /**
     * The registry key of a part, such as {@code size_mini}.
     */
    public static String key(Kind kind, String name) {
        return kind.getSerializedName() + "_" + name;
    }

    public String key() {
        return key(kind, name);
    }
}
