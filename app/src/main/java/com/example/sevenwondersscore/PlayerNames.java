package com.example.sevenwondersscore;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

final class PlayerNames {
    private PlayerNames() {}

    static String normalize(String input) {
        StringBuilder name = new StringBuilder();
        boolean initial = true;
        for (int i = 0; i < input.length(); ) {
            int c = input.codePointAt(i);
            i += Character.charCount(c);
            if (Character.isWhitespace(c) || Character.isSpaceChar(c)) {
                if (name.length() > 0 && name.charAt(name.length() - 1) != ' ') name.append(' ');
                initial = true;
            } else {
                name.appendCodePoint(initial ? Character.toTitleCase(c) : c);
                initial = c == '-' || c == '\'' || c == '’';
            }
        }
        return name.toString().trim();
    }

    // Rebuild from the complete snapshot so a name disappears with its last saved game.
    static List<String> suggestions(Iterable<String> savedNames) {
        Set<String> unique = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String input : savedNames) {
            String name = normalize(input);
            if (!name.isEmpty()) unique.add(name);
        }
        List<String> names = new ArrayList<>(unique);
        Collections.sort(names, Collator.getInstance());
        return names;
    }
}
