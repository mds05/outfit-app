package com.mdshahriar.outfit;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
class TodayController {

    /** Either an outfit, or a message saying why there isn't one. */
    record Suggestion(Outfit outfit, String message) {}

    record Worn(List<Long> itemIds) {}

    private final OutfitChooser chooser = new OutfitChooser();
    private final ItemRepository items;
    private final PreferencesRepository preferences;
    private final Clock clock;

    TodayController(ItemRepository items, PreferencesRepository preferences, Clock clock) {
        this.items = items;
        this.preferences = preferences;
        this.clock = clock;
    }

    /** {@code skip} is how many better outfits have already been turned down. */
    @GetMapping("/api/outfit")
    public Suggestion outfit(@AuthenticationPrincipal Account me, @RequestParam double feelsLike, @RequestParam int rain,
                             @RequestParam int skip) {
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
        if (skip >= outfits.size()) {
            return new Suggestion(null, "That was the last outfit for today.");
        }
        return new Suggestion(outfits.get(skip), null);
    }

    @PostMapping("/api/worn")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void wear(@AuthenticationPrincipal Account me, @RequestBody Worn worn) {
        for (long id : worn.itemIds()) items.setLastWorn(me.id(), id, LocalDate.now(clock));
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
