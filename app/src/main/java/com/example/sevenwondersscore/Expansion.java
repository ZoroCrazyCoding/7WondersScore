package com.example.sevenwondersscore;

enum Expansion {
    LEADERS("Leaders", false),
    CITIES("Cities", false),
    ARMADA("Armada", false),
    BABEL("Babel", false),
    EDIFICE("Edifice", false),
    AGORA("Agora", true),
    PANTHEON("Pantheon", true);

    static final String PREFERENCES = "expansions";
    final String label;
    final boolean duel;

    Expansion(String label, boolean duel) {
        this.label = label;
        this.duel = duel;
    }

    boolean supported() {
        return this == PANTHEON;
    }

    boolean availableFor(boolean isDuel, boolean configured) {
        return duel == isDuel && supported() && configured;
    }
}
