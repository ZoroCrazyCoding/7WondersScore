package com.example.sevenwondersscore;

import org.junit.Test;

import static org.junit.Assert.*;

public class ExpansionTest {
    @Test
    public void noExpansionIsAvailableWithoutConfiguration() {
        for (Expansion expansion : Expansion.values()) {
            assertFalse(expansion.availableFor(false, false));
            assertFalse(expansion.availableFor(true, false));
        }
    }

    @Test
    public void onlyPantheonCanBeEnabledAndOnlyForDuel() {
        for (Expansion expansion : Expansion.values()) {
            assertEquals(expansion == Expansion.PANTHEON, expansion.supported());
            assertFalse(expansion.availableFor(false, true));
            assertEquals(expansion == Expansion.PANTHEON, expansion.availableFor(true, true));
        }
    }
}
