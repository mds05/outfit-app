package com.mdshahriar.outfit;

import java.time.LocalDate;

/** {@code photo} is a file name in the photos folder, or null. */
record Item(long id, String name, Category category, String colour,
            int warmth, boolean waterproof, boolean inWash, LocalDate lastWorn, String photo) {}
