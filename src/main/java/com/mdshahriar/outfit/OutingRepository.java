package com.mdshahriar.outfit;

import java.util.Comparator;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class OutingRepository {

    private final JdbcClient db;

    OutingRepository(JdbcClient db) {
        this.db = db;
    }

    /** In order of the day. Empty until the person has finished setting up. */
    public List<Outing> load(long owner) {
        return db.sql("SELECT part, from_hour, to_hour FROM outing WHERE account_id = ?").param(owner)
                .query((row, n) -> new Outing(PartOfDay.valueOf(row.getString(1)), row.getInt(2), row.getInt(3)))
                .list().stream().sorted(Comparator.comparing(Outing::part)).toList();
    }

    @Transactional
    public void replace(long owner, List<Outing> outings) {
        db.sql("DELETE FROM outing WHERE account_id = ?").param(owner).update();
        for (Outing outing : outings) {
            db.sql("INSERT INTO outing VALUES (?, ?, ?, ?)")
                    .params(owner, outing.part().name(), outing.from(), outing.to()).update();
        }
    }
}
