package com.cravego.models;

import java.io.Serializable;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Bill & Invoice Entity Model
// # ==============================================================================

public class Bill implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int billId;
    private final int orderId;
    private final double subtotal;
    private final double packagingFee;
    private final double deliveryFee;
    private final double discountAmount;
    private final String appliedCoupon;
    private final double taxAmount; // GST
    private final double finalTotal;
    private final String paymentMethod;
    private boolean isPaid;

    public Bill(int billId, int orderId, double subtotal, double packagingFee, double deliveryFee,
                double discountAmount, String appliedCoupon, double taxAmount, double finalTotal,
                String paymentMethod, boolean isPaid) {
        this.billId = billId;
        this.orderId = orderId;
        this.subtotal = subtotal;
        this.packagingFee = packagingFee;
        this.deliveryFee = deliveryFee;
        this.discountAmount = discountAmount;
        this.appliedCoupon = appliedCoupon != null ? appliedCoupon : "NONE";
        this.taxAmount = taxAmount;
        this.finalTotal = Math.max(0.0, finalTotal);
        this.paymentMethod = paymentMethod;
        this.isPaid = isPaid;
    }

    public int getBillId() {
        return billId;
    }

    public int getOrderId() {
        return orderId;
    }

    public double getSubtotal() {
        return subtotal;
    }

    public double getPackagingFee() {
        return packagingFee;
    }

    public double getDeliveryFee() {
        return deliveryFee;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public String getAppliedCoupon() {
        return appliedCoupon;
    }

    public double getTaxAmount() {
        return taxAmount;
    }

    public double getFinalTotal() {
        return finalTotal;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public boolean isPaid() {
        return isPaid;
    }

    public void setPaid(boolean paid) {
        isPaid = paid;
    }
}
