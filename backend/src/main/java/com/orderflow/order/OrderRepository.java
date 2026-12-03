package com.orderflow.order;

import java.util.List;
import java.util.Optional;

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

    public Optional<String> findStatusById(long orderId) {
        String sql = "SELECT status FROM orders WHERE id = ?";

        List<String> statuses = jdbcTemplate.queryForList(sql, String.class, orderId);

        return statuses.stream().findFirst();
    }
}