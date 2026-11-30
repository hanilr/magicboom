package com.magicboom.client;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static com.magicboom.client.BookInput.Held.BOOK;
import static com.magicboom.client.BookInput.Held.EMPTY;
import static com.magicboom.client.BookInput.Held.OTHER;
import static com.magicboom.client.BookInput.Held.WAND;
import static org.junit.jupiter.api.Assertions.assertEquals;

class BookInputTest {
    @Test
    void theMainHandWins() {
        assertEquals(Optional.of(BookInput.Target.MAIN_WAND), BookInput.target(WAND, BOOK));
        assertEquals(Optional.of(BookInput.Target.MAIN_BOOK), BookInput.target(BOOK, WAND));
    }

    @Test
    void anOffhandBookBesideAWandIsPassive() {
        assertEquals(Optional.of(BookInput.Target.MAIN_WAND), BookInput.target(WAND, BOOK));
    }

    @Test
    void anotherMainHandItemKeepsItsOwnUse() {
        // Sneak + right-click with a block in hand must still place it.
        assertEquals(Optional.empty(), BookInput.target(OTHER, WAND));
        assertEquals(Optional.empty(), BookInput.target(OTHER, BOOK));
    }

    @Test
    void anEmptyMainHandFallsToTheOffhand() {
        assertEquals(Optional.of(BookInput.Target.OFF_WAND), BookInput.target(EMPTY, WAND));
        assertEquals(Optional.of(BookInput.Target.OFF_BOOK), BookInput.target(EMPTY, BOOK));
        assertEquals(Optional.empty(), BookInput.target(EMPTY, OTHER));
    }
}
