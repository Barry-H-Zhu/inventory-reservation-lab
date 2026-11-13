package com.orderflow.inventory;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class InventoryRepositoryTest {
    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void rejectsReservationWhenStockIsInsufficient() {
        String sku = "TEST-LOW-STOCK";
        jdbcTemplate.update(
                "INSERT INTO inventory (sku, available_quantity) VALUES (?, ?)",
                sku, 1
        );

        boolean reserved = inventoryRepository.reserve(sku, 3);
        assertFalse(reserved);

        Integer remaining = jdbcTemplate.queryForObject(
                "SELECT available_quantity FROM inventory WHERE sku = ?",
                Integer.class, sku
        );
        assertEquals(1, remaining);
    }

    @Test
    void reservesAllAvailableStock() {
        String sku = "TEST-EXACT-STOCK";
        jdbcTemplate.update(
            "INSERT INTO inventory (sku, available_quantity) VALUES (?, ?)",
            sku, 3
        );

        boolean reserved = inventoryRepository.reserve(sku, 3);
        assertTrue(reserved);

        Integer remaining = jdbcTemplate.queryForObject(
            "SELECT available_quantity FROM inventory WHERE sku = ?",
            Integer.class, sku
        );
        assertEquals(0, remaining);
    }
}
