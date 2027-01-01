package com.mdshahriar.outfit;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(SignedIn.class)
@Transactional
class TimesApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void aNewAccountHasNoTimesYet() throws Exception {
        mvc.perform(get("/api/times")).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
    }

    @Test
    void savesTimesInPlaceOfTheOldOnesAndInOrderOfTheDay() throws Exception {
        save("[{\"part\":\"AFTERNOON\",\"from\":12,\"to\":17}]");
        save("[{\"part\":\"EVENING\",\"from\":17,\"to\":22},{\"part\":\"MORNING\",\"from\":8,\"to\":12}]")
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/times")).andExpect(jsonPath("$[*].part", contains("MORNING", "EVENING")))
                .andExpect(jsonPath("$[*].from", contains(8, 17)))
                .andExpect(jsonPath("$[*].to", contains(12, 22)));
    }

    /** Outside a transaction, as in real use, because a transaction would tidy up a forgotten connection. */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void openingTheAppManyTimesNeverRunsOutOfConnections() throws Exception {
        for (int visit = 0; visit < 15; visit++) {
            mvc.perform(get("/api/times")).andExpect(status().isOk());
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "[] | Choose at least one time of day.",
            "[{'part':'MORNING','from':12,'to':8}] | Each time needs to end after it starts.",
            "[{'part':'MORNING','from':8,'to':8}] | Each time needs to end after it starts.",
            "[{'part':'EVENING','from':20,'to':24}] | Each time needs to end after it starts.",
            "[{'part':'MORNING','from':8,'to':9},{'part':'MORNING','from':9,'to':10}] | Each time of day can only be used once."},
            quoteCharacter = '"')
    void refusesTimesThatMakeNoSense(String times, String message) throws Exception {
        save(times.replace('\'', '"')).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(message));
    }

    private ResultActions save(String times) throws Exception {
        return mvc.perform(put("/api/times").contentType(APPLICATION_JSON).content(times));
    }
}
