package com.cravego.models;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Order Master Entity Model
// # ==============================================================================

public class Order implements Serializable {
    private static final long serialVersionUID = 1L;
    public enum OrderType {
        DINE_IN, TAKEAWAY, DELIVERY
    }

    private final int orderId;
    private final int userId;
    private final String customerName;
    private final String customerPhone;
    private final List<OrderItem> items;
    private final OrderType orderType;
    private final String specialInstructions;
    private final LocalDateTime createdAt;
    private OrderStatus status;
    private String paymentMethod;
    private Bill bill;

    public Order(int orderId, int userId, String customerName, String customerPhone, 
                 List<OrderItem> items, OrderType orderType, String specialInstructions) {
        this.orderId = orderId;
        this.userId = userId;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.items = items;
        this.orderType = orderType;
        this.specialInstructions = specialInstructions;
        this.createdAt = LocalDateTime.now();
        this.status = OrderStatus.PLACED;
        this.paymentMethod = "CASH";
    }

    public int getOrderId() {
        return orderId;
    }

    public int getUserId() {
        return userId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public OrderType getOrderType() {
        return orderType;
    }

    public String getSpecialInstructions() {
        return specialInstructions;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getFormattedTimestamp() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss");
        return createdAt.format(formatter);
    }

    public synchronized OrderStatus getStatus() {
        return status;
    }

    public synchronized void setStatus(OrderStatus status) {
        this.status = status;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public Bill getBill() {
        return bill;
    }

    public void setBill(Bill bill) {
        this.bill = bill;
    }
}
