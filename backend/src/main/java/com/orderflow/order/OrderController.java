package com.orderflow.order;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@RestController
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/api/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(@Valid @RequestBody CreateOrderRequest request) {
        String sku = request.sku();
        int quantity = request.quantity();

        long orderId = orderService.placeOrder(sku, quantity);

        return new OrderResponse(orderId);
    }

    public record CreateOrderRequest(
            @NotBlank String sku,
            @NotNull @Positive Integer quantity
    ) {}

    public record OrderResponse(long orderId) {}

    @ExceptionHandler(StockUnavailableException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleStockUnavailable(StockUnavailableException exception) {
        return new ErrorResponse(exception.getMessage());
    }

    public record ErrorResponse(String message) {}

    @GetMapping("/api/orders/{orderId}")
    public ResponseEntity<OrderStatusResponse> getOrderStatus(
            @PathVariable("orderId") long orderId
    ) {
        Optional<String> status = orderService.findOrderStatus(orderId);

        if (status.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(new OrderStatusResponse(orderId, status.get()));
    }

    public record OrderStatusResponse(long orderId, String status) {}
}
