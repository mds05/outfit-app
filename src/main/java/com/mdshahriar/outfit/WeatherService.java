package com.mdshahriar.outfit;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/** Gets today's forecast for Chester from Open-Meteo. */
@Service
class WeatherService {

    private static final String FORECAST = "/v1/forecast?latitude=53.19&longitude=-2.89"
            + "&hourly=apparent_temperature,precipitation_probability&timezone=Europe/London&forecast_days=1";

    record Forecast(Hourly hourly) {}

    /** Three lists in the same order: the first reading of each belongs to the first time. */
    record Hourly(List<LocalDateTime> time,
                  @JsonProperty("apparent_temperature") List<Double> feelsLike,
                  @JsonProperty("precipitation_probability") List<Integer> rainChance) {}

    private final RestClient openMeteo;
    private final Clock clock;

    WeatherService(RestClient openMeteo, Clock clock) {
        this.openMeteo = openMeteo;
        this.clock = clock;
    }

    /** The coldest and wettest it gets today, counting both the first and last hour. */
    DayWeather between(int fromHour, int toHour) {
        try {
            return summarise(openMeteo.get().uri(FORECAST).retrieve().body(Forecast.class).hourly(),
                    fromHour, toHour);
        } catch (RuntimeException e) {
            // No connection, an error reply, or one with readings missing: all mean there is no forecast to use.
            throw new WeatherUnavailableException(e);
        }
    }

    private DayWeather summarise(Hourly hourly, int fromHour, int toHour) {
        LocalDate today = LocalDate.now(clock);
        double lowestFeelsLike = Double.MAX_VALUE;
        int highestRainChance = 0;
        for (int hour = fromHour; hour <= toHour; hour++) {
            int i = hourly.time().indexOf(today.atTime(hour, 0));
            lowestFeelsLike = Math.min(lowestFeelsLike, hourly.feelsLike().get(i));
            highestRainChance = Math.max(highestRainChance, hourly.rainChance().get(i));
        }
        return new DayWeather(lowestFeelsLike, highestRainChance);
    }
}
