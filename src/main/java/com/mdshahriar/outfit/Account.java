package com.mdshahriar.outfit;

import java.util.List;
import org.springframework.security.core.userdetails.User;

/** The person who is logged in. */
class Account extends User {

    private final long id;

    Account(long id, String username, String password) {
        super(username, password, List.of());
        this.id = id;
    }

    long id() {
        return id;
    }
}
