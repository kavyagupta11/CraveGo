package com.cravego.common;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: System Constants & Configuration
// # ==============================================================================

public class Constants {
    // Application Info
    public static final String APP_NAME = "CraveGo";
    public static final String APP_TAGLINE = "Smart & Quick Food Ordering System";
    public static final String APP_VERSION = "2.0.0 (Terminal Edition)";

    // Database Configuration Defaults (# Member 1)
    // Override via environment variables (CRAVEGO_DB_URL, CRAVEGO_DB_USER, CRAVEGO_DB_PASS)
    // or a local db.properties file (excluded from version control).
    public static final String DB_DRIVER = "com.mysql.cj.jdbc.Driver";
    public static final String DB_URL = "jdbc:mysql://127.0.0.1:3306/cravego_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    public static final String DB_USER = "root";
    public static final String DB_PASS = "";

    // Local Offline Persistence & Receipt Output Directories
    public static final String DATA_DIR = "data";
    public static final String RECEIPTS_DIR = "receipts";

    // Financial & Taxation Configuration (# Member 3)
    public static final double GST_RATE = 0.05; // 5% GST
    public static final double PACKAGING_FEE = 15.00; // Flat packaging for takeaway/delivery
    public static final double DELIVERY_FEE = 30.00; // Flat delivery fee

    // Default Discount Coupons (# Member 3)
    public static final String COUPON_FIRSTORDER = "CRAVE50";  // 50% off up to 100 (single-use per user)
    public static final String COUPON_FLAT20 = "FLAT20";       // 20% off
    public static final String COUPON_BIGMEAL = "MEAL100";     // Flat 100 off on 500+

    // Security & Rate Limiting
    public static final int MAX_LOGIN_ATTEMPTS = 5;
    public static final long LOGIN_LOCKOUT_SECONDS = 60;
    public static final int MIN_PASSWORD_LENGTH = 6;

    // Hardware & Software Specifications Display String
    public static final String SOFTWARE_SPECS =
        "OS: Cross-platform (Windows/macOS/Linux)\n" +
        "Java Runtime: OpenJDK / Oracle JDK 8+\n" +
        "Terminal: ANSI terminal with UTF-8 encoding\n" +
        "Security: PBKDF2-HMAC-SHA256 salted password hashing & masked input\n" +
        "Database: MySQL 8.0+ via JDBC .jar connector (fallback: Persistent file store)";

    public static final String HARDWARE_SPECS =
        "Processor: 1.0 GHz Dual-Core CPU (or Apple Silicon)\n" +
        "RAM: 512 MB (Min), 2 GB (Recommended)\n" +
        "Storage: 50 MB free disk space\n" +
        "Display: Standard Terminal 80x24 console resolution\n" +
        "Input: QWERTY Keyboard";
}
