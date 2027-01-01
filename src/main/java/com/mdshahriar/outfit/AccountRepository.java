package com.mdshahriar.outfit;

import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Repository;

/** Usernames are stored in lower case, so capitals never matter when logging in. */
@Repository
class AccountRepository implements UserDetailsService {

    private final JdbcClient db;

    AccountRepository(JdbcClient db) {
        this.db = db;
    }

    void add(String username, String hashedPassword) {
        try {
            db.sql("INSERT INTO account (username, password) VALUES (?, ?)")
                    .params(username.toLowerCase(Locale.UK), hashedPassword).update();
        } catch (DuplicateKeyException e) {
            throw new BadRequestException("That username is taken. Choose another.");
        }
    }

    @Override
    public Account loadUserByUsername(String username) {
        return db.sql("SELECT id, username, password FROM account WHERE username = ?")
                .param(username.toLowerCase(Locale.UK))
                .query((row, n) -> new Account(row.getLong(1), row.getString(2), row.getString(3)))
                .optional().orElseThrow(() -> new UsernameNotFoundException("No such account"));
    }
}
