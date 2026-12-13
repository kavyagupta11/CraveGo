package com.cravego.models;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Order Rating & Customer Feedback Model
// # ==============================================================================

public class OrderRating implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int orderId;
    private final int userId;
    private final int stars; // 1 to 5
    private final String comment;
    private final LocalDateTime createdAt;

    public OrderRating(int orderId, int userId, int stars, String comment) {
        this(orderId, userId, stars, comment, LocalDateTime.now());
    }

    public OrderRating(int orderId, int userId, int stars, String comment, LocalDateTime createdAt) {
        this.orderId = orderId;
        this.userId = userId;
        this.stars = Math.max(1, Math.min(5, stars));
        this.comment = comment != null ? comment.trim() : "";
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public int getOrderId() {
        return orderId;
    }

    public int getUserId() {
        return userId;
    }

    public int getStars() {
        return stars;
    }

    public String getComment() {
        return comment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getFormattedDate() {
        return createdAt.format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm"));
    }
}
