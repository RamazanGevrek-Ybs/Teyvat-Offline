package emu.grasscutter.game.theater;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TheaterGuestsTest {
    @Test
    void aRunWithoutAGuestNeedsNoFriend() {
        assertEquals(0, new TheaterGuests(null).ownerOf(0, null));
        assertEquals(0, new TheaterGuests(null).ownerOf(10000096, null));
    }
}
