package com.mdshahriar.outfit;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class ItemRepository {

    private final JdbcClient db;

    ItemRepository(JdbcClient db) {
        this.db = db;
    }

    List<Item> findAll() {
        return db.sql("SELECT * FROM item ORDER BY id").query(ItemRepository::toItem).list();
    }

    Item find(long id) {
        return db.sql("SELECT * FROM item WHERE id = ?").param(id).query(ItemRepository::toItem)
                .optional().orElseThrow(ItemNotFoundException::new);
    }

    long add(ItemDetails item, String photo) {
        KeyHolder key = new GeneratedKeyHolder();
        db.sql("INSERT INTO item (name, category, colour, warmth, waterproof, photo) VALUES (?, ?, ?, ?, ?, ?)")
                .params(item.name(), item.category().name(), item.colour(), item.warmth(), item.waterproof(), photo)
                .update(key, "id");
        return key.getKey().longValue();
    }

    void update(long id, ItemDetails item, String photo) {
        mustExist(db.sql("""
                UPDATE item SET name = ?, category = ?, colour = ?, warmth = ?, waterproof = ?, photo = ?
                WHERE id = ?""")
                .params(item.name(), item.category().name(), item.colour(), item.warmth(), item.waterproof(), photo, id)
                .update());
    }

    void setInWash(long id, boolean inWash) {
        mustExist(db.sql("UPDATE item SET in_wash = ? WHERE id = ?").params(inWash, id).update());
    }

    void setLastWorn(long id, LocalDate day) {
        mustExist(db.sql("UPDATE item SET last_worn = ? WHERE id = ?").params(day, id).update());
    }

    void delete(long id) {
        mustExist(db.sql("DELETE FROM item WHERE id = ?").param(id).update());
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
