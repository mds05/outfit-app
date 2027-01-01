package com.mdshahriar.outfit;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/** Every method takes the owner, so nobody can reach another person's items. */
@Repository
class ItemRepository {

    private final JdbcClient db;

    ItemRepository(JdbcClient db) {
        this.db = db;
    }

    List<Item> findAll(long owner) {
        return db.sql("SELECT * FROM item WHERE account_id = ? ORDER BY id").param(owner).query(ItemRepository::toItem).list();
    }

    Item find(long owner, long id) {
        return db.sql("SELECT * FROM item WHERE account_id = ? AND id = ?").params(owner, id).query(ItemRepository::toItem)
                .optional().orElseThrow(ItemNotFoundException::new);
    }

    long add(long owner, ItemDetails item, String photo) {
        KeyHolder key = new GeneratedKeyHolder();
        db.sql("INSERT INTO item (account_id, name, category, colour, warmth, waterproof, photo)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?)")
                .params(owner, item.name(), item.category().name(), item.colour(), item.warmth(), item.waterproof(),
                        photo)
                .update(key, "id");
        return key.getKey().longValue();
    }

    void update(long owner, long id, ItemDetails item, String photo) {
        mustExist(db.sql("""
                UPDATE item SET name = ?, category = ?, colour = ?, warmth = ?, waterproof = ?, photo = ?
                WHERE account_id = ? AND id = ?""")
                .params(item.name(), item.category().name(), item.colour(), item.warmth(), item.waterproof(), photo,
                        owner, id)
                .update());
    }

    void setInWash(long owner, long id, boolean inWash) {
        mustExist(db.sql("UPDATE item SET in_wash = ? WHERE account_id = ? AND id = ?")
                .params(inWash, owner, id).update());
    }

    void setLastWorn(long owner, long id, LocalDate day) {
        mustExist(db.sql("UPDATE item SET last_worn = ? WHERE account_id = ? AND id = ?")
                .params(day, owner, id).update());
    }

    void delete(long owner, long id) {
        mustExist(db.sql("DELETE FROM item WHERE account_id = ? AND id = ?").params(owner, id).update());
    }

    private static void mustExist(int rowsChanged) {
        if (rowsChanged == 0) throw new ItemNotFoundException();
    }

    private static Item toItem(ResultSet row, int rowNumber) throws SQLException {
        return new Item(row.getLong("id"), row.getString("name"), Category.valueOf(row.getString("category")),
                row.getString("colour"), row.getInt("warmth"), row.getBoolean("waterproof"),
                row.getBoolean("in_wash"), row.getObject("last_worn", LocalDate.class), row.getString("photo"));
    }
}
