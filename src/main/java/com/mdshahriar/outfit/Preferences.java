package com.mdshahriar.outfit;

import java.util.Set;

record Preferences(Set<String> suitsMe, Set<ColourPair> clashes) {}
