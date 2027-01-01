package com.mdshahriar.outfit;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@Import(SignedIn.class)
class WardrobeApiTest {

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void emptyTheWardrobe() throws Exception {
        List<Integer> ids = JsonPath.read(
                mvc.perform(get("/api/items")).andReturn().getResponse().getContentAsString(), "$[*].id");
        for (int id : ids) mvc.perform(delete("/api/items/{id}", id));
    }

    @Test
    void addsAnItem() throws Exception {
        mvc.perform(details(multipart("/api/items"), " Raincoat ", "OUTERWEAR", "Navy", "3").param("waterproof", "true"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/items")).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Raincoat"))
                .andExpect(jsonPath("$[0].category").value("OUTERWEAR"))
                .andExpect(jsonPath("$[0].colour").value("navy"))
                .andExpect(jsonPath("$[0].warmth").value(3))
                .andExpect(jsonPath("$[0].waterproof").value(true))
                .andExpect(jsonPath("$[0].inWash").value(false))
                .andExpect(jsonPath("$[0].photo").value(nullValue()));
    }

    @Test
    void editsAnItemAndKeepsItsPhotoAndWashState() throws Exception {
        int id = add(new MockMultipartFile("photo", "tee.png", "image/png", png()));
        mvc.perform(wash(id, true)).andExpect(status().isNoContent());

        mvc.perform(details(multipart(HttpMethod.PUT, "/api/items/{id}", id), "Old tee", "TOP", "grey", "1"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/items"))
                .andExpect(jsonPath("$[0].name").value("Old tee"))
                .andExpect(jsonPath("$[0].colour").value("grey"))
                .andExpect(jsonPath("$[0].inWash").value(true))
                .andExpect(jsonPath("$[0].photo").value(endsWith(".png")));
    }

    @Test
    void marksAnItemCleanAgain() throws Exception {
        int id = add(null);
        mvc.perform(wash(id, true));
        mvc.perform(wash(id, false)).andExpect(status().isNoContent());

        mvc.perform(get("/api/items")).andExpect(jsonPath("$[0].inWash").value(false));
    }

    @Test
    void servesAPhotoUntilItsItemIsDeleted() throws Exception {
        byte[] photo = png();
        int id = add(new MockMultipartFile("photo", "../../tee.png", "image/png", photo));
        String url = photoUrl();
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().bytes(photo));

        mvc.perform(delete("/api/items/{id}", id)).andExpect(status().isNoContent());

        mvc.perform(get("/api/items")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    void replacingAPhotoRemovesTheOldOne() throws Exception {
        int id = add(new MockMultipartFile("photo", "a.png", "image/png", png()));
        String oldUrl = photoUrl();

        mvc.perform(details(multipart(HttpMethod.PUT, "/api/items/{id}", id)
                .file(new MockMultipartFile("photo", "b.png", "image/png", png())), "Tee", "TOP", "white", "2"))
                .andExpect(status().isOk());

        mvc.perform(get(oldUrl)).andExpect(status().isNotFound());
        mvc.perform(get(photoUrl())).andExpect(status().isOk());
    }

    @Test
    void refusesAFileThatIsNotAnImage() throws Exception {
        MockMultipartFile fake = new MockMultipartFile("photo", "tee.jpg", "image/jpeg", "not a photo".getBytes());

        mvc.perform(details(multipart("/api/items").file(fake), "Tee", "TOP", "white", "2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("That file isn't a photo the app can use. Choose a JPEG or PNG."));

        mvc.perform(get("/api/items")).andExpect(jsonPath("$", hasSize(0)));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
            "' ', TOP, white, 2, Give the item a name of up to 60 characters.",
            "Tee, -, white, 2, Choose what type of item it is.",
            "Tee, HAT, white, 2, Check the item's details and try again.",
            "Tee, TOP, ' ', 2, Choose a colour.",
            "Tee, TOP, white, 0, Choose a warmth from 1 to 5.",
            "Tee, TOP, white, 6, Choose a warmth from 1 to 5.",
            "Tee, TOP, white, -, Choose a warmth from 1 to 5."})
    void refusesBadDetails(String name, String category, String colour, String warmth, String message)
            throws Exception {
        mvc.perform(details(multipart("/api/items"), name, category, colour, warmth))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void saysWhenAnItemNoLongerExists() throws Exception {
        mvc.perform(wash(999_999, true)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("That item is no longer in your wardrobe."));
        mvc.perform(details(multipart(HttpMethod.PUT, "/api/items/999999"), "Tee", "TOP", "white", "2"))
                .andExpect(status().isNotFound());
    }

    private int add(MockMultipartFile photo) throws Exception {
        MockMultipartHttpServletRequestBuilder request = multipart("/api/items");
        if (photo != null) request.file(photo);
        String body = mvc.perform(details(request, "Tee", "TOP", "white", "2"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private String photoUrl() throws Exception {
        String body = mvc.perform(get("/api/items")).andReturn().getResponse().getContentAsString();
        return "/photos/" + JsonPath.read(body, "$[0].photo");
    }

    private static MockMultipartHttpServletRequestBuilder details(MockMultipartHttpServletRequestBuilder request,
            String name, String category, String colour, String warmth) {
        if (name != null) request.param("name", name);
        if (category != null) request.param("category", category);
        if (colour != null) request.param("colour", colour);
        if (warmth != null) request.param("warmth", warmth);
        return request;
    }

    private static org.springframework.test.web.servlet.RequestBuilder wash(int id, boolean inWash) {
        return put("/api/items/{id}/wash", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"inWash\":" + inWash + "}");
    }

    static byte[] png() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }
}
