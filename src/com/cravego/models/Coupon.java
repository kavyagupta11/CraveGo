package com.cravego.models;

import java.io.Serializable;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Coupon & Promo Code Entity Model
// # ==============================================================================

public class Coupon implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum DiscountType {
        PERCENT, FLAT
    }

    private final String code;
    private DiscountType discountType;
    private double discountValue;
    private double maxDiscount;
    private double minOrderAmount;
    private boolean singleUsePerUser;
    private boolean active;

    public Coupon(String code, DiscountType discountType, double discountValue,
                  double maxDiscount, double minOrderAmount, boolean singleUsePerUser, boolean active) {
        this.code = code.trim().toUpperCase();
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.maxDiscount = maxDiscount;
        this.minOrderAmount = minOrderAmount;
        this.singleUsePerUser = singleUsePerUser;
        this.active = active;
    }

    public String getCode() {
        return code;
    }

    public DiscountType getDiscountType() {
        return discountType;
    }

    public void setDiscountType(DiscountType discountType) {
        this.discountType = discountType;
    }

    public double getDiscountValue() {
        return discountValue;
    }

    public void setDiscountValue(double discountValue) {
        this.discountValue = discountValue;
    }

    public double getMaxDiscount() {
        return maxDiscount;
    }

    public void setMaxDiscount(double maxDiscount) {
        this.maxDiscount = maxDiscount;
    }

    public double getMinOrderAmount() {
        return minOrderAmount;
    }

    public void setMinOrderAmount(double minOrderAmount) {
        this.minOrderAmount = minOrderAmount;
    }

    public boolean isSingleUsePerUser() {
        return singleUsePerUser;
    }

    public void setSingleUsePerUser(boolean singleUsePerUser) {
        this.singleUsePerUser = singleUsePerUser;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public double calculateDiscount(double subtotal) {
        if (!active || subtotal < minOrderAmount) {
            return 0.0;
        }
        double discount;
        if (discountType == DiscountType.PERCENT) {
            discount = subtotal * (discountValue / 100.0);
            if (maxDiscount > 0.0) {
                discount = Math.min(discount, maxDiscount);
            }
        } else {
            discount = discountValue;
        }
        return Math.min(subtotal, Math.max(0.0, discount));
    }

    public String getDescription() {
        StringBuilder sb = new StringBuilder();
        if (discountType == DiscountType.PERCENT) {
            sb.append(String.format("%.0f%% OFF", discountValue));
            if (maxDiscount > 0) {
                sb.append(String.format(" (up to ₹%.0f)", maxDiscount));
            }
        } else {
            sb.append(String.format("Flat ₹%.0f OFF", discountValue));
        }
        if (minOrderAmount > 0) {
            sb.append(String.format(" on ₹%.0f+", minOrderAmount));
        }
        if (singleUsePerUser) {
            sb.append(" [1x per user]");
        }
        return sb.toString();
    }
}
