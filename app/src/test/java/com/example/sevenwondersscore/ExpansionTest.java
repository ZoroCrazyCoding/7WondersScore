package com.example.sevenwondersscore;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class ExpansionTest {
    @Test
    public void settingsListOnlyTheExpectedExpansionsForEachGame() {
        List<String> wonders = new ArrayList<>();
        List<String> duel = new ArrayList<>();
        for (Expansion expansion : Expansion.values()) {
            (expansion.duel ? duel : wonders).add(expansion.label);
        }
        assertEquals(Arrays.asList("Leaders", "Cities", "Armada", "Babel", "Edifice"), wonders);
        assertEquals(Arrays.asList("Agora", "Pantheon"), duel);
    }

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
