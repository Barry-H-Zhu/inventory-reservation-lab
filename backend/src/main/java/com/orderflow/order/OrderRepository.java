package com.orderflow.order;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepository {
    private final JdbcTemplate jdbcTemplate;

    public OrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long createReservedOrder() {
        String sql = """
                INSERT INTO orders (status)
                VALUES ('RESERVED')
                RETURNING id
                """;

        Long id = jdbcTemplate.queryForObject(sql, Long.class);

        return id;
    }

    public void addOrderItem(long orderId, String sku, int quantity) {
        String sql = """
                INSERT INTO order_items (order_id, sku, quantity)
                VALUES (?, ?, ?)
                """;

        jdbcTemplate.update(sql, orderId, sku, quantity);
    }
}