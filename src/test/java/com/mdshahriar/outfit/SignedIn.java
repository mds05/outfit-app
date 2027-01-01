package com.mdshahriar.outfit;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;

/** Import this to send every request as someone who is already logged in. */
@TestConfiguration
class SignedIn {

    @Bean
    MockMvcBuilderCustomizer signedIn(AccountRepository accounts) {
        accounts.add("tester", "not a real password");
        Account tester = accounts.loadUserByUsername("tester");
        return builder -> builder.defaultRequest(get("/").with(user(tester)).with(csrf()));
    }
}
