package com.cravego.services;

import com.cravego.common.ConsoleUtils;
import com.cravego.common.Constants;
import com.cravego.db.DatabaseConnection;
import com.cravego.db.DatabaseInitializer;
import com.cravego.db.FilePersistenceService;
import com.cravego.models.Coupon;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Dynamic Promo Coupon Management & Usage Validation Service
// # ==============================================================================

public class CouponService {
    private static final String COUPONS_FILE = "coupons.dat";
    private static final String USAGE_FILE = "coupon_usage.dat";

    private final Map<String, Coupon> couponsMap = new ConcurrentHashMap<>();
    private final Map<String, Set<Integer>> usageMap = new ConcurrentHashMap<>();

    public static class CouponValidationResult {
        private final boolean valid;
        private final String normalizedCode;
        private final double discountAmount;
        private final String message;

        public CouponValidationResult(boolean valid, String normalizedCode, double discountAmount, String message) {
            this.valid = valid;
            this.normalizedCode = normalizedCode;
            this.discountAmount = discountAmount;
            this.message = message;
        }

        public boolean isValid() { return valid; }
        public String getNormalizedCode() { return normalizedCode; }
        public double getDiscountAmount() { return discountAmount; }
        public String getMessage() { return message; }
    }

    public CouponService() {
        loadCoupons();
        loadUsage();
        loadFromDatabase();
    }

    @SuppressWarnings("unchecked")
    private void loadCoupons() {
        Map<String, Coupon> saved = FilePersistenceService.loadObject(COUPONS_FILE, Map.class);
        if (saved != null && !saved.isEmpty()) {
            couponsMap.putAll(saved);
        } else {
            couponsMap.put(Constants.COUPON_FIRSTORDER,
                    new Coupon(Constants.COUPON_FIRSTORDER, Coupon.DiscountType.PERCENT, 50.0, 100.0, 0.0, true, true));
            couponsMap.put(Constants.COUPON_FLAT20,
                    new Coupon(Constants.COUPON_FLAT20, Coupon.DiscountType.PERCENT, 20.0, 0.0, 0.0, false, true));
            couponsMap.put(Constants.COUPON_BIGMEAL,
                    new Coupon(Constants.COUPON_BIGMEAL, Coupon.DiscountType.FLAT, 100.0, 100.0, 500.0, false, true));
            persistCoupons();
        }
    }

    @SuppressWarnings("unchecked")
    private void loadUsage() {
        Map<String, Set<Integer>> saved = FilePersistenceService.loadObject(USAGE_FILE, Map.class);
        if (saved != null) {
            usageMap.putAll(saved);
        }
    }

    private void persistCoupons() {
        FilePersistenceService.saveObject(COUPONS_FILE, new HashMap<>(couponsMap));
    }

    private void persistUsage() {
        Map<String, Set<Integer>> copy = new HashMap<>();
        for (Map.Entry<String, Set<Integer>> entry : usageMap.entrySet()) {
            copy.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }
        FilePersistenceService.saveObject(USAGE_FILE, copy);
    }

    public void loadFromDatabase() {
        DatabaseInitializer.ensureSchemaUpgrades();
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT coupon_code, discount_type, discount_value, max_discount, min_order_amount, single_use_per_user, is_active FROM coupons")) {
            Map<String, Coupon> dbCoupons = new HashMap<>();
            while (rs.next()) {
                String code = rs.getString("coupon_code");
                Coupon.DiscountType type = Coupon.DiscountType.valueOf(rs.getString("discount_type"));
                double value = rs.getDouble("discount_value");
                double maxDisc = rs.getDouble("max_discount");
                double minAmt = rs.getDouble("min_order_amount");
                boolean singleUse = rs.getBoolean("single_use_per_user");
                boolean active = rs.getBoolean("is_active");
                dbCoupons.put(code.toUpperCase(), new Coupon(code, type, value, maxDisc, minAmt, singleUse, active));
            }
            if (!dbCoupons.isEmpty()) {
                couponsMap.clear();
                couponsMap.putAll(dbCoupons);
                persistCoupons();
            }
        } catch (SQLException ignored) {}

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT coupon_code, user_id FROM coupon_usage")) {
            while (rs.next()) {
                String code = rs.getString("coupon_code").toUpperCase();
                int uid = rs.getInt("user_id");
                usageMap.computeIfAbsent(code, k -> ConcurrentHashMap.newKeySet()).add(uid);
            }
            persistUsage();
        } catch (SQLException ignored) {}
    }

    public CouponValidationResult validateAndCalculate(String rawCode, double subtotal, int userId) {
        if (rawCode == null || rawCode.trim().isEmpty() || rawCode.trim().equalsIgnoreCase("NONE")) {
            return new CouponValidationResult(true, "NONE", 0.0, "");
        }
        String code = rawCode.trim().toUpperCase();
        Coupon coupon = couponsMap.get(code);
        if (coupon == null) {
            return new CouponValidationResult(false, "NONE", 0.0, "Coupon '" + code + "' does not exist.");
        }
        if (!coupon.isActive()) {
            return new CouponValidationResult(false, "NONE", 0.0, "Coupon '" + code + "' is currently inactive.");
        }
        if (subtotal < coupon.getMinOrderAmount()) {
            return new CouponValidationResult(false, "NONE", 0.0,
                    String.format("Coupon '%s' requires a minimum order of ₹%.2f.", code, coupon.getMinOrderAmount()));
        }
        if (coupon.isSingleUsePerUser() && userId > 0 && hasUserUsedCoupon(code, userId)) {
            return new CouponValidationResult(false, "NONE", 0.0,
                    "Coupon '" + code + "' can only be used once per account and was already redeemed.");
        }
        double discount = coupon.calculateDiscount(subtotal);
        return new CouponValidationResult(true, code, discount,
                String.format("Applied coupon '%s': saved ₹%.2f!", code, discount));
    }

    public boolean hasUserUsedCoupon(String code, int userId) {
        if (code == null || userId <= 0) return false;
        Set<Integer> users = usageMap.get(code.trim().toUpperCase());
        return users != null && users.contains(userId);
    }

    public void recordUsage(String code, int userId) {
        if (code == null || code.trim().isEmpty() || code.equalsIgnoreCase("NONE") || userId <= 0) {
            return;
        }
        String normalized = code.trim().toUpperCase();
        usageMap.computeIfAbsent(normalized, k -> ConcurrentHashMap.newKeySet()).add(userId);
        persistUsage();

        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT IGNORE INTO coupon_usage (coupon_code, user_id) VALUES (?, ?)")) {
                ps.setString(1, normalized);
                ps.setInt(2, userId);
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        }
    }

    public List<Coupon> getAllCoupons() {
        loadFromDatabase();
        List<Coupon> list = new ArrayList<>(couponsMap.values());
        list.sort((a, b) -> a.getCode().compareToIgnoreCase(b.getCode()));
        return list;
    }

    public List<Coupon> getActiveCoupons() {
        List<Coupon> active = new ArrayList<>();
        for (Coupon c : getAllCoupons()) {
            if (c.isActive()) {
                active.add(c);
            }
        }
        return active;
    }

    public Coupon getCoupon(String code) {
        if (code == null) return null;
        return couponsMap.get(code.trim().toUpperCase());
    }

    public void saveCoupon(Coupon coupon) {
        couponsMap.put(coupon.getCode(), coupon);
        persistCoupons();

        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            String sql = "INSERT INTO coupons (coupon_code, discount_type, discount_value, max_discount, min_order_amount, single_use_per_user, is_active) " +
                         "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                         "ON DUPLICATE KEY UPDATE discount_type=VALUES(discount_type), discount_value=VALUES(discount_value), " +
                         "max_discount=VALUES(max_discount), min_order_amount=VALUES(min_order_amount), " +
                         "single_use_per_user=VALUES(single_use_per_user), is_active=VALUES(is_active)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, coupon.getCode());
                ps.setString(2, coupon.getDiscountType().name());
                ps.setDouble(3, coupon.getDiscountValue());
                ps.setDouble(4, coupon.getMaxDiscount());
                ps.setDouble(5, coupon.getMinOrderAmount());
                ps.setBoolean(6, coupon.isSingleUsePerUser());
                ps.setBoolean(7, coupon.isActive());
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        }
    }

    public boolean toggleCouponActive(String code) {
        Coupon c = getCoupon(code);
        if (c == null) return false;
        c.setActive(!c.isActive());
        saveCoupon(c);
        return true;
    }

    public void displayCouponsTable() {
        ConsoleUtils.printHeader("Promo Coupons Catalog");
        List<Coupon> list = getAllCoupons();
        if (list.isEmpty()) {
            System.out.println("  No coupons configured.");
            ConsoleUtils.printDivider();
            return;
        }
        System.out.printf("%-12s | %-8s | %-10s | %-32s%n", "Code", "Status", "SingleUse", "Details");
        ConsoleUtils.printDivider();
        for (Coupon c : list) {
            String status = c.isActive() ? ConsoleUtils.GREEN + "ACTIVE" + ConsoleUtils.RESET
                                         : ConsoleUtils.RED + "INACTIVE" + ConsoleUtils.RESET;
            System.out.printf("%-12s | %s | %-10s | %-32s%n",
                    c.getCode(),
                    ConsoleUtils.padRight(status, 8),
                    c.isSingleUsePerUser() ? "Yes" : "No",
                    c.getDescription());
        }
        ConsoleUtils.printDivider();
    }
}
