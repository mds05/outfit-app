package com.mdshahriar.outfit;

import static com.mdshahriar.outfit.Category.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

/** Ranks every allowed outfit, best first. */
class OutfitChooser {

    private static final int RAIN_LIKELY = 50;

    List<Outfit> rank(List<Item> wardrobe, DayWeather weather,
                      Preferences preferences, LocalDate today) {
        boolean rainLikely = weather.highestRainChance() >= RAIN_LIKELY;
        List<Outfit> outfits = rank(wardrobe, weather, preferences, today, rainLikely);
        if (outfits.isEmpty() && rainLikely) {
            // Nothing waterproof can be worn, so fall back to the best dry-weather outfit.
            return rank(wardrobe, weather, preferences, today, false);
        }
        return outfits;
    }

    private static List<Outfit> rank(List<Item> wardrobe, DayWeather weather, Preferences preferences,
                                     LocalDate today, boolean needsWaterproof) {
        List<Outfit> outfits = new ArrayList<>();
        // Shoes vary slowest, so equally good neighbours differ by more than their shoes.
        for (Item shoes : required(wardrobe, SHOES)) {
            for (Item bottom : required(wardrobe, BOTTOM)) {
                for (Item outerwear : optional(wardrobe, OUTERWEAR)) {
                    if (needsWaterproof && (outerwear == null || !outerwear.waterproof())) {
                        continue;
                    }
                    for (Item midLayer : optional(wardrobe, MID_LAYER)) {
                        for (Item top : required(wardrobe, TOP)) {
                            List<Item> items = Stream.of(outerwear, midLayer, top, bottom, shoes)
                                    .filter(Objects::nonNull).toList();
                            if (clashes(items, preferences)) {
                                continue;
                            }
                            outfits.add(new Outfit(items, score(items, weather, preferences, today),
                                    reasons(items, weather, preferences, today)));
                        }
                    }
                }
            }
        }
        outfits.sort(Comparator.comparingInt(Outfit::score).reversed());
        return outfits;
    }

    private static int score(List<Item> items, DayWeather weather, Preferences preferences, LocalDate today) {
        int score = -2 * Math.abs(warmth(items) - warmthTarget(weather.lowestFeelsLike()));
        for (Item item : items) {
            if (wornRecently(item, today)) score -= 3;
            if (suits(item, preferences)) score += 1;
        }
        return score;
    }

    private static List<String> reasons(List<Item> items, DayWeather weather, Preferences preferences,
                                        LocalDate today) {
        List<String> reasons = new ArrayList<>();
        int surplus = warmth(items) - warmthTarget(weather.lowestFeelsLike());
        reasons.add(surplus < -1 ? "You may be cold in this."
                : surplus > 1 ? "You may be too warm in this."
                : "These layers suit the temperature.");
        if (weather.highestRainChance() >= RAIN_LIKELY) {
            String rain = "Rain is likely (" + weather.highestRainChance() + "%), ";
            items.stream().filter(item -> item.category() == OUTERWEAR && item.waterproof()).findFirst()
                    .ifPresentOrElse(
                            coat -> reasons.add(rain + "so the " + lowerFirst(coat.name()) + " is waterproof."),
                            () -> reasons.addFirst(rain
                                    + "but you have nothing waterproof to wear. Take an umbrella."));
        }
        for (Item item : items) {
            if (suits(item, preferences)) {
                reasons.add(upperFirst(item.colour()) + " suits you.");
            }
            if (wornRecently(item, today)) {
                reasons.add("You wore the " + lowerFirst(item.name()) + " in the last two days.");
            }
        }
        return reasons.stream().distinct().toList();
    }

    private static String lowerFirst(String text) {
        return text.substring(0, 1).toLowerCase(Locale.UK) + text.substring(1);
    }

    private static String upperFirst(String text) {
        return text.substring(0, 1).toUpperCase(Locale.UK) + text.substring(1);
    }

    private static boolean suits(Item item, Preferences preferences) {
        return (item.category() == TOP || item.category() == OUTERWEAR)
                && preferences.suitsMe().contains(item.colour());
    }

    /** Shoes and outerwear are left out: wearing those daily is normal. */
    private static boolean wornRecently(Item item, LocalDate today) {
        return item.category() != SHOES && item.category() != OUTERWEAR
                && item.lastWorn() != null && !item.lastWorn().isBefore(today.minusDays(2))
                // Keeping the same jeans on all day is fine.
                && item.lastWorn().isBefore(today);
    }

    private static boolean clashes(List<Item> items, Preferences preferences) {
        for (Item a : items) {
            for (Item b : items) {
                // Every pair comes up in both orders, so one lookup covers both.
                if (a != b && preferences.clashes().contains(new ColourPair(a.colour(), b.colour()))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int warmth(List<Item> items) {
        return items.stream()
                .filter(item -> item.category() != BOTTOM && item.category() != SHOES)
                .mapToInt(Item::warmth).sum();
    }

    private static int warmthTarget(double feelsLike) {
        if (feelsLike >= 18) return 2;
        if (feelsLike >= 12) return 4;
        if (feelsLike >= 6) return 6;
        return 8;
    }

    /** Needed categories with nothing clean in them. */
    List<Category> missing(List<Item> wardrobe) {
        return Stream.of(TOP, BOTTOM, SHOES)
                .filter(category -> required(wardrobe, category).isEmpty()).toList();
    }

    private static List<Item> required(List<Item> wardrobe, Category category) {
        return wardrobe.stream().filter(item -> item.category() == category && !item.inWash()).toList();
    }

    /** The same items, plus null for going without. */
    private static List<Item> optional(List<Item> wardrobe, Category category) {
        List<Item> choices = new ArrayList<>();
        choices.add(null);
        choices.addAll(required(wardrobe, category));
        return choices;
    }
}
