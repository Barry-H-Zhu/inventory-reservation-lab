package com.orderflow.inventory;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class InventoryRepository {
    private final JdbcTemplate jdbcTemplate;

    public InventoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean reserve(String sku, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        String sql = """
                UPDATE inventory
                SET available_quantity = available_quantity - ?
                WHERE sku = ?
                  AND available_quantity >= ?
                """;

        int updatedLines = jdbcTemplate.update(sql, quantity, sku, quantity);

        return updatedLines > 0;
    }

    public record InventoryItem(String sku, int availableQuantity) {}

    public List<InventoryItem> findAll() {
        String sql = """
                SELECT sku, available_quantity
                FROM inventory
                ORDER BY sku;
                """;

        List<InventoryItem> itemList = jdbcTemplate.query(sql,
            (rs, rowNum) -> new InventoryItem(rs.getString("sku"), rs.getInt("available_quantity")));
        return itemList;
    }
}
