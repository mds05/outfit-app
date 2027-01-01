package com.mdshahriar.outfit;

import static com.mdshahriar.outfit.Category.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OutfitChooserTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 10);
    private static final DayWeather MILD_AND_DRY = new DayWeather(18, 0);
    private static final Preferences NO_PREFERENCES = new Preferences(Set.of(), Set.of());

    private final Item tee = item(1, "White tee", TOP, "white", 2);
    private final Item jeans = item(2, "Jeans", BOTTOM, "blue", 2);
    private final Item trainers = item(3, "Trainers", SHOES, "black", 2);

    private final OutfitChooser chooser = new OutfitChooser();

    @Test
    void picksOneTopBottomAndShoes() {
        List<Outfit> outfits = rank(MILD_AND_DRY, NO_PREFERENCES, item(4, "Navy tee", TOP, "navy", 2));

        assertThat(outfits).hasSize(2).allSatisfy(outfit ->
                assertThat(outfit.items()).extracting(Item::category)
                        .containsExactlyInAnyOrder(TOP, BOTTOM, SHOES));
    }


    @Test
    void skipsItemsInTheWash() {
        Item hoodie = inWash(item(4, "Hoodie", MID_LAYER, "grey", 3));

        assertThat(rank(new DayWeather(8, 0), NO_PREFERENCES, hoodie)).isNotEmpty()
                .allSatisfy(outfit -> assertThat(outfit.items()).doesNotContain(hoodie));
    }


    @Test
    void usesWaterproofWhenRainIsLikely() {
        Item raincoat = waterproof(item(4, "Raincoat", OUTERWEAR, "yellow", 2));
        Item denimJacket = item(5, "Denim jacket", OUTERWEAR, "blue", 2);

        assertThat(rank(new DayWeather(18, 50), NO_PREFERENCES, raincoat, denimJacket)).isNotEmpty()
                .allSatisfy(outfit -> assertThat(outfit.items()).contains(raincoat));
        assertThat(rank(new DayWeather(18, 49), NO_PREFERENCES, raincoat, denimJacket))
                .anySatisfy(outfit -> assertThat(outfit.items()).doesNotContain(raincoat));
    }


    @Test
    void matchesWarmthToWeather() {
        Item fleece = item(4, "Fleece", MID_LAYER, "grey", 4);

        List<Outfit> outfits = rank(new DayWeather(6, 0), NO_PREFERENCES, fleece);

        assertThat(outfits.getFirst().items()).contains(fleece);
    }

    @ParameterizedTest
    @CsvSource({"18, 0", "17.9, -4", "12, -4", "11.9, -8", "6, -8", "5.9, -12"})
    void warmthTargetChangesAtEachBoundary(double feelsLike, int scoreOfWarmthTwo) {
        assertThat(rank(new DayWeather(feelsLike, 0), NO_PREFERENCES).getFirst().score())
                .isEqualTo(scoreOfWarmthTwo);
    }


    @Test
    void avoidsRecentlyWornItems() {
        Item wornJumper = wornDaysAgo(1, item(4, "Grey jumper", MID_LAYER, "grey", 4));
        Item freshJumper = item(5, "Green jumper", MID_LAYER, "green", 4);

        List<Outfit> outfits = rank(new DayWeather(6, 0), NO_PREFERENCES, wornJumper, freshJumper);

        assertThat(outfits.getFirst().items()).contains(freshJumper);
    }

    @ParameterizedTest
    @CsvSource({"0, -3", "1, -3", "2, -3", "3, 0"})
    void onlyTheLastTwoDaysCountAsRecent(int daysAgo, int expectedScore) {
        List<Item> wardrobe = List.of(wornDaysAgo(daysAgo, tee), jeans, wornDaysAgo(daysAgo, trainers));

        assertThat(chooser.rank(wardrobe, MILD_AND_DRY, NO_PREFERENCES, TODAY).getFirst().score())
                .isEqualTo(expectedScore);
    }


    @ParameterizedTest
    @CsvSource({"brown, blue", "blue, brown"})
    void neverPairsClashingColours(String first, String second) {
        Item brownTee = item(4, "Brown tee", TOP, "brown", 2);
        Preferences clash = new Preferences(Set.of(), Set.of(new ColourPair(first, second)));

        assertThat(rank(MILD_AND_DRY, clash, brownTee)).isNotEmpty()
                .allSatisfy(outfit -> assertThat(outfit.items()).doesNotContain(brownTee));
    }

    @Test
    void clashWithinOneColourNeedsTwoItemsOfIt() {
        Preferences noDoubleBlue = new Preferences(Set.of(), Set.of(new ColourPair("blue", "blue")));
        Item blueTee = item(4, "Blue tee", TOP, "blue", 2);

        assertThat(rank(MILD_AND_DRY, noDoubleBlue, blueTee)).singleElement()
                .satisfies(outfit -> assertThat(outfit.items()).contains(tee, jeans));
    }


    @Test
    void suitingColourBreaksATie() {
        Item navyTee = item(4, "Navy tee", TOP, "navy", 2);

        assertThat(rank(MILD_AND_DRY, suits("navy"), navyTee).getFirst().items()).contains(navyTee);
        assertThat(rank(MILD_AND_DRY, suits("white"), navyTee).getFirst().items()).contains(tee);
    }

    @Test
    void suitingColourNeverBeatsRain() {
        Item navyBlazer = item(4, "Navy blazer", OUTERWEAR, "navy", 2);
        Item raincoat = waterproof(item(5, "Raincoat", OUTERWEAR, "yellow", 2));

        assertThat(rank(new DayWeather(12, 80), suits("navy"), navyBlazer, raincoat)).isNotEmpty()
                .allSatisfy(outfit -> assertThat(outfit.items()).contains(raincoat));
    }

    private static Preferences suits(String colour) {
        return new Preferences(Set.of(colour), Set.of());
    }


    @Test
    void explainsTheChoice() {
        Item raincoat = waterproof(item(4, "Raincoat", OUTERWEAR, "yellow", 2));

        List<String> reasons = rank(new DayWeather(12.4, 80), suits("white"), raincoat).getFirst().reasons();

        assertThat(reasons).containsExactly(
                "It feels like 12°C at the coldest, and these layers suit that.",
                "Rain is likely (80%), so the raincoat is waterproof.",
                "White suits you.");
    }

    @Test
    void admitsWhenAnOutfitIsNotIdeal() {
        List<Item> wardrobe = List.of(wornDaysAgo(1, tee), jeans, trainers);

        assertThat(chooser.rank(wardrobe, new DayWeather(-0.4, 0), NO_PREFERENCES, TODAY).getFirst().reasons())
                .containsExactly(
                        "It feels like 0°C at the coldest, so you may be cold in this.",
                        "You wore the white tee in the last two days.");
        Item parka = item(4, "Parka", TOP, "green", 5);
        assertThat(chooser.rank(List.of(parka, jeans, trainers), MILD_AND_DRY, NO_PREFERENCES, TODAY)
                .getFirst().reasons())
                .containsExactly("It feels like 18°C at the coldest, so you may be warm in this.");
    }

    @Test
    void warnsWhenRainIsLikelyButNothingIsWaterproof() {
        Item fleece = item(4, "Fleece", MID_LAYER, "grey", 2);
        Item raincoat = inWash(waterproof(item(5, "Raincoat", OUTERWEAR, "yellow", 2)));

        Outfit best = rank(new DayWeather(12, 80), NO_PREFERENCES, fleece, raincoat).getFirst();

        assertThat(best.items()).containsExactly(fleece, tee, jeans, trainers);
        assertThat(best.reasons().getFirst())
                .isEqualTo("Rain is likely (80%), but you have nothing waterproof to wear. Take an umbrella.");
    }

    @Test
    void saysWhatIsMissing() {
        List<Item> wardrobe = List.of(tee, inWash(jeans));

        assertThat(chooser.missing(wardrobe)).containsExactly(BOTTOM, SHOES);
        assertThat(chooser.rank(wardrobe, MILD_AND_DRY, NO_PREFERENCES, TODAY)).isEmpty();
        assertThat(chooser.missing(List.of(tee, jeans, trainers))).isEmpty();
    }

    private List<Outfit> rank(DayWeather weather, Preferences preferences, Item... extra) {
        List<Item> wardrobe = new ArrayList<>(List.of(extra));
        wardrobe.addAll(List.of(tee, jeans, trainers));
        return chooser.rank(wardrobe, weather, preferences, TODAY);
    }

    private static Item item(long id, String name, Category category, String colour, int warmth) {
        return new Item(id, name, category, colour, warmth, false, false, null, null);
    }

    private static Item waterproof(Item i) {
        return new Item(i.id(), i.name(), i.category(), i.colour(), i.warmth(), true, i.inWash(), i.lastWorn(), null);
    }

    private static Item inWash(Item i) {
        return new Item(i.id(), i.name(), i.category(), i.colour(), i.warmth(), i.waterproof(), true, i.lastWorn(), null);
    }

    private static Item wornDaysAgo(int days, Item i) {
        return new Item(i.id(), i.name(), i.category(), i.colour(), i.warmth(), i.waterproof(), i.inWash(),
                TODAY.minusDays(days), null);
    }
}
