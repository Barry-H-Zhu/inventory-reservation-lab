package com.orderflow.order;

public class StockUnavailableException extends RuntimeException {
    public StockUnavailableException() {
        super("Unable to reserve the requested stock");
    }
}