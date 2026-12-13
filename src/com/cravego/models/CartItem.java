package com.cravego.models;

import java.io.Serializable;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Shopping Cart Item Model
// # ==============================================================================

public class CartItem implements Serializable {
    private static final long serialVersionUID = 1L;
    private final MenuItem menuItem;
    private final Customization customization;
    private int quantity;

    public CartItem(MenuItem menuItem, Customization customization, int quantity) {
        this.menuItem = menuItem;
        this.customization = customization != null ? customization : new Customization();
        this.quantity = quantity > 0 ? quantity : 1;
    }

    public MenuItem getMenuItem() {
        return menuItem;
    }

    public Customization getCustomization() {
        return customization;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = Math.max(1, quantity);
    }

    public void incrementQuantity(int amount) {
        this.quantity += amount;
    }

    public double getEffectiveUnitPrice() {
        return menuItem.getBasePrice() + customization.getCustomizationCost();
    }

    public double getSubtotal() {
        return getEffectiveUnitPrice() * quantity;
    }
}
