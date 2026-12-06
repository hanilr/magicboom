package com.magicboom.book;

import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.SpellSource;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * One spell book as loaded from {@code data/<namespace>/spell_books/} ({@code docs/tech.md}
 * section 1.2). The book JSON is the only source of a book's power range and contents.
 *
 * @param id       the book id, the same as the book item id
 * @param tier     1 (coal) to 5 (netherite)
 * @param minPower power multiplier of {@link CastLevel#LOWEST} entries
 * @param maxPower power multiplier of {@link CastLevel#MAX} entries
 * @param entries  the spells written in the book, in display order
 */
public record SpellBook(ResourceLocation id, int tier, double minPower, double maxPower, List<BookEntry> entries) {
    public static final int MIN_TIER = 1;
    public static final int MAX_TIER = 5;

    // The JSON keeps the range as a two-element array; this record never leaves the codec.
    private record Fields(ResourceLocation id, int tier, List<Double> powerRange, List<BookEntry> entries) {
        private static final Codec<Fields> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(Fields::id),
                Codec.INT.fieldOf("tier").forGetter(Fields::tier),
                Codec.DOUBLE.listOf().fieldOf("power_range").forGetter(Fields::powerRange),
                BookEntry.CODEC.listOf().fieldOf("entries").forGetter(Fields::entries)
        ).apply(instance, Fields::new));
    }

    /**
     * Reads and writes a book. A book that breaks a rule is rejected with every problem listed.
     */
    public static final Codec<SpellBook> CODEC = Fields.CODEC.flatXmap(SpellBook::fromFields,
            book -> DataResult.success(new Fields(book.id, book.tier, List.of(book.minPower, book.maxPower), book.entries)));

    public SpellBook {
        entries = List.copyOf(entries);
    }

    private static DataResult<SpellBook> fromFields(Fields fields) {
        List<String> problems = new ArrayList<>();
        if (fields.tier() < MIN_TIER || fields.tier() > MAX_TIER) {
            problems.add("tier must be " + MIN_TIER + "-" + MAX_TIER + ": " + fields.tier());
        }
        List<Double> range = fields.powerRange();
        if (range.size() != 2) {
            problems.add("power_range must have exactly two numbers: " + range);
        } else if (range.get(0) <= 0.0 || range.get(0) > range.get(1)) {
            problems.add("power_range must be [min, max] with 0 < min <= max: " + range);
        }
        if (fields.entries().isEmpty()) {
            problems.add("entries must name at least one spell");
        }
        Set<ResourceLocation> seen = new HashSet<>();
        for (BookEntry entry : fields.entries()) {
            if (!seen.add(entry.spell())) {
                problems.add("spell " + entry.spell() + " is written twice");
            }
        }
        if (!problems.isEmpty()) {
            String message = "Invalid spell book " + fields.id() + ": " + String.join("; ", problems);
            return DataResult.error(() -> message);
        }
        return DataResult.success(new SpellBook(fields.id(), fields.tier(), range.get(0), range.get(1), fields.entries()));
    }

    /**
     * The power multiplier the book casts an entry at.
     */
    public double power(CastLevel level) {
        return level == CastLevel.MAX ? maxPower : minPower;
    }

    public Optional<BookEntry> entry(ResourceLocation spell) {
        return entries.stream().filter(entry -> entry.spell().equals(spell)).findFirst();
    }

    /**
     * The entries a player can see and cast: their spell is loaded and may be cast from a book.
     * Entries for spells that do not exist yet stay in the data and show up once the spell does.
     */
    public List<BookEntry> visibleEntries(SpellRegistry registry) {
        return entries.stream()
                .filter(entry -> registry.get(entry.spell()).filter(spell -> spell.castableFrom(SpellSource.BOOK)).isPresent())
                .toList();
    }

    /**
     * Problems that make the whole book invalid: a forbidden spell written in it
     * ({@code docs/design.md} section 3). A spell that only lacks the book casting path is not a
     * problem here; {@link #visibleEntries} hides that one entry and the rest of the book stays.
     */
    /** The one book that may hold forbidden spells: the forbidden tome (M8, builder call). */
    public static final ResourceLocation FORBIDDEN_TOME = ResourceLocation.fromNamespaceAndPath("magicboom", "forbidden_spell_book");

    public List<String> invalidEntries(SpellRegistry registry) {
        List<String> problems = new ArrayList<>();
        for (BookEntry entry : entries) {
            Optional<Spell> spell = registry.get(entry.spell());
            if (spell.isPresent() && spell.get().forbidden() && !FORBIDDEN_TOME.equals(id)) {
                problems.add("forbidden spell " + entry.spell() + " cannot be in a book");
            }
        }
        return problems;
    }

    /**
     * Entries hidden because their loaded spell cannot be cast from a book, for a load-time
     * warning.
     */
    public List<ResourceLocation> nonBookEntries(SpellRegistry registry) {
        return entries.stream()
                .map(BookEntry::spell)
                .filter(id -> registry.get(id).filter(spell -> !spell.castableFrom(SpellSource.BOOK)).isPresent())
                .toList();
    }
}
