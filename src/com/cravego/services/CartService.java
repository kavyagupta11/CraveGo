package com.cravego.services;

import com.cravego.common.ConsoleUtils;
import com.cravego.models.CartItem;
import com.cravego.models.Customization;
import com.cravego.models.MenuItem;
import java.util.ArrayList;
import java.util.List;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Shopping Cart Service
// # ==============================================================================

public class CartService {
    private final List<CartItem> cartItems = new ArrayList<>();

    public void addItem(MenuItem item, Customization customization, int quantity) {
        // Check if identical item with identical customization already exists
        for (CartItem ci : cartItems) {
            if (ci.getMenuItem().getItemId() == item.getItemId() &&
                ci.getCustomization().getSummary().equals(customization.getSummary())) {
                ci.incrementQuantity(quantity);
                ConsoleUtils.printSuccess("Updated quantity for " + item.getName() + " in cart!");
                return;
            }
        }
        cartItems.add(new CartItem(item, customization, quantity));
        ConsoleUtils.printSuccess("Added " + quantity + "x " + item.getName() + " to your cart!");
    }

    public List<CartItem> getCartItems() {
        return cartItems;
    }

    public boolean isEmpty() {
        return cartItems.isEmpty();
    }

    public void clearCart() {
        cartItems.clear();
    }

    public boolean removeItem(int index) {
        if (index >= 0 && index < cartItems.size()) {
            CartItem removed = cartItems.remove(index);
            ConsoleUtils.printSuccess("Removed " + removed.getMenuItem().getName() + " from cart.");
            return true;
        }
        return false;
    }

    public boolean updateQuantity(int index, int newQuantity) {
        if (index >= 0 && index < cartItems.size()) {
            if (newQuantity <= 0) {
                return removeItem(index);
            }
            cartItems.get(index).setQuantity(newQuantity);
            ConsoleUtils.printSuccess("Updated item quantity to " + newQuantity);
            return true;
        }
        return false;
    }

    public double calculateSubtotal() {
        double subtotal = 0.0;
        for (CartItem ci : cartItems) {
            subtotal += ci.getSubtotal();
        }
        return subtotal;
    }

    public void displayCart() {
        ConsoleUtils.printHeader("Your CraveGo Order Cart");
        if (cartItems.isEmpty()) {
            System.out.println("  Your cart is currently empty. Browse the menu to add delicious items!");
            ConsoleUtils.printDivider();
            return;
        }

        System.out.printf("%-4s | %-24s | %-6s | %-10s | %-10s | %-25s%n",
            "#", "Item", "Qty", "Unit Price", "Total", "Customizations");
        ConsoleUtils.printDivider();
        for (int i = 0; i < cartItems.size(); i++) {
            CartItem ci = cartItems.get(i);
            String customSummary = ci.getCustomization().getSummary();
            if (customSummary.length() > 25) {
                customSummary = customSummary.substring(0, 22) + "...";
            }
            System.out.printf("%-4d | %-24s | %-6d | ₹%-9.2f | ₹%-9.2f | %-25s%n",
                (i + 1),
                ci.getMenuItem().getName().length() > 24 ? ci.getMenuItem().getName().substring(0, 21) + "..." : ci.getMenuItem().getName(),
                ci.getQuantity(),
                ci.getEffectiveUnitPrice(),
                ci.getSubtotal(),
                customSummary
            );
        }
        ConsoleUtils.printDivider();
        System.out.printf(ConsoleUtils.BOLD + "%45s: ₹%.2f%n" + ConsoleUtils.RESET, "Cart Subtotal", calculateSubtotal());
        ConsoleUtils.printDivider();
    }
}
