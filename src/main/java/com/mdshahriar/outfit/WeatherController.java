package com.mdshahriar.outfit;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class WeatherController {

    private final WeatherService weather;

    WeatherController(WeatherService weather) {
        this.weather = weather;
    }

    @GetMapping("/api/weather")
    DayWeather between(@RequestParam int from, @RequestParam int to) {
        if (from < 0 || from > to || to > 23) {
            throw new BadRequestException("Choose a time back that is after the time you leave.");
        }
        return weather.between(from, to);
    }
}
