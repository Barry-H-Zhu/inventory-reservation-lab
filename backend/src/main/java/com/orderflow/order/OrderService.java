package com.orderflow.order;

import java.util.Optional;

import com.orderflow.inventory.InventoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;

    public OrderService(
            InventoryRepository inventoryRepository,
            OrderRepository orderRepository
    ) {
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public long placeOrder(String sku, int quantity) {
        boolean reserved = inventoryRepository.reserve(sku, quantity);

        if (!reserved) {
            throw new StockUnavailableException();
        }

        long orderId = orderRepository.createReservedOrder();

        orderRepository.addOrderItem(orderId, sku, quantity);

        return orderId;
    }

    public Optional<String> findOrderStatus(long orderId) {
        return orderRepository.findStatusById(orderId);
    }
}