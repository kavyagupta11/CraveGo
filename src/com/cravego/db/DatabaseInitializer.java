package com.cravego.db;

import com.cravego.common.Constants;
import com.cravego.common.PasswordUtils;
import com.cravego.models.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Database Initializer, Schema Migrator & Authentication Repository
// # ==============================================================================

public class DatabaseInitializer {
    private static final String USERS_FILE = "users.dat";
    private static final Map<String, User> userStore = new ConcurrentHashMap<>();
    private static final Map<String, LoginAttemptState> loginAttempts = new ConcurrentHashMap<>();
    private static volatile boolean schemaUpgraded = false;

    private static class LoginAttemptState {
        int failedCount;
        long lockedUntilEpochMs;
    }

    static {
        loadUsers();
        ensureSchemaUpgrades();
    }

    @SuppressWarnings("unchecked")
    private static void loadUsers() {
        Map<String, User> persisted = FilePersistenceService.loadObject(USERS_FILE, Map.class);
        if (persisted != null && !persisted.isEmpty()) {
            userStore.putAll(persisted);
            // Upgrade any legacy non-hashed entries in local storage
            boolean modified = false;
            for (User u : userStore.values()) {
                if (!PasswordUtils.isHashed(u.getPasswordHash())) {
                    u.setPasswordHash(PasswordUtils.hashPassword(u.getPasswordHash()));
                    modified = true;
                }
            }
            if (modified) {
                persistUsers();
            }
        } else {
            // Seed default administrator and customer accounts with PBKDF2-HMAC-SHA256 hashes
            userStore.put("admin", new User(1, "admin", PasswordUtils.hashPassword("admin123"),
                    "System Administrator", "ADMIN", "9876543210", ""));
            userStore.put("customer1", new User(2, "customer1", PasswordUtils.hashPassword("pass123"),
                    "Alex Morgan", "CUSTOMER", "9123456780", "221B Baker Street, Bengaluru"));
            userStore.put("shubham", new User(3, "shubham", PasswordUtils.hashPassword("crave123"),
                    "Shubham", "CUSTOMER", "9988776655", ""));
            persistUsers();
        }
    }

    private static void persistUsers() {
        FilePersistenceService.saveObject(USERS_FILE, new HashMap<>(userStore));
    }

    /**
     * Ensures existing MySQL databases are smoothly upgraded with new columns/tables
     * and any legacy plaintext passwords in `users` are converted to PBKDF2 hashes.
     */
    public static synchronized void ensureSchemaUpgrades() {
        if (schemaUpgraded) return;
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        String[] ddlStatements = {
            "ALTER TABLE users MODIFY COLUMN password_hash VARCHAR(255) NOT NULL",
            "ALTER TABLE users ADD COLUMN saved_address VARCHAR(255) DEFAULT ''",
            "ALTER TABLE orders ADD COLUMN packaging_fee DECIMAL(10, 2) DEFAULT 0.00",
            "ALTER TABLE orders ADD COLUMN delivery_fee DECIMAL(10, 2) DEFAULT 0.00",
            "ALTER TABLE orders ADD COLUMN applied_coupon VARCHAR(50) DEFAULT 'NONE'",
            "ALTER TABLE orders ADD COLUMN payment_method VARCHAR(30) DEFAULT 'CASH'",
            "CREATE TABLE IF NOT EXISTS coupons (" +
                "coupon_code VARCHAR(50) PRIMARY KEY, " +
                "discount_type ENUM('PERCENT', 'FLAT') NOT NULL, " +
                "discount_value DECIMAL(10, 2) NOT NULL, " +
                "max_discount DECIMAL(10, 2) DEFAULT 0.00, " +
                "min_order_amount DECIMAL(10, 2) DEFAULT 0.00, " +
                "single_use_per_user BOOLEAN DEFAULT FALSE, " +
                "is_active BOOLEAN DEFAULT TRUE, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)",
            "CREATE TABLE IF NOT EXISTS coupon_usage (" +
                "usage_id INT AUTO_INCREMENT PRIMARY KEY, " +
                "coupon_code VARCHAR(50) NOT NULL, " +
                "user_id INT NOT NULL, " +
                "used_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "UNIQUE KEY uniq_coupon_user (coupon_code, user_id))",
            "CREATE TABLE IF NOT EXISTS order_ratings (" +
                "rating_id INT AUTO_INCREMENT PRIMARY KEY, " +
                "order_id INT NOT NULL UNIQUE, " +
                "user_id INT, " +
                "stars INT NOT NULL, " +
                "comment VARCHAR(255), " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)",
            "CREATE TABLE IF NOT EXISTS user_favorites (" +
                "user_id INT NOT NULL, " +
                "item_id INT NOT NULL, " +
                "PRIMARY KEY (user_id, item_id))",
            "INSERT IGNORE INTO coupons (coupon_code, discount_type, discount_value, max_discount, min_order_amount, single_use_per_user, is_active) VALUES " +
                "('CRAVE50', 'PERCENT', 50.00, 100.00, 0.00, TRUE, TRUE), " +
                "('FLAT20', 'PERCENT', 20.00, 0.00, 0.00, FALSE, TRUE), " +
                "('MEAL100', 'FLAT', 100.00, 100.00, 500.00, FALSE, TRUE)"
        };

        try (Statement stmt = conn.createStatement()) {
            for (String ddl : ddlStatements) {
                try {
                    stmt.execute(ddl);
                } catch (SQLException ignored) {
                    // Column/table already exists or constraint already present
                }
            }
            upgradeLegacyPasswordsInDatabase(conn);
            schemaUpgraded = true;
        } catch (SQLException ignored) {}
    }

    private static void upgradeLegacyPasswordsInDatabase(Connection conn) {
        String selectSql = "SELECT user_id, password_hash FROM users";
        String updateSql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(selectSql);
             PreparedStatement ups = conn.prepareStatement(updateSql)) {
            while (rs.next()) {
                int userId = rs.getInt("user_id");
                String stored = rs.getString("password_hash");
                if (stored != null && !PasswordUtils.isHashed(stored)) {
                    ups.setString(1, PasswordUtils.hashPassword(stored));
                    ups.setInt(2, userId);
                    ups.addBatch();
                }
            }
            ups.executeBatch();
        } catch (SQLException ignored) {}
    }

    public static long getLockoutRemainingSeconds(String username) {
        if (username == null) return 0;
        String key = username.trim().toLowerCase();
        LoginAttemptState state = loginAttempts.get(key);
        if (state == null) return 0;
        long now = System.currentTimeMillis();
        if (state.lockedUntilEpochMs > now) {
            return (state.lockedUntilEpochMs - now + 999) / 1000;
        }
        return 0;
    }

    private static void recordFailedAttempt(String key) {
        LoginAttemptState state = loginAttempts.computeIfAbsent(key, k -> new LoginAttemptState());
        long now = System.currentTimeMillis();
        if (state.lockedUntilEpochMs > 0 && state.lockedUntilEpochMs <= now) {
            state.failedCount = 0;
            state.lockedUntilEpochMs = 0;
        }
        state.failedCount++;
        if (state.failedCount >= Constants.MAX_LOGIN_ATTEMPTS) {
            state.lockedUntilEpochMs = now + (Constants.LOGIN_LOCKOUT_SECONDS * 1000L);
            state.failedCount = 0;
        }
    }

    private static void clearFailedAttempts(String key) {
        loginAttempts.remove(key);
    }

    public static User authenticate(String username, String password) {
        if (username == null || password == null) return null;
        String key = username.trim().toLowerCase();
        if (key.isEmpty() || getLockoutRemainingSeconds(key) > 0) {
            return null;
        }

        ensureSchemaUpgrades();

        // 1. Check in MySQL Database if connected
        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try {
                String sql = "SELECT user_id, username, password_hash, full_name, role, phone, saved_address FROM users WHERE username = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, key);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            int id = rs.getInt("user_id");
                            String uname = rs.getString("username");
                            String storedHash = rs.getString("password_hash");
                            String fname = rs.getString("full_name");
                            String role = rs.getString("role");
                            String phone = rs.getString("phone");
                            String savedAddr = rs.getString("saved_address");

                            if (verifyAndMaybeUpgrade(conn, id, password, storedHash)) {
                                User user = new User(id, uname, storedHash, fname, role, phone, savedAddr);
                                userStore.put(key, user);
                                persistUsers();
                                clearFailedAttempts(key);
                                return user;
                            } else {
                                recordFailedAttempt(key);
                                return null;
                            }
                        }
                    }
                }
            } catch (SQLException ignored) {}
        }

        // 2. Fallback to In-Memory / File Store
        User user = userStore.get(key);
        if (user != null && PasswordUtils.verifyPassword(password, user.getPasswordHash())) {
            clearFailedAttempts(key);
            return user;
        }
        recordFailedAttempt(key);
        return null;
    }

    private static boolean verifyAndMaybeUpgrade(Connection conn, int userId, String plainPassword, String storedHash) {
        if (PasswordUtils.isHashed(storedHash)) {
            return PasswordUtils.verifyPassword(plainPassword, storedHash);
        }
        // Graceful fallback if legacy plaintext row existed
        if (storedHash != null && storedHash.equals(plainPassword)) {
            String upgraded = PasswordUtils.hashPassword(plainPassword);
            try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET password_hash = ? WHERE user_id = ?")) {
                ps.setString(1, upgraded);
                ps.setInt(2, userId);
                ps.executeUpdate();
            } catch (SQLException ignored) {}
            return true;
        }
        return false;
    }

    public static boolean isUsernameTaken(String username) {
        if (username == null) return false;
        String key = username.trim().toLowerCase();
        if (key.isEmpty()) return false;

        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM users WHERE username = ? LIMIT 1")) {
                ps.setString(1, key);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return true;
                }
            } catch (SQLException ignored) {}
        }
        return userStore.containsKey(key);
    }

    public static boolean registerCustomer(String username, String password, String fullName, String phone) {
        return registerCustomer(username, password, fullName, phone, "");
    }

    public static boolean registerCustomer(String username, String password, String fullName, String phone, String savedAddress) {
        if (username == null || password == null || fullName == null) return false;
        String key = username.trim().toLowerCase();
        if (key.length() < 3 || password.length() < Constants.MIN_PASSWORD_LENGTH) {
            return false;
        }

        ensureSchemaUpgrades();
        String hashed = PasswordUtils.hashPassword(password);
        String addr = savedAddress != null ? savedAddress.trim() : "";

        // 1. Insert directly into MySQL Database if connected
        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try {
                String sql = "INSERT INTO users (username, password_hash, full_name, role, phone, saved_address) VALUES (?, ?, ?, 'CUSTOMER', ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, key);
                    ps.setString(2, hashed);
                    ps.setString(3, fullName.trim());
                    ps.setString(4, phone.trim());
                    ps.setString(5, addr);
                    ps.executeUpdate();

                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        int newId = rs.next() ? rs.getInt(1) : nextUserId();
                        User newUser = new User(newId, key, hashed, fullName.trim(), "CUSTOMER", phone.trim(), addr);
                        userStore.put(key, newUser);
                        persistUsers();
                        return true;
                    }
                }
            } catch (SQLException e) {
                return false;
            }
        }

        // 2. Fallback to In-Memory / File Store
        if (userStore.containsKey(key)) {
            return false;
        }
        int newId = nextUserId();
        User newUser = new User(newId, key, hashed, fullName.trim(), "CUSTOMER", phone.trim(), addr);
        userStore.put(key, newUser);
        persistUsers();
        return true;
    }

    private static int nextUserId() {
        int max = 0;
        for (User u : userStore.values()) {
            if (u.getUserId() > max) {
                max = u.getUserId();
            }
        }
        return max + 1;
    }

    public static boolean changePassword(User user, String currentPassword, String newPassword) {
        if (user == null || newPassword == null || newPassword.length() < Constants.MIN_PASSWORD_LENGTH) {
            return false;
        }
        if (!PasswordUtils.verifyPassword(currentPassword, user.getPasswordHash())) {
            return false;
        }
        String newHash = PasswordUtils.hashPassword(newPassword);
        user.setPasswordHash(newHash);

        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET password_hash = ? WHERE user_id = ?")) {
                ps.setString(1, newHash);
                ps.setInt(2, user.getUserId());
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        }

        userStore.put(user.getUsername().toLowerCase(), user);
        persistUsers();
        return true;
    }

    public static void updateProfile(User user, String fullName, String phone, String savedAddress) {
        if (user == null) return;
        if (fullName != null && !fullName.trim().isEmpty()) user.setFullName(fullName.trim());
        if (phone != null && !phone.trim().isEmpty()) user.setPhone(phone.trim());
        if (savedAddress != null) user.setSavedAddress(savedAddress.trim());

        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE users SET full_name = ?, phone = ?, saved_address = ? WHERE user_id = ?")) {
                ps.setString(1, user.getFullName());
                ps.setString(2, user.getPhone());
                ps.setString(3, user.getSavedAddress());
                ps.setInt(4, user.getUserId());
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        }

        userStore.put(user.getUsername().toLowerCase(), user);
        persistUsers();
    }
}
