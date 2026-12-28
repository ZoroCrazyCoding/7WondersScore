package com.example.sevenwondersscore;

import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

final class PlayerNames {
    private final Map<String, String> entries = new HashMap<>();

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

    // Merge names locally and return only the new Firebase paths to write.
    Map<String, Object> addAll(Iterable<String> inputs) {
        Map<String, Object> additions = new HashMap<>();
        for (String input : inputs) {
            String name = normalize(input);
            if (name.isEmpty()) continue;

            // Stable, case-insensitive keys, even for names containing '.', '/', etc.
            String path = "entries/" + UUID.nameUUIDFromBytes(name.toLowerCase(Locale.ROOT)
                    .getBytes(StandardCharsets.UTF_8));
            if (!entries.containsKey(path)) {
                entries.put(path, name);
                additions.put(path, name);
            }
        }
        return additions;
    }

    void discard(Map<String, Object> failedUpdates) {
        entries.keySet().removeAll(failedUpdates.keySet());
    }

    List<String> sorted() {
        List<String> names = new ArrayList<>(entries.values());
        Collections.sort(names, Collator.getInstance());
        return names;
    }
}
