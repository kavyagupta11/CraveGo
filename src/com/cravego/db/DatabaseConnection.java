package com.cravego.db;

import com.cravego.common.ConsoleUtils;
import com.cravego.common.Constants;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Database Connection Manager (JDBC Driver & Fallback Engine)
// # ==============================================================================

public class DatabaseConnection {
    private static Connection connection = null;
    private static boolean isMysqlConnected = false;
    private static boolean driverLoaded = false;
    private static String lastErrorMessage = "";

    private static String resolvedUrl = Constants.DB_URL;
    private static String resolvedUser = Constants.DB_USER;
    private static String resolvedPass = Constants.DB_PASS;

    static {
        loadDatabaseConfig();
        try {
            // Attempt to dynamically load MySQL JDBC Driver from .jar in lib/
            Class.forName(Constants.DB_DRIVER);
            driverLoaded = true;
        } catch (ClassNotFoundException e) {
            driverLoaded = false;
        }
    }

    private static void loadDatabaseConfig() {
        File propsFile = new File("db.properties");
        if (propsFile.exists() && propsFile.isFile()) {
            Properties props = new Properties();
            try (FileInputStream fis = new FileInputStream(propsFile)) {
                props.load(fis);
                if (props.getProperty("db.url") != null && !props.getProperty("db.url").trim().isEmpty()) {
                    resolvedUrl = props.getProperty("db.url").trim();
                }
                if (props.getProperty("db.user") != null && !props.getProperty("db.user").trim().isEmpty()) {
                    resolvedUser = props.getProperty("db.user").trim();
                }
                if (props.getProperty("db.password") != null) {
                    resolvedPass = props.getProperty("db.password");
                }
            } catch (IOException ignored) {}
        }

        String envUrl = System.getenv("CRAVEGO_DB_URL");
        String envUser = System.getenv("CRAVEGO_DB_USER");
        String envPass = System.getenv("CRAVEGO_DB_PASS");
        if (envUrl != null && !envUrl.trim().isEmpty()) resolvedUrl = envUrl.trim();
        if (envUser != null && !envUser.trim().isEmpty()) resolvedUser = envUser.trim();
        if (envPass != null) resolvedPass = envPass;
    }

    /**
     * Attempts to establish a connection to MySQL if the JDBC driver .jar is present.
     * If not present or connection fails, falls back gracefully to in-memory + file mode.
     */
    public static synchronized Connection getConnection() {
        if (!driverLoaded) {
            return null;
        }

        try {
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection(resolvedUrl, resolvedUser, resolvedPass);
                isMysqlConnected = true;
                lastErrorMessage = "";
            }
        } catch (SQLException e) {
            isMysqlConnected = false;
            connection = null;
            lastErrorMessage = e.getMessage();
        }
        return connection;
    }

    public static boolean isDriverAvailable() {
        return driverLoaded;
    }

    public static boolean isConnectedToDatabase() {
        return isMysqlConnected && connection != null;
    }

    public static void displayDatabaseStatus() {
        if (connection == null && driverLoaded) {
            getConnection();
        }
        System.out.println();
        System.out.println("--- [ DATABASE CONNECTION STATUS ] ----------------------------------");
        if (driverLoaded && isConnectedToDatabase()) {
            System.out.println(ConsoleUtils.DB_GREEN + " ✔ [SUCCESS] MySQL Database Connected successfully via JDBC driver (.jar)!" + ConsoleUtils.DB_RESET);
            System.out.println(ConsoleUtils.DB_CYAN + " ℹ Host: " + resolvedUrl + ConsoleUtils.DB_RESET);
        } else if (driverLoaded && !isConnectedToDatabase()) {
            System.out.println(ConsoleUtils.DB_YELLOW + " ⚠ [WARNING] MySQL JDBC Driver .jar found, but could not connect to MySQL Server." + ConsoleUtils.DB_RESET);
            if (lastErrorMessage != null && !lastErrorMessage.isEmpty()) {
                System.out.println(ConsoleUtils.DB_RED + " ✘ [ERROR] Reason: " + lastErrorMessage + ConsoleUtils.DB_RESET);
            }
            System.out.println(ConsoleUtils.DB_CYAN + " ℹ Running in: Standalone High-Speed In-Memory & File Storage Mode (data/)." + ConsoleUtils.DB_RESET);
            System.out.println(ConsoleUtils.DB_CYAN + " ℹ Configure db.properties or CRAVEGO_DB_* env vars to connect MySQL." + ConsoleUtils.DB_RESET);
        } else {
            System.out.println(ConsoleUtils.DB_YELLOW + " ⚠ [WARNING] No external MySQL JDBC .jar detected in 'lib/' directory." + ConsoleUtils.DB_RESET);
            System.out.println(ConsoleUtils.DB_CYAN + " ℹ Running in: Standalone In-Memory & File Storage Mode (data/)." + ConsoleUtils.DB_RESET);
            System.out.println(ConsoleUtils.DB_CYAN + " ℹ Refer to 'db_setup_guide.md' to add 'mysql-connector-j.jar' to 'lib/' anytime." + ConsoleUtils.DB_RESET);
        }
    }

    public static void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {}
        }
    }
}
