package com.cravego.services;

import com.cravego.common.ConsoleUtils;
import com.cravego.db.DatabaseConnection;
import com.cravego.db.DatabaseInitializer;
import com.cravego.db.FilePersistenceService;
import com.cravego.models.Order;
import com.cravego.models.OrderItem;
import com.cravego.models.OrderRating;
import com.cravego.models.OrderStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Order Ratings & Customer Feedback Service
// # ==============================================================================

public class RatingService {
    private static final String RATINGS_FILE = "ratings.dat";
    private final Map<Integer, OrderRating> ratingsMap = new ConcurrentHashMap<>();

    public RatingService() {
        loadRatings();
        loadFromDatabase();
    }

    @SuppressWarnings("unchecked")
    private void loadRatings() {
        Map<Integer, OrderRating> saved = FilePersistenceService.loadObject(RATINGS_FILE, Map.class);
        if (saved != null) {
            ratingsMap.putAll(saved);
        }
    }

    private void persistRatings() {
        FilePersistenceService.saveObject(RATINGS_FILE, new HashMap<>(ratingsMap));
    }

    public void loadFromDatabase() {
        DatabaseInitializer.ensureSchemaUpgrades();
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT order_id, user_id, stars, comment, created_at FROM order_ratings")) {
            while (rs.next()) {
                int orderId = rs.getInt("order_id");
                int userId = rs.getInt("user_id");
                int stars = rs.getInt("stars");
                String comment = rs.getString("comment");
                Timestamp ts = rs.getTimestamp("created_at");
                ratingsMap.put(orderId, new OrderRating(orderId, userId, stars, comment,
                        ts != null ? ts.toLocalDateTime() : null));
            }
            persistRatings();
        } catch (SQLException ignored) {}
    }

    public boolean submitRating(Order order, int userId, int stars, String comment) {
        if (order == null || order.getStatus() != OrderStatus.DELIVERED) {
            return false;
        }
        if (userId > 0 && order.getUserId() != userId) {
            return false;
        }
        OrderRating rating = new OrderRating(order.getOrderId(), userId, stars, comment);
        ratingsMap.put(order.getOrderId(), rating);
        persistRatings();

        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            String sql = "INSERT INTO order_ratings (order_id, user_id, stars, comment) VALUES (?, ?, ?, ?) " +
                         "ON DUPLICATE KEY UPDATE stars=VALUES(stars), comment=VALUES(comment)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, order.getOrderId());
                if (userId > 0) ps.setInt(2, userId); else ps.setNull(2, java.sql.Types.INTEGER);
                ps.setInt(3, rating.getStars());
                ps.setString(4, rating.getComment());
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        }
        return true;
    }

    public OrderRating getRatingForOrder(int orderId) {
        return ratingsMap.get(orderId);
    }

    public double getAverageItemRating(int itemId, Collection<Order> allOrders) {
        if (allOrders == null || ratingsMap.isEmpty()) return 0.0;
        int sum = 0;
        int count = 0;
        for (Order o : allOrders) {
            OrderRating rating = ratingsMap.get(o.getOrderId());
            if (rating != null && o.getItems() != null) {
                for (OrderItem oi : o.getItems()) {
                    if (oi.getItemId() == itemId) {
                        sum += rating.getStars();
                        count++;
                        break;
                    }
                }
            }
        }
        return count == 0 ? 0.0 : (double) sum / count;
    }

    public List<OrderRating> getAllRatings() {
        loadFromDatabase();
        List<OrderRating> list = new ArrayList<>(ratingsMap.values());
        list.sort((a, b) -> Integer.compare(b.getOrderId(), a.getOrderId()));
        return list;
    }

    public void displayRatingsSummary() {
        ConsoleUtils.printHeader("Customer Order Ratings & Reviews");
        List<OrderRating> list = getAllRatings();
        if (list.isEmpty()) {
            System.out.println("  No customer reviews submitted yet.");
            ConsoleUtils.printDivider();
            return;
        }
        double sum = 0;
        for (OrderRating r : list) sum += r.getStars();
        System.out.printf("  Average Rating: %.1f / 5.0 (%d review%s)%n",
                sum / list.size(), list.size(), list.size() == 1 ? "" : "s");
        ConsoleUtils.printDivider();
        for (OrderRating r : list) {
            String starsBar = "★".repeat(r.getStars()) + "☆".repeat(5 - r.getStars());
            System.out.printf("  #ORD-%-5d | %s%s%s (%d/5) | %s%n",
                    r.getOrderId(), ConsoleUtils.YELLOW, starsBar, ConsoleUtils.RESET,
                    r.getStars(), r.getFormattedDate());
            if (!r.getComment().isEmpty()) {
                System.out.println("     \"" + r.getComment() + "\"");
            }
        }
        ConsoleUtils.printDivider();
    }
}
