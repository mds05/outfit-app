package com.mdshahriar.outfit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.RequestMatcher;
import org.springframework.web.client.RestClient;

class WeatherServiceTest {

    private static final RequestMatcher ANY_REQUEST = request -> {};

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer openMeteo = MockRestServiceServer.bindTo(builder).build();

    @Test
    void usesOnlyTheHoursYouAreOut() {
        openMeteo.expect(ANY_REQUEST)
                .andRespond(withSuccess(new ClassPathResource("forecast.json"), MediaType.APPLICATION_JSON));

        // Colder at 09:00 and wetter from 16:00, so either would show if it leaked in.
        assertThat(on("2027-01-01").between(13, 15)).isEqualTo(new DayWeather(0.4, 73));
    }

    @Test
    void asksForChesterInLondonTime() {
        openMeteo.expect(queryParam("latitude", "53.19")).andExpect(queryParam("longitude", "-2.89"))
                .andExpect(queryParam("timezone", "Europe/London"))
                .andExpect(queryParam("hourly", "apparent_temperature,precipitation_probability"))
                .andRespond(withSuccess(new ClassPathResource("forecast.json"), MediaType.APPLICATION_JSON));

        on("2027-01-01").between(8, 18);

        openMeteo.verify();
    }

    @Test
    void saysWhenTheServiceIsDown() {
        openMeteo.expect(ANY_REQUEST).andRespond(withServerError());

        assertThatThrownBy(() -> on("2027-01-01").between(8, 18)).isInstanceOf(WeatherUnavailableException.class);
    }

    @Test
    void neverUsesAnotherDaysForecast() {
        openMeteo.expect(ANY_REQUEST)
                .andRespond(withSuccess(new ClassPathResource("forecast.json"), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> on("2027-01-02").between(8, 18)).isInstanceOf(WeatherUnavailableException.class);
    }

    @Test
    void treatsAnHourWithNoReadingAsUnavailable() {
        openMeteo.expect(ANY_REQUEST).andRespond(withSuccess("""
                {"hourly":{"time":["2027-01-01T08:00"],"apparent_temperature":[null],
                "precipitation_probability":[10]}}""", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> on("2027-01-01").between(8, 8)).isInstanceOf(WeatherUnavailableException.class);
    }

    private WeatherService on(String date) {
        return new WeatherService(builder.build(),
                Clock.fixed(Instant.parse(date + "T09:00:00Z"), ZoneId.of("Europe/London")));
    }
}
