package com.mdshahriar.outfit;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

/** Starts the app for real, for the things a mock server cannot show. */
class RealServerTest {

    @TempDir
    private Path folder;

    @Test
    void itemsAndPhotosSurviveARestart() throws Exception {
        try (ConfigurableApplicationContext app = start()) {
            assertThat(addItem(app, WardrobeApiTest.png()).getStatusCode().value()).isEqualTo(201);
        }
        try (ConfigurableApplicationContext app = start()) {
            String items = client(app).get().uri("/api/items").retrieve().body(String.class);
            assertThat(items).contains("\"name\":\"Tee\"");
            String photo = items.replaceAll(".*\"photo\":\"([^\"]+)\".*", "$1");
            assertThat(client(app).get().uri("/photos/" + photo).retrieve().body(byte[].class))
                    .isEqualTo(WardrobeApiTest.png());
        }
    }

    @Test
    void refusesAHugePhotoWithAClearMessage() {
        try (ConfigurableApplicationContext app = start()) {
            ResponseEntity<String> response = addItem(app, new byte[12 * 1024 * 1024]);

            assertThat(response.getStatusCode().value()).isEqualTo(413);
            assertThat(response.getBody()).contains("That photo is too big. Choose one under 10 MB.");
        }
    }

    private ConfigurableApplicationContext start() {
        return SpringApplication.run(OutfitApplication.class, "--server.port=0",
                "--spring.datasource.url=jdbc:h2:file:" + folder.resolve("outfit").toAbsolutePath(),
                "--outfit.photos=" + folder.resolve("photos"));
    }

    private static RestClient client(ConfigurableApplicationContext app) {
        return RestClient.builder()
                .baseUrl("http://localhost:" + app.getEnvironment().getProperty("local.server.port"))
                .defaultStatusHandler(status -> true, (request, response) -> {})
                .build();
    }

    private static ResponseEntity<String> addItem(ConfigurableApplicationContext app, byte[] photo) {
        LinkedMultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("name", "Tee");
        form.add("category", "TOP");
        form.add("colour", "white");
        form.add("warmth", "2");
        form.add("photo", new ByteArrayResource(photo) {
            @Override
            public String getFilename() {
                return "tee.png";
            }
        });
        return client(app).post().uri("/api/items").body(form).retrieve().toEntity(String.class);
    }
}
