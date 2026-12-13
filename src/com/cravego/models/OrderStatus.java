package com.cravego.models;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Order Lifecycle Status Enumeration
// # ==============================================================================

public enum OrderStatus {
    PLACED("Order Placed", "Your order has been received by the kitchen."),
    PREPARING("Preparing Food", "Our chefs are freshly crafting your delicious meal."),
    READY("Ready for Pickup / Dispatch", "Your meal is packaged hot and ready."),
    OUT_FOR_DELIVERY("Out for Delivery", "Our delivery partner is on the way to your doorstep."),
    DELIVERED("Delivered / Completed", "Meal successfully delivered. Enjoy your food!"),
    CANCELLED("Cancelled", "Order was cancelled.");

    private final String displayTitle;
    private final String description;

    OrderStatus(String displayTitle, String description) {
        this.displayTitle = displayTitle;
        this.description = description;
    }

    public String getDisplayTitle() {
        return displayTitle;
    }

    public String getDescription() {
        return description;
    }

    public OrderStatus next() {
        switch (this) {
            case PLACED: return PREPARING;
            case PREPARING: return READY;
            case READY: return OUT_FOR_DELIVERY;
            case OUT_FOR_DELIVERY: return DELIVERED;
            default: return this;
        }
    }
}
