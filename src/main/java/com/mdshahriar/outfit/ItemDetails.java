package com.mdshahriar.outfit;

import java.util.Locale;

/** What you type in when adding or editing an item. */
record ItemDetails(String name, Category category, String colour, Integer warmth, Boolean waterproof) {

    ItemDetails {
        name = name == null ? "" : name.strip();
        colour = normaliseColour(colour);
        waterproof = waterproof != null && waterproof;
    }

    /** Colours are compared as text, so they are always stored the same way. */
    static String normaliseColour(String colour) {
        return colour == null ? "" : colour.strip().toLowerCase(Locale.UK);
    }

    void check() {
        if (name.isEmpty() || name.length() > 60) {
            throw new BadRequestException("Give the item a name of up to 60 characters.");
        }
        if (category == null) {
            throw new BadRequestException("Choose what type of item it is.");
        }
        if (colour.isEmpty() || colour.length() > 30) {
            throw new BadRequestException("Choose a colour.");
        }
        if (warmth == null || warmth < 1 || warmth > 5) {
            throw new BadRequestException("Choose a warmth from 1 to 5.");
        }
    }
}
