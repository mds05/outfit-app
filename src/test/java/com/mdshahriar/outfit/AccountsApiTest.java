package com.mdshahriar.outfit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Signs up and logs in for real, with cookies, rather than pretending to be someone. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccountsApiTest {

    private static final String PASSWORD = "correct horse";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcClient db;

    @Test
    void everythingPersonalNeedsALogin() throws Exception {
        for (String path : new String[] {"/api/items", "/api/preferences", "/photos/a.jpg",
                "/api/weather?from=8&to=18", "/api/outfit?feelsLike=8&rain=0&skip=0"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
        mvc.perform(get("/login.html")).andExpect(status().isOk());
        mvc.perform(get("/style.css")).andExpect(status().isOk());
    }

    @Test
    void signsUpLogsInAndLogsOut() throws Exception {
        signUp("Sam", PASSWORD).andExpect(status().isNoContent());
        Cookie sam = logIn("sam");
        mvc.perform(get("/api/items").cookie(sam)).andExpect(status().isOk());

        mvc.perform(post("/api/logout").cookie(sam).with(csrf())).andExpect(status().isNoContent());

        mvc.perform(get("/api/items").cookie(sam)).andExpect(status().isUnauthorized());
    }

    @Test
    void refusesAWrongPasswordAndAnUnknownNameTheSameWay() throws Exception {
        signUp("sam", PASSWORD);
        for (String name : new String[] {"sam", "nobody"}) {
            mvc.perform(post("/api/login").param("username", name).param("password", "wrong password").with(csrf()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("That username and password don't match."));
        }
    }

    @Test
    void refusesATakenUsernameWhateverItsCapitals() throws Exception {
        signUp("sam", PASSWORD);
        signUp("SAM", PASSWORD).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("That username is taken. Choose another."));
    }

    @ParameterizedTest
    @CsvSource({
            "ab, correct horse, 'Choose a username of 3 to 30 letters, numbers, dots, dashes or underscores.'",
            "sam smith, correct horse, 'Choose a username of 3 to 30 letters, numbers, dots, dashes or underscores.'",
            "sam, short, Choose a password of 8 to 72 characters."})
    void refusesAnUnusableUsernameOrPassword(String username, String password, String message) throws Exception {
        signUp(username, password).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void neverStoresThePasswordItself() throws Exception {
        signUp("sam", PASSWORD);

        assertThat(db.sql("SELECT password FROM account WHERE username = 'sam'").query(String.class).single())
                .doesNotContain(PASSWORD).startsWith("{bcrypt}");
    }

    @Test
    void refusesAChangeThatDidNotComeFromTheApp() throws Exception {
        signUp("sam", PASSWORD);
        Cookie sam = logIn("sam");

        mvc.perform(item(multipart("/api/items")).cookie(sam)).andExpect(status().isForbidden());
    }

    @Test
    void nobodyCanSeeOrChangeSomeoneElsesThings() throws Exception {
        signUp("sam", PASSWORD);
        signUp("alex", PASSWORD);
        Cookie sam = logIn("sam");
        Cookie alex = logIn("alex");
        String saved = mvc.perform(item(multipart("/api/items")
                        .file(new MockMultipartFile("photo", "a.png", "image/png", WardrobeApiTest.png())))
                        .cookie(sam).with(csrf())).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(saved, "$.id");
        String photo = "/photos/" + JsonPath.read(saved, "$.photo");
        savePreferences(sam, "{\"suitsMe\":[\"navy\"],\"clashes\":[]}");
        savePreferences(alex, "{\"suitsMe\":[],\"clashes\":[]}");

        mvc.perform(get("/api/items").cookie(alex)).andExpect(jsonPath("$", empty()));
        mvc.perform(get(photo).cookie(alex)).andExpect(status().isNotFound());
        mvc.perform(item(multipart(HttpMethod.PUT, "/api/items/" + id)).cookie(alex).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(json(put("/api/items/" + id + "/wash"), "{\"inWash\":true}").cookie(alex).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(json(post("/api/worn"), "{\"part\":\"MORNING\",\"itemIds\":[" + id + "]}").cookie(alex).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/items/" + id).cookie(alex).with(csrf())).andExpect(status().isNotFound());

        mvc.perform(get("/api/items").cookie(sam)).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].inWash").value(false));
        mvc.perform(get(photo).cookie(sam)).andExpect(status().isOk());
        mvc.perform(get("/api/preferences").cookie(sam)).andExpect(jsonPath("$.suitsMe", hasSize(1)));
    }

    private ResultActions signUp(String username, String password) throws Exception {
        return mvc.perform(post("/api/signup").param("username", username).param("password", password).with(csrf()));
    }

    private Cookie logIn(String username) throws Exception {
        return mvc.perform(post("/api/login").param("username", username).param("password", PASSWORD).with(csrf()))
                .andExpect(status().isNoContent()).andReturn().getResponse().getCookie("SESSION");
    }

    private void savePreferences(Cookie who, String preferences) throws Exception {
        mvc.perform(json(put("/api/preferences"), preferences).cookie(who).with(csrf()))
                .andExpect(status().isNoContent());
    }

    private static <B extends AbstractMockHttpServletRequestBuilder<B>> B item(B request) {
        return request.param("name", "Tee").param("category", "TOP").param("colour", "white").param("warmth", "2");
    }

    private static <B extends AbstractMockHttpServletRequestBuilder<B>> B json(B request, String body) {
        return request.contentType(APPLICATION_JSON).content(body);
    }
}
