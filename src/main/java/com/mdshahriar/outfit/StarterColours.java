package com.mdshahriar.outfit;

import java.util.Set;
import java.util.TreeSet;

/** A starting list of colours. It is style opinion, there to be edited. */
class StarterColours {

    enum Tone { LIGHT, MEDIUM, DEEP }

    enum Undertone { COOL, NEUTRAL, WARM }

    static Set<String> suggest(Tone tone, Undertone undertone) {
        Set<String> colours = new TreeSet<>(switch (undertone) {
            case COOL -> Set.of("navy", "blue", "light blue", "grey", "purple", "pink");
            case NEUTRAL -> Set.of("navy", "teal", "green", "grey", "cream");
            case WARM -> Set.of("olive", "brown", "beige", "cream", "orange");
        });
        colours.addAll(switch (tone) {
            case LIGHT -> Set.of("navy", "burgundy", "green");
            case MEDIUM -> Set.of("white", "teal", "burgundy");
            case DEEP -> Set.of("white", "yellow", "red");
        });
        return colours;
    }
}
