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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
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
    void wearingAnOutfitPushesItDownTheList() throws Exception {
        int tee = add("Tee", "TOP", "white");
        add("Navy tee", "TOP", "navy");
        add("Jeans", "BOTTOM", "blue");
        add("Trainers", "SHOES", "black");
        outfit(0).andExpect(jsonPath("$.outfit.items[*].name", hasItem("Tee")));

        wear(tee).andExpect(status().isNoContent());

        outfit(0).andExpect(jsonPath("$.outfit.items[*].name", hasItem("Navy tee")));
    }

    @Test
    void cannotWearAnItemThatIsGone() throws Exception {
        wear(999_999).andExpect(status().isNotFound());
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

    private ResultActions wear(int id) throws Exception {
        return mvc.perform(post("/api/worn").contentType(APPLICATION_JSON).content("{\"itemIds\":[" + id + "]}"));
    }

    private ResultActions savePreferences(String json) throws Exception {
        return mvc.perform(put("/api/preferences").contentType(APPLICATION_JSON).content(json));
    }

    private int add(String name, String category, String colour) throws Exception {
        return JsonPath.read(mvc.perform(multipart("/api/items").param("name", name).param("category", category)
                .param("colour", colour).param("warmth", "2")).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
