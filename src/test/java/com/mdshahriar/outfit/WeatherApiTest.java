package com.mdshahriar.outfit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(SignedIn.class)
class WeatherApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void offersTypingTheWeatherWhenTheForecastIsDown() throws Exception {
        mvc.perform(get("/api/weather?from=8&to=18")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("The forecast isn't available. Type in the weather instead."));
    }

    @ParameterizedTest
    @CsvSource({"18, 8", "-1, 8", "8, 24"})
    void refusesImpossibleHours(int from, int to) throws Exception {
        mvc.perform(get("/api/weather?from={from}&to={to}", from, to)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Choose a time back that is after the time you leave."));
    }
}
