package com.mdshahriar.outfit;

import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SignUpController {

    private final AccountRepository accounts;
    private final PasswordEncoder passwords;

    SignUpController(AccountRepository accounts, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.passwords = passwords;
    }

    @PostMapping("/api/signup")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void signUp(@RequestParam String username, @RequestParam String password) {
        if (!username.matches("[A-Za-z0-9._-]{3,30}")) {
            throw new BadRequestException(
                    "Choose a username of 3 to 30 letters, numbers, dots, dashes or underscores.");
        }
        // bcrypt reads no more than 72 bytes.
        if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("Choose a password of 8 to 72 characters.");
        }
        accounts.add(username, passwords.encode(password));
    }
}
