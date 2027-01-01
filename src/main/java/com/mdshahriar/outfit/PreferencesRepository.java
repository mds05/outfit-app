package com.mdshahriar.outfit;

import java.util.HashSet;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class PreferencesRepository {

    private final JdbcClient db;

    PreferencesRepository(JdbcClient db) {
        this.db = db;
    }

    public Preferences load(long owner) {
        Set<String> suitsMe = db.sql("SELECT colour FROM suiting_colour WHERE account_id = ?").param(owner)
                .query(String.class).set();
        Set<ColourPair> clashes = db.sql("SELECT first_colour, second_colour FROM colour_clash WHERE account_id = ?").param(owner)
                .query((row, n) -> new ColourPair(row.getString(1), row.getString(2))).set();
        return new Preferences(suitsMe, clashes);
    }

    @Transactional
    public void replace(long owner, Preferences preferences) {
        db.sql("DELETE FROM suiting_colour WHERE account_id = ?").param(owner).update();
        db.sql("DELETE FROM colour_clash WHERE account_id = ?").param(owner).update();
        for (String colour : normalise(preferences.suitsMe())) {
            db.sql("INSERT INTO suiting_colour VALUES (?, ?)").params(owner, colour).update();
        }
        for (ColourPair pair : inOrder(preferences.clashes())) {
            db.sql("INSERT INTO colour_clash VALUES (?, ?, ?)").params(owner, pair.first(), pair.second()).update();
        }
    }

    private static Set<String> normalise(Set<String> colours) {
        Set<String> result = new HashSet<>();
        for (String colour : colours) result.add(ItemDetails.normaliseColour(colour));
        return result;
    }

    /** Black with brown is the same clash as brown with black, so keep one of them. */
    private static Set<ColourPair> inOrder(Set<ColourPair> pairs) {
        Set<ColourPair> result = new HashSet<>();
        for (ColourPair pair : pairs) {
            String a = ItemDetails.normaliseColour(pair.first());
            String b = ItemDetails.normaliseColour(pair.second());
            result.add(a.compareTo(b) <= 0 ? new ColourPair(a, b) : new ColourPair(b, a));
        }
        return result;
    }
}
