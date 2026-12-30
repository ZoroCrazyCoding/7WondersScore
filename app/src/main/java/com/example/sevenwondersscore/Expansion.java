package com.example.sevenwondersscore;

enum Expansion {
    LEADERS("Leaders", false),
    CITIES("Cities", false),
    ARMADA("Armada", false),
    EDIFICE("Edifice", false),
    BABEL("Babel", false),
    WONDER_PACK("Wonder Pack", false),
    LEADERS_ANNIVERSARY("Leaders Anniversary Pack", false),
    CITIES_ANNIVERSARY("Cities Anniversary Pack", false),
    PANTHEON("Pantheon", true),
    AGORA("Agora", true);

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
