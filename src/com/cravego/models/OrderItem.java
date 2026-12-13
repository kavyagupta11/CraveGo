package com.cravego.models;

import java.io.Serializable;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Order Line Item Model
// # ==============================================================================

public class OrderItem implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int itemId;
    private final String itemName;
    private final int quantity;
    private final double unitPrice;
    private final String customizationDetails;
    private final double subtotal;

    public OrderItem(int itemId, String itemName, int quantity, double unitPrice, String customizationDetails, double subtotal) {
        this.itemId = itemId;
        this.itemName = itemName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.customizationDetails = customizationDetails;
        this.subtotal = subtotal;
    }

    public int getItemId() {
        return itemId;
    }

    public String getItemName() {
        return itemName;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public String getCustomizationDetails() {
        return customizationDetails;
    }

    public double getSubtotal() {
        return subtotal;
    }
}
