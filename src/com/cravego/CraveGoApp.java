package com.cravego;

import com.cravego.common.ConsoleUtils;
import com.cravego.common.Constants;
import com.cravego.db.DatabaseConnection;
import com.cravego.db.DatabaseInitializer;
import com.cravego.models.User;
import com.cravego.services.AdminService;
import com.cravego.services.BillingService;
import com.cravego.services.CartService;
import com.cravego.services.CouponService;
import com.cravego.services.FavoriteService;
import com.cravego.services.InventoryService;
import com.cravego.services.MenuService;
import com.cravego.services.MultiOrderSimulation;
import com.cravego.services.OrderService;
import com.cravego.services.RatingService;
import com.cravego.ui.AdminUI;
import com.cravego.ui.CustomerUI;
import com.cravego.ui.OrderTrackingUI;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Main Terminal Application Entry Point
// # ==============================================================================

public class CraveGoApp {

    public static void main(String[] args) {
        // Initialize core services across all domains
        InventoryService inventoryService = new InventoryService();
        MenuService menuService = new MenuService();
        CartService cartService = new CartService();

        CouponService couponService = new CouponService();
        BillingService billingService = new BillingService(couponService);
        OrderService orderService = new OrderService(billingService, inventoryService);
        RatingService ratingService = new RatingService();
        FavoriteService favoriteService = new FavoriteService();
        MultiOrderSimulation multiOrderSimulation = new MultiOrderSimulation(orderService, menuService);

        AdminService adminService = new AdminService(menuService, inventoryService, orderService);

        // UI Modules
        OrderTrackingUI trackingUI = new OrderTrackingUI(orderService, ratingService);
        AdminUI adminUI = new AdminUI(adminService, menuService, inventoryService, orderService,
                multiOrderSimulation, couponService, ratingService);
        CustomerUI customerUI = new CustomerUI(menuService, cartService, orderService, billingService,
                inventoryService, trackingUI, couponService, ratingService, favoriteService);

        // Launch Terminal Interface
        ConsoleUtils.printBanner();
        System.out.println("  Initialising system engine & checking database connections...\n");
        DatabaseConnection.displayDatabaseStatus();
        DatabaseInitializer.ensureSchemaUpgrades();

        boolean running = true;
        while (running) {
            ConsoleUtils.printHeader("CraveGo Terminal Hub – Main Menu");
            System.out.println("  1. Browse Menu & Order as Guest (No Login Required)");
            System.out.println("  2. Customer Portal (Login)");
            System.out.println("  3. Register New Customer Account");
            System.out.println("  4. Restaurant Administrator Portal");
            System.out.println("  0. Exit CraveGo");
            ConsoleUtils.printDivider();

            int choice = ConsoleUtils.readInt("Select option", 0, 4);
            switch (choice) {
                case 1:
                    User loggedInAfterGuest = customerUI.runGuestMenu(() -> promptGuestAuth());
                    if (loggedInAfterGuest != null) {
                        customerUI.runCustomerMenu(loggedInAfterGuest);
                    }
                    break;
                case 2:
                    handleCustomerLogin(customerUI);
                    break;
                case 3:
                    handleCustomerRegistration();
                    break;
                case 4:
                    handleAdminLogin(adminUI);
                    break;
                case 0:
                    ConsoleUtils.printHeader("Thank you for using CraveGo!");
                    System.out.println("  Terminating system. Have a delicious day!");
                    DatabaseConnection.closeConnection();
                    running = false;
                    break;
            }
        }
    }

    private static User promptGuestAuth() {
        ConsoleUtils.printHeader("Sign In or Register to Complete Checkout");
        System.out.println("  1. Sign In to Existing Customer Account");
        System.out.println("  2. Register a New Customer Account");
        System.out.println("  0. Cancel & Keep Browsing");
        int choice = ConsoleUtils.readInt("Choice", 0, 2);
        if (choice == 1) {
            User user = performCustomerAuth();
            if (user != null) {
                ConsoleUtils.printSuccess("Welcome back, " + user.getFullName() + "!");
            }
            return user;
        } else if (choice == 2) {
            User newUser = performRegistration();
            if (newUser != null) {
                ConsoleUtils.printSuccess("Account created and signed in as " + newUser.getFullName() + "!");
            }
            return newUser;
        }
        return null;
    }

    private static void handleCustomerLogin(CustomerUI customerUI) {
        ConsoleUtils.printHeader("Customer Sign-In");
        User user = performCustomerAuth();
        if (user != null) {
            ConsoleUtils.printSuccess("Welcome back, " + user.getFullName() + "!");
            customerUI.runCustomerMenu(user);
        }
    }

    private static User performCustomerAuth() {
        String username = ConsoleUtils.readNonEmptyString("Username", 1);
        long lockout = DatabaseInitializer.getLockoutRemainingSeconds(username);
        if (lockout > 0) {
            ConsoleUtils.printError("Too many failed login attempts. Try again in " + lockout + " seconds.");
            ConsoleUtils.pause();
            return null;
        }
        String password = ConsoleUtils.readPassword("Password");
        User user = DatabaseInitializer.authenticate(username, password);
        if (user != null && !user.isAdmin()) {
            return user;
        } else if (user != null && user.isAdmin()) {
            ConsoleUtils.printError("This is an Administrator account. Please login via Restaurant Administrator Portal (Option 4).");
            ConsoleUtils.pause();
        } else {
            long nowLocked = DatabaseInitializer.getLockoutRemainingSeconds(username);
            if (nowLocked > 0) {
                ConsoleUtils.printError("Account temporarily locked for " + nowLocked + "s due to repeated failed attempts.");
            } else {
                ConsoleUtils.printError("Invalid username or password! Please register first if you do not have an account.");
            }
            ConsoleUtils.pause();
        }
        return null;
    }

    private static void handleCustomerRegistration() {
        ConsoleUtils.printHeader("Create New Customer Account");
        User created = performRegistration();
        if (created != null) {
            ConsoleUtils.printSuccess("Account created successfully for " + created.getFullName() + "! You can now log in.");
        }
        ConsoleUtils.pause();
    }

    private static User performRegistration() {
        String username;
        while (true) {
            username = ConsoleUtils.readString("Choose a Username (min 3 chars, or '0' to cancel)");
            if ("0".equals(username)) {
                return null;
            }
            if (!username.matches("^[a-zA-Z0-9_.-]{3,30}$")) {
                ConsoleUtils.printError("Username must be 3-30 characters (letters, numbers, _, ., -).");
                continue;
            }
            if (DatabaseInitializer.isUsernameTaken(username)) {
                ConsoleUtils.printError("Username '" + username.trim().toLowerCase() + "' is already registered (usernames are unique; Full Name can still be the same). Try e.g. '" + username.trim().toLowerCase() + "1'.");
                continue;
            }
            break;
        }
        String password = ConsoleUtils.readPassword("Choose a Password (min " + Constants.MIN_PASSWORD_LENGTH + " chars)");
        if (password.length() < Constants.MIN_PASSWORD_LENGTH) {
            ConsoleUtils.printError("Password must be at least " + Constants.MIN_PASSWORD_LENGTH + " characters long.");
            return null;
        }
        String confirm = ConsoleUtils.readPassword("Confirm Password");
        if (!password.equals(confirm)) {
            ConsoleUtils.printError("Passwords do not match.");
            return null;
        }
        String fullName = ConsoleUtils.readNonEmptyString("Enter your Full Name", 2);
        String phone = ConsoleUtils.readPhone("Enter your 10-digit Phone Number");
        String address = ConsoleUtils.readString("Default Delivery Address (optional, press Enter to skip)");

        boolean created = DatabaseInitializer.registerCustomer(username, password, fullName, phone, address);
        if (created) {
            return DatabaseInitializer.authenticate(username, password);
        }
        ConsoleUtils.printError("Username '" + username + "' is already taken. Please choose another.");
        return null;
    }

    private static void handleAdminLogin(AdminUI adminUI) {
        ConsoleUtils.printHeader("Administrator Security Gate");
        String username = ConsoleUtils.readNonEmptyString("Admin Username", 1);
        long lockout = DatabaseInitializer.getLockoutRemainingSeconds(username);
        if (lockout > 0) {
            ConsoleUtils.printError("Too many failed login attempts. Try again in " + lockout + " seconds.");
            ConsoleUtils.pause();
            return;
        }
        String password = ConsoleUtils.readPassword("Admin Password");

        User user = DatabaseInitializer.authenticate(username, password);
        if (user != null && user.isAdmin()) {
            ConsoleUtils.printSuccess("Admin identity authenticated! Entering Admin Control Center...");
            adminUI.runAdminMenu(user);
        } else {
            ConsoleUtils.printError("Access Denied: Invalid administrator credentials!");
            ConsoleUtils.pause();
        }
    }

    private static void displayInterfaceSpecifications() {
        ConsoleUtils.printHeader("Hardware & Software Interface Specifications");
        System.out.println(ConsoleUtils.BOLD + ConsoleUtils.CYAN + "=== 1. SOFTWARE INTERFACE SPECIFICATIONS ===" + ConsoleUtils.RESET);
        System.out.println(Constants.SOFTWARE_SPECS);
        System.out.println("\n" + ConsoleUtils.BOLD + ConsoleUtils.CYAN + "=== 2. HARDWARE INTERFACE SPECIFICATIONS ===" + ConsoleUtils.RESET);
        System.out.println(Constants.HARDWARE_SPECS);
        System.out.println("\n" + ConsoleUtils.BOLD + ConsoleUtils.CYAN + "=== 3. PROJECT TEAM MEMBER DIVISION ===" + ConsoleUtils.RESET);
        System.out.println("  • Member 1: Database Architecture, JDBC Driver (.jar), Admin Portal & Inventory");
        System.out.println("  • Member 2: Menu Catalog, Categorization, Meal Customization & Shopping Cart");
        System.out.println("  • Member 3: Order Processing, Multi-Order Concurrency, Billing & Live Tracking");
        ConsoleUtils.printDivider();
        if (ConsoleUtils.readYesNo("Toggle Terminal ANSI Colors (currently " + (ConsoleUtils.isColorEnabled() ? "ON" : "OFF") + ")?")) {
            ConsoleUtils.toggleColors();
        }
        ConsoleUtils.pause();
    }
}
