package com.mdshahriar.outfit;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.CookieManager;
import java.net.http.HttpClient;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

/** Starts the app for real, for the things a mock server cannot show. */
class RealServerTest {

    @TempDir
    private Path folder;

    /** Shared by every request, as a phone's browser would. */
    private final CookieManager cookies = new CookieManager();

    @Test
    void itemsPhotosAndLoginSurviveARestart() throws Exception {
        try (ConfigurableApplicationContext app = start()) {
            signUpAndLogIn(app);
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
            signUpAndLogIn(app);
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

    private RestClient client(ConfigurableApplicationContext app) {
        return RestClient.builder()
                .baseUrl("http://localhost:" + app.getEnvironment().getProperty("local.server.port"))
                .requestFactory(new JdkClientHttpRequestFactory(
                        HttpClient.newBuilder().cookieHandler(cookies).build()))
                .defaultRequest(request -> cookies.getCookieStore().getCookies().stream()
                        .filter(cookie -> cookie.getName().equals("XSRF-TOKEN"))
                        .forEach(cookie -> request.header("X-XSRF-TOKEN", cookie.getValue())))
                .defaultStatusHandler(status -> true, (request, response) -> {})
                .build();
    }

    private void signUpAndLogIn(ConfigurableApplicationContext app) {
        client(app).get().uri("/login.html").retrieve().toBodilessEntity();
        for (String path : new String[] {"/api/signup", "/api/login"}) {
            assertThat(client(app).post().uri(path + "?username=sam&password=correct horse").retrieve()
                    .toBodilessEntity().getStatusCode().value()).isEqualTo(204);
        }
        client(app).get().uri("/login.html").retrieve().toBodilessEntity();
    }

    private ResponseEntity<String> addItem(ConfigurableApplicationContext app, byte[] photo) {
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
