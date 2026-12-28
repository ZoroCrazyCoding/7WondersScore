package com.example.sevenwondersscore;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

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
        List<String> names = PlayerNames.suggestions(Arrays.asList(
                "zoe", "Alice", "  alice ", " \t\u00a0", "bob", "ZOE"));
        assertEquals(Arrays.asList("Alice", "Bob", "Zoe"), names);
    }

    @Test
    public void deletingAGameRemovesOnlyNamesAbsentFromRemainingGames() {
        List<String> first = Arrays.asList("Alice", "Bob", "Carlo");
        List<String> second = Arrays.asList(" bob ", "Dora", "Emma");
        List<String> both = new ArrayList<>(first);
        both.addAll(second);
        assertEquals(Arrays.asList("Alice", "Bob", "Carlo", "Dora", "Emma"),
                PlayerNames.suggestions(both));
        assertEquals(Arrays.asList("Bob", "Dora", "Emma"), PlayerNames.suggestions(second));
        assertTrue(PlayerNames.suggestions(Collections.emptyList()).isEmpty());
    }

    @Test
    public void punctuationInSavedNamesIsPreserved() {
        assertEquals(Collections.singletonList("A.b/#$[c]"),
                PlayerNames.suggestions(Arrays.asList("a.b/#$[c]", " A.B/#$[C] ")));
    }
}
