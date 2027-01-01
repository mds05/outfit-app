package com.mdshahriar.outfit;

import java.time.LocalDate;

record Item(long id, String name, Category category, String colour,
            int warmth, boolean waterproof, boolean inWash, LocalDate lastWorn) {}
