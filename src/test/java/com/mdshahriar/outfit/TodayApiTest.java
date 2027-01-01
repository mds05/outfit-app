package com.mdshahriar.outfit;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Clock;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Each test's changes are rolled back, so every test starts with an empty wardrobe. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(SignedIn.class)
@Transactional
class TodayApiTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcClient db;
    @Autowired
    private Clock clock;

    @Test
    void suggestsAnOutfitThenSaysWhenThereAreNoMore() throws Exception {
        add("Tee", "TOP", "white");
        add("Jeans", "BOTTOM", "blue");
        add("Trainers", "SHOES", "black");

        outfit(0).andExpect(jsonPath("$.outfit.items[*].name", contains("Tee", "Jeans", "Trainers")))
                .andExpect(jsonPath("$.outfit.reasons", contains("These layers suit the temperature.")))
                .andExpect(jsonPath("$.message").value(nullValue()));
        outfit(1).andExpect(jsonPath("$.outfit").value(nullValue()))
                .andExpect(jsonPath("$.message").value("That was the last outfit for today."));
    }

    @Test
    void saysWhichCleanClothesAreMissing() throws Exception {
        outfit(0).andExpect(jsonPath("$.message")
                .value("You need a clean top, bottom and pair of shoes to make an outfit."));
        add("Tee", "TOP", "white");
        outfit(0).andExpect(jsonPath("$.message")
                .value("You need a clean bottom and pair of shoes to make an outfit."));
        add("Jeans", "BOTTOM", "blue");
        outfit(0).andExpect(jsonPath("$.message").value("You need a clean pair of shoes to make an outfit."));
    }

    @Test
    void saysWhenClashesRuleOutEverything() throws Exception {
        add("Tee", "TOP", "white");
        add("Jeans", "BOTTOM", "blue");
        add("Trainers", "SHOES", "black");
        savePreferences("""
                {"suitsMe":[],"clashes":[{"first":"Blue","second":"White"}]}""").andExpect(status().isNoContent());

        outfit(0).andExpect(jsonPath("$.message")
                .value("Every outfit you could make has colours you marked as a clash."));
    }

    @Test
    void usesADifferentTopFromTheRestOfTheDayWhenThereIsOne() throws Exception {
        int tee = add("Tee", "TOP", "white");
        add("Jeans", "BOTTOM", "blue");
        add("Trainers", "SHOES", "black");
        avoiding(tee).andExpect(jsonPath("$.outfit.items[*].name", hasItem("Tee")));

        add("Navy tee", "TOP", "navy");

        avoiding(tee).andExpect(jsonPath("$.outfit.items[*].name", hasItem("Navy tee")));
    }

    @Test
    void remembersWhatYouWoreForEachPartOfToday() throws Exception {
        int tee = add("Tee", "TOP", "white");
        int shirt = add("Shirt", "TOP", "blue");
        wear("MORNING", tee).andExpect(status().isNoContent());
        wear("EVENING", tee);
        wear("EVENING", shirt);

        mvc.perform(get("/api/worn"))
                .andExpect(jsonPath("$[*].part", contains("MORNING", "EVENING")))
                .andExpect(jsonPath("$[0].items[*].name", contains("Tee")))
                .andExpect(jsonPath("$[1].items[*].name", contains("Shirt")));
    }

    @Test
    void changingYourMindMeansTheFirstChoiceWasNotWorn() throws Exception {
        int tee = add("Tee", "TOP", "white");
        int shirt = add("Shirt", "TOP", "blue");
        wear("MORNING", tee);
        wear("MORNING", shirt);

        mvc.perform(get("/api/items")).andExpect(jsonPath("$[0].lastWorn").value(nullValue()))
                .andExpect(jsonPath("$[1].lastWorn").value(LocalDate.now(clock).toString()));
    }

    @Test
    void aNewDayStartsWithNothingWorn() throws Exception {
        int tee = add("Tee", "TOP", "white");
        wear("MORNING", tee);
        db.sql("UPDATE worn SET worn_on = worn_on - 1").update();

        mvc.perform(get("/api/worn")).andExpect(jsonPath("$", empty()));
        mvc.perform(get("/api/items"))
                .andExpect(jsonPath("$[0].lastWorn").value(LocalDate.now(clock).minusDays(1).toString()));
    }

    @Test
    void anItemYouHaveWornCanStillBeDeleted() throws Exception {
        int tee = add("Tee", "TOP", "white");
        wear("MORNING", tee);

        mvc.perform(delete("/api/items/{id}", tee)).andExpect(status().isNoContent());

        mvc.perform(get("/api/worn")).andExpect(jsonPath("$", empty()));
    }

    @Test
    void cannotWearAnItemThatIsGone() throws Exception {
        wear("MORNING", 999_999).andExpect(status().isNotFound());
    }

    @Test
    void savesPreferencesInPlaceOfTheOldOnes() throws Exception {
        savePreferences("""
                {"suitsMe":["red"],"clashes":[{"first":"red","second":"pink"}]}""");
        savePreferences("""
                {"suitsMe":["Navy "," teal"],"clashes":[{"first":"brown","second":"Black"},
                {"first":"black","second":"brown"}]}""").andExpect(status().isNoContent());

        mvc.perform(get("/api/preferences"))
                .andExpect(jsonPath("$.suitsMe", containsInAnyOrder("navy", "teal")))
                .andExpect(jsonPath("$.clashes.length()").value(1))
                .andExpect(jsonPath("$.clashes[0].first").value("black"))
                .andExpect(jsonPath("$.clashes[0].second").value("brown"));
    }

    @Test
    void startsWithNoPreferences() throws Exception {
        mvc.perform(get("/api/preferences")).andExpect(jsonPath("$.suitsMe", empty()))
                .andExpect(jsonPath("$.clashes", empty()));
    }

    @Test
    void offersAStarterListForSkinToneAndUndertone() throws Exception {
        mvc.perform(get("/api/starter-colours?tone=DEEP&undertone=WARM"))
                .andExpect(jsonPath("$", hasItem("olive"))).andExpect(jsonPath("$", hasItem("white")));
        mvc.perform(get("/api/starter-colours?tone=LIGHT&undertone=COOL"))
                .andExpect(jsonPath("$", hasItem("light blue"))).andExpect(jsonPath("$", hasItem("burgundy")));
    }

    private ResultActions outfit(int skip) throws Exception {
        return mvc.perform(get("/api/outfit?feelsLike=18&rain=0&skip={skip}", skip)).andExpect(status().isOk());
    }

    private ResultActions avoiding(int id) throws Exception {
        return mvc.perform(get("/api/outfit?feelsLike=18&rain=0&skip=0&avoid={id}", id));
    }

    private ResultActions wear(String part, int id) throws Exception {
        return mvc.perform(post("/api/worn").contentType(APPLICATION_JSON)
                .content("{\"part\":\"" + part + "\",\"itemIds\":[" + id + "]}"));
    }

    private ResultActions savePreferences(String json) throws Exception {
        return mvc.perform(put("/api/preferences").contentType(APPLICATION_JSON).content(json));
    }

    private int add(String name, String category, String colour) throws Exception {
        return JsonPath.read(mvc.perform(multipart("/api/items").param("name", name).param("category", category)
                .param("colour", colour).param("warmth", "2")).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
