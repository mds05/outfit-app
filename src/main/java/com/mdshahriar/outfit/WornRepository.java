package com.mdshahriar.outfit;

import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** What was worn, on which day and for which part of it. */
@Repository
class WornRepository {

    private final JdbcClient db;
    private final ItemRepository items;

    WornRepository(JdbcClient db, ItemRepository items) {
        this.db = db;
        this.items = items;
    }

    public List<Item> load(long owner, LocalDate day, PartOfDay part) {
        List<Long> ids = db.sql("SELECT item_id FROM worn WHERE worn_on = ? AND part = ?")
                .params(day, part.name()).query(Long.class).list();
        return items.findAll(owner).stream().filter(item -> ids.contains(item.id())).toList();
    }

    /** Takes the place of anything already saved for that part of the day. */
    @Transactional
    public void replace(long owner, LocalDate day, PartOfDay part, List<Long> itemIds) {
        db.sql("""
                DELETE FROM worn WHERE worn_on = ? AND part = ?
                AND item_id IN (SELECT id FROM item WHERE account_id = ?)""")
                .params(day, part.name(), owner).update();
        for (long id : itemIds) {
            db.sql("INSERT INTO worn VALUES (?, ?, ?)").params(items.find(owner, id).id(), day, part.name()).update();
        }
    }
}
