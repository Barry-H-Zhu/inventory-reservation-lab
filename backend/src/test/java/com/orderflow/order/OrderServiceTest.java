package com.orderflow.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class OrderServiceTest {
    @Autowired
    private OrderService orderService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private OrderRepository orderRepository;

    @Test
    void placeOrderAndReservesStock() {
        String sku = "TEST-PLACE-ORDER";
        jdbcTemplate.update(
            "INSERT INTO inventory (sku,available_quantity) VALUES (?, ?)",
            sku, 5
        );

        long orderId = orderService.placeOrder(sku, 2);

        Integer remaining = jdbcTemplate.queryForObject(
            "SELECT available_quantity FROM inventory WHERE sku = ?",
            Integer.class, sku
        );
        assertEquals(3, remaining);

        Optional<String> status = orderService.findOrderStatus(orderId);
        assertEquals(Optional.of("RESERVED"), status);

        Integer quantity = jdbcTemplate.queryForObject(
            "SELECT quantity FROM order_items WHERE order_id = ? AND sku = ?",
            Integer.class, orderId, sku
        );
        assertEquals(2, quantity);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void rollsBackWhenAddingOrderItemFails() {
        String sku = "TEST-ORDER-ROLLBACK";
        jdbcTemplate.update(
                "INSERT INTO inventory (sku, available_quantity) VALUES (?, ?)",
                sku, 5
        );

        try {
            doThrow(new IllegalStateException("Simulated order item failure"))
                    .when(orderRepository).addOrderItem(anyLong(), eq(sku), eq(2));

            assertThrows(IllegalStateException.class, () -> orderService.placeOrder(sku, 2));

            ArgumentCaptor<Long> orderId = ArgumentCaptor.forClass(Long.class);
            verify(orderRepository).addOrderItem(orderId.capture(), eq(sku), eq(2));

            Integer remaining = jdbcTemplate.queryForObject(
                    "SELECT available_quantity FROM inventory WHERE sku = ?",
                    Integer.class, sku
            );
            assertEquals(5, remaining);

            Long orderCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM orders WHERE id = ?",
                    Long.class, orderId.getValue()
            );
            assertEquals(0L, orderCount);
        } finally {
            jdbcTemplate.update("DELETE FROM inventory WHERE sku = ?", sku);
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void onlyOneOrderCanReserveTheLastUnit() throws Exception {
        String sku = "TEST-RACE-" + UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO inventory (sku, available_quantity) VALUES (?, ?)",
                sku, 1
        );

        CyclicBarrier start = new CyclicBarrier(2);

        try (ExecutorService buyers = Executors.newFixedThreadPool(2)) {
            Future<Boolean> first = buyers.submit(buyLastUnit(sku, start));
            Future<Boolean> second = buyers.submit(buyLastUnit(sku, start));

            boolean firstSucceeded = first.get(10, TimeUnit.SECONDS);
            boolean secondSucceeded = second.get(10, TimeUnit.SECONDS);
            assertNotEquals(firstSucceeded, secondSucceeded);

            Integer remaining = jdbcTemplate.queryForObject(
                    "SELECT available_quantity FROM inventory WHERE sku = ?",
                    Integer.class, sku
            );
            assertEquals(0, remaining);

            Integer quantity = jdbcTemplate.queryForObject(
                    "SELECT quantity FROM order_items WHERE sku = ?",
                    Integer.class, sku
            );
            assertEquals(1, quantity);
        } finally {
            var orderIds = jdbcTemplate.queryForList(
                    "DELETE FROM order_items WHERE sku = ? RETURNING order_id",
                    Long.class, sku
            );
            for (long orderId : orderIds) {
                jdbcTemplate.update("DELETE FROM orders WHERE id = ?", orderId);
            }
            jdbcTemplate.update("DELETE FROM inventory WHERE sku = ?", sku);
        }
    }

    private Callable<Boolean> buyLastUnit(String sku, CyclicBarrier start) {
        return () -> {
            start.await(5, TimeUnit.SECONDS);

            try {
                orderService.placeOrder(sku, 1);
                return true;
            } catch (StockUnavailableException exception) {
                return false;
            }
        };
    }

    @Test
    void returnsEmptyWhenOrderDoesNotExist() {
        long missingOrderId = -1L;

        Optional<String> status = orderService.findOrderStatus(missingOrderId);

        assertTrue(status.isEmpty());
    }
}
