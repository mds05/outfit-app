package com.mdshahriar.outfit;

import java.util.List;

record Outfit(List<Item> items, int score, List<String> reasons) {}
