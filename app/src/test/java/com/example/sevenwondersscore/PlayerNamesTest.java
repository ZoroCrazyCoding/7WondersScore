package com.example.sevenwondersscore;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import static org.junit.Assert.*;

public class PlayerNamesTest {
    @Test
    public void capitalizesInitialsAndKeepsInternalCapitalization() {
        assertEquals("Éva D'Angelo", PlayerNames.normalize("  éva  d'angelo "));
        assertEquals("Anna-Maria McDonald", PlayerNames.normalize("anna-maria mcDonald"));
        assertEquals("L’Angelo", PlayerNames.normalize("l’angelo"));
    }

    @Test
    public void suggestionsAreSortedUniqueAndNonblank() {
        PlayerNames names = new PlayerNames();
        Map<String, Object> updates = names.addAll(Arrays.asList(
                "zoe", "Alice", "  alice ", " \t\u00a0", "bob"));
        assertEquals(Arrays.asList("Alice", "Bob", "Zoe"), names.sorted());
        assertEquals(3, updates.size());
        assertTrue(names.addAll(Arrays.asList("alice", "ZOE")).isEmpty());
    }

    @Test
    public void failedWritesCanBeRetriedWithoutLosingEarlierNames() {
        PlayerNames names = new PlayerNames();
        names.addAll(Collections.singletonList("bob"));
        Map<String, Object> updates = names.addAll(Arrays.asList("Bob", "alice"));
        assertEquals(1, updates.size());
        names.discard(updates);
        assertEquals(Collections.singletonList("Bob"), names.sorted());
        assertEquals(updates, names.addAll(Collections.singletonList("alice")));
    }

    @Test
    public void firebaseKeysAreStableAcrossGamesAndSafeForPunctuation() {
        PlayerNames first = new PlayerNames();
        PlayerNames next = new PlayerNames();
        Map<String, Object> a = first.addAll(Collections.singletonList("a.b/#$[c]"));
        Map<String, Object> b = next.addAll(Collections.singletonList(" A.B/#$[C] "));
        assertEquals(a.keySet(), b.keySet());
        assertTrue(a.keySet().iterator().next().matches("entries/[a-zA-Z0-9-]+"));
        assertEquals(Collections.singletonList("A.b/#$[c]"), first.sorted());
    }
}
