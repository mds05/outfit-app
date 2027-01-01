package com.mdshahriar.outfit;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
class TodayController {

    /** Either an outfit, or a message saying why there isn't one. */
    record Suggestion(Outfit outfit, String message) {}

    record Wear(PartOfDay part, List<Long> itemIds) {}

    record Worn(PartOfDay part, List<Item> items) {}

    private final OutfitChooser chooser = new OutfitChooser();
    private final ItemRepository items;
    private final PreferencesRepository preferences;
    private final WornRepository worn;
    private final Clock clock;

    TodayController(ItemRepository items, PreferencesRepository preferences, WornRepository worn, Clock clock) {
        this.items = items;
        this.preferences = preferences;
        this.worn = worn;
        this.clock = clock;
    }

    /**
     * {@code skip} is how many better outfits have already been turned down. {@code avoid} holds the tops in the
     * day's other outfits, which are only repeated when there is nothing else.
     */
    @GetMapping("/api/outfit")
    Suggestion outfit(@AuthenticationPrincipal Account me, @RequestParam double feelsLike, @RequestParam int rain,
                       @RequestParam int skip, @RequestParam(defaultValue = "") Set<Long> avoid) {
        List<Item> wardrobe = items.findAll(me.id());
        List<Category> missing = chooser.missing(wardrobe);
        if (!missing.isEmpty()) {
            return new Suggestion(null, "You need a clean " + list(missing) + " to make an outfit.");
        }
        List<Outfit> outfits = chooser.rank(wardrobe, new DayWeather(feelsLike, rain), preferences.load(me.id()),
                LocalDate.now(clock));
        if (outfits.isEmpty()) {
            return new Suggestion(null, "Every outfit you could make has colours you marked as a clash.");
        }
        List<Outfit> different = outfits.stream()
                .filter(outfit -> outfit.items().stream().noneMatch(item -> avoid.contains(item.id()))).toList();
        if (!different.isEmpty()) outfits = different;
        if (skip >= outfits.size()) {
            return new Suggestion(null, "That was the last outfit for today.");
        }
        return new Suggestion(outfits.get(skip), null);
    }

    @PostMapping("/api/worn")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void wear(@AuthenticationPrincipal Account me, @RequestBody Wear wear) {
        worn.replace(me.id(), LocalDate.now(clock), wear.part(), wear.itemIds());
    }

    @GetMapping("/api/worn")
    List<Worn> wornToday(@AuthenticationPrincipal Account me) {
        return Stream.of(PartOfDay.values())
                .map(part -> new Worn(part, worn.load(me.id(), LocalDate.now(clock), part)))
                .filter(outfit -> !outfit.items().isEmpty()).toList();
    }

    /** "top", "top and bottom" or "top, bottom and pair of shoes". */
    private static String list(List<Category> categories) {
        List<String> names = categories.stream().map(category -> switch (category) {
            case TOP -> "top";
            case BOTTOM -> "bottom";
            case SHOES -> "pair of shoes";
            case MID_LAYER, OUTERWEAR -> throw new IllegalArgumentException(category + " is optional");
        }).toList();
        int last = names.size() - 1;
        return last == 0 ? names.getFirst()
                : String.join(", ", names.subList(0, last)) + " and " + names.getLast();
    }
}
