package emu.grasscutter.game.inventory;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ReputationItemTest {
    /** A reward with an item the inventory refuses is not given at all. */
    @Test
    void theInventoryTakesTheReputationPointsOfAllCitiesAndTribes() {
        for (int id = 314; id <= 324; id++)
            assertTrue(InventoryRewardAdmission.supportsVirtualItem(id), "item " + id);
        assertFalse(InventoryRewardAdmission.supportsVirtualItem(325));
    }
}
