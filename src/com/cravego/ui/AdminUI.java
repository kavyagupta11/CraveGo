package com.cravego.ui;

import com.cravego.common.ConsoleUtils;
import com.cravego.common.Constants;
import com.cravego.db.DatabaseConnection;
import com.cravego.models.Category;
import com.cravego.models.Coupon;
import com.cravego.models.InventoryItem;
import com.cravego.models.MenuItem;
import com.cravego.models.Order;
import com.cravego.models.OrderStatus;
import com.cravego.models.User;
import com.cravego.services.AdminService;
import com.cravego.services.CouponService;
import com.cravego.services.InventoryService;
import com.cravego.services.MenuService;
import com.cravego.services.MultiOrderSimulation;
import com.cravego.services.OrderService;
import com.cravego.services.RatingService;
import java.util.List;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Admin Terminal Interface (Admin Dashboard & Controls)
// # ==============================================================================

public class AdminUI {
    private final AdminService adminService;
    private final MenuService menuService;
    private final InventoryService inventoryService;
    private final OrderService orderService;
    private final MultiOrderSimulation multiOrderSimulation;
    private final CouponService couponService;
    private final RatingService ratingService;

    public AdminUI(AdminService adminService, MenuService menuService,
                   InventoryService inventoryService, OrderService orderService,
                   MultiOrderSimulation multiOrderSimulation, CouponService couponService,
                   RatingService ratingService) {
        this.adminService = adminService;
        this.menuService = menuService;
        this.inventoryService = inventoryService;
        this.orderService = orderService;
        this.multiOrderSimulation = multiOrderSimulation;
        this.couponService = couponService;
        this.ratingService = ratingService;
    }

    public void runAdminMenu(User adminUser) {
        boolean running = true;
        while (running) {
            ConsoleUtils.printHeader("Admin Portal – Logged in as " + adminUser.getFullName());
            System.out.println("  1.  View Analytics & Sales Dashboard");
            System.out.println("  2.  View All Live & Historical Orders");
            System.out.println("  3.  Update Live Order Status");
            System.out.println("  4.  Cancel Customer Order (Restocks items)");
            System.out.println("  5.  View Inventory & Low-Stock Alerts");
            System.out.println("  6.  Restock Item / Update Low-Stock Threshold");
            System.out.println("  7.  View Menu Catalog");
            System.out.println("  8.  Add New Food Item / Add Category");
            System.out.println("  9.  Edit / Price / Toggle / Remove Menu Item");
            System.out.println("  10. Manage Promo Coupons");
            System.out.println("  11. View Customer Ratings & Reviews");
            System.out.println("  0.  Logout");
            ConsoleUtils.printDivider();

            int choice = ConsoleUtils.readInt("Select an option", 0, 11);
            switch (choice) {
                case 1:
                    adminService.displayDashboardMetrics();
                    ConsoleUtils.pause();
                    break;
                case 2:
                    orderService.displayOrdersTable(orderService.getAllOrders(), "All System Orders Queue");
                    ConsoleUtils.pause();
                    break;
                case 3:
                    handleUpdateOrderStatus();
                    break;
                case 4:
                    handleCancelOrder();
                    break;
                case 5:
                    handleInventoryView();
                    break;
                case 6:
                    handleRestockAndThreshold();
                    break;
                case 7:
                    menuService.displayMenu(menuService.getAllMenuItems(), "Complete Restaurant Menu",
                            ratingService, orderService.getAllOrders(), orderService.getTopSellingItemIds(3));
                    ConsoleUtils.pause();
                    break;
                case 8:
                    handleAddItemOrCategory();
                    break;
                case 9:
                    handleModifyOrRemoveItem();
                    break;
                case 10:
                    handleCouponManagement();
                    break;
                case 11:
                    ratingService.displayRatingsSummary();
                    ConsoleUtils.pause();
                    break;
                case 0:
                    ConsoleUtils.printInfo("Logging out from Admin session.");
                    running = false;
                    break;
            }
        }
    }

    private void handleUpdateOrderStatus() {
        ConsoleUtils.printHeader("Update Order Status");
        int orderId = ConsoleUtils.readInt("Enter Order ID to update", 1000, 99999);
        Order order = orderService.getOrder(orderId);
        if (order == null) {
            ConsoleUtils.printError("Order not found!");
            ConsoleUtils.pause();
            return;
        }

        System.out.println("Current Status: " + order.getStatus().getDisplayTitle());
        System.out.println("Select New Status:");
        System.out.println(" 1. PLACED");
        System.out.println(" 2. PREPARING");
        System.out.println(" 3. READY");
        System.out.println(" 4. OUT_FOR_DELIVERY");
        System.out.println(" 5. DELIVERED");
        System.out.println(" 6. CANCELLED");

        int choice = ConsoleUtils.readInt("Choice", 1, 6);
        OrderStatus newStatus;
        switch (choice) {
            case 1: newStatus = OrderStatus.PLACED; break;
            case 2: newStatus = OrderStatus.PREPARING; break;
            case 3: newStatus = OrderStatus.READY; break;
            case 4: newStatus = OrderStatus.OUT_FOR_DELIVERY; break;
            case 5: newStatus = OrderStatus.DELIVERED; break;
            default: newStatus = OrderStatus.CANCELLED; break;
        }

        if (newStatus == OrderStatus.CANCELLED) {
            if (!orderService.cancelOrder(orderId, true)) {
                orderService.updateOrderStatus(orderId, OrderStatus.CANCELLED);
            }
        } else {
            orderService.updateOrderStatus(orderId, newStatus);
        }
        ConsoleUtils.printSuccess("Order #ORD-" + orderId + " status updated to " + newStatus.getDisplayTitle());
        ConsoleUtils.pause();
    }

    private void handleCancelOrder() {
        ConsoleUtils.printHeader("Cancel Order");
        int orderId = ConsoleUtils.readInt("Enter Order ID to cancel", 1000, 99999);
        boolean success = orderService.cancelOrder(orderId, true);
        if (success) {
            ConsoleUtils.printSuccess("Order #ORD-" + orderId + " cancelled and reserved stock restored!");
        } else {
            ConsoleUtils.printError("Could not cancel order #ORD-" + orderId + " (either not found or already ready/delivered/cancelled).");
        }
        ConsoleUtils.pause();
    }

    private void handleInventoryView() {
        System.out.println("  1. View Complete Inventory Table");
        System.out.println("  2. View Low-Stock & Out-of-Stock Alerts Only");
        int choice = ConsoleUtils.readInt("Choice", 1, 2);
        if (choice == 1) {
            inventoryService.displayInventoryTable();
        } else {
            inventoryService.displayLowStockAlerts();
        }
        ConsoleUtils.pause();
    }

    private void handleRestockAndThreshold() {
        ConsoleUtils.printHeader("Inventory Stock & Threshold Management");
        int itemId = ConsoleUtils.readInt("Enter Menu Item ID", 1, 9999);
        InventoryItem item = inventoryService.getInventoryItem(itemId);
        if (item == null) {
            ConsoleUtils.printError("Inventory item not found for ID " + itemId);
            ConsoleUtils.pause();
            return;
        }

        System.out.println("Item: " + item.getItemName() + " | Current Stock: " + item.getStockQuantity()
                + " | Low-Stock Threshold: " + item.getLowStockThreshold());
        System.out.println("  1. Add Stock Units");
        System.out.println("  2. Update Low-Stock Alert Threshold");
        int choice = ConsoleUtils.readInt("Choice", 1, 2);
        if (choice == 1) {
            int restockQty = ConsoleUtils.readInt("Enter quantity to add", 1, 1000);
            inventoryService.restockItem(itemId, restockQty);
        } else {
            int threshold = ConsoleUtils.readInt("Enter new low-stock threshold", 0, 500);
            if (inventoryService.updateLowStockThreshold(itemId, threshold)) {
                ConsoleUtils.printSuccess("Updated low-stock threshold for '" + item.getItemName() + "' to " + threshold);
            }
        }
        ConsoleUtils.pause();
    }

    private void handleAddItemOrCategory() {
        ConsoleUtils.printHeader("Add Menu Item or Category");
        System.out.println("  1. Add New Food Item");
        System.out.println("  2. Add New Category");
        int action = ConsoleUtils.readInt("Choice", 1, 2);
        if (action == 2) {
            String name = ConsoleUtils.readNonEmptyString("Enter Category Name", 2);
            String desc = ConsoleUtils.readString("Enter Category Description");
            adminService.addNewCategory(name, desc);
            ConsoleUtils.pause();
            return;
        }

        int itemId = ConsoleUtils.readInt("Enter new unique Item ID (e.g. 111)", 1, 9999);
        List<Category> categories = menuService.getAllCategories();
        System.out.println("Select Category:");
        for (int i = 0; i < categories.size(); i++) {
            Category cat = categories.get(i);
            System.out.println("  " + (i + 1) + ". " + cat.getName());
        }
        int catChoice = ConsoleUtils.readInt("Category", 1, categories.size());
        int catId = categories.get(catChoice - 1).getCategoryId();
        String name = ConsoleUtils.readNonEmptyString("Enter Item Name", 2);
        String desc = ConsoleUtils.readString("Enter Description");
        double price = ConsoleUtils.readDouble("Enter Base Price (₹)", 1.0, 5000.0);
        boolean isVeg = ConsoleUtils.readYesNo("Is this vegetarian?");
        int stock = ConsoleUtils.readInt("Initial Stock Quantity", 1, 500);

        adminService.addNewFoodItem(itemId, catId, name, desc, price, isVeg, stock);
        ConsoleUtils.pause();
    }

    private void handleModifyOrRemoveItem() {
        ConsoleUtils.printHeader("Manage Existing Menu Item");
        int itemId = ConsoleUtils.readInt("Enter Item ID", 1, 9999);
        MenuItem item = menuService.getMenuItem(itemId);
        if (item == null) {
            ConsoleUtils.printError("Menu item not found!");
            ConsoleUtils.pause();
            return;
        }

        System.out.println("Selected: " + item.getName() + " (₹" + item.getBasePrice() + ", "
                + (item.isAvailable() ? "AVAILABLE" : "SOLD OUT") + ")");
        System.out.println("  1. Update Base Price");
        System.out.println("  2. Toggle Availability");
        System.out.println("  3. Edit Name, Description, Category & Veg Flag");
        System.out.println("  4. Remove Menu Item Permanently");
        int choice = ConsoleUtils.readInt("Choice", 1, 4);
        switch (choice) {
            case 1:
                double newPrice = ConsoleUtils.readDouble("Enter new price", 1.0, 5000.0);
                adminService.updateItemPrice(itemId, newPrice);
                break;
            case 2:
                adminService.toggleItemAvailability(itemId);
                break;
            case 3:
                List<Category> cats = menuService.getAllCategories();
                for (int i = 0; i < cats.size(); i++) {
                    System.out.println("  " + (i + 1) + ". " + cats.get(i).getName());
                }
                int catIdx = ConsoleUtils.readInt("Select Category", 1, cats.size());
                int catId = cats.get(catIdx - 1).getCategoryId();
                String newName = ConsoleUtils.readString("New Name (Enter to keep '" + item.getName() + "')");
                String newDesc = ConsoleUtils.readString("New Description (Enter to keep current)");
                boolean isVeg = ConsoleUtils.readYesNo("Is this vegetarian?");
                adminService.editFoodItem(
                        itemId,
                        catId,
                        newName.isEmpty() ? item.getName() : newName,
                        newDesc.isEmpty() ? item.getDescription() : newDesc,
                        item.getBasePrice(),
                        isVeg
                );
                break;
            case 4:
                if (ConsoleUtils.readYesNo("Confirm deleting '" + item.getName() + "'?")) {
                    adminService.removeFoodItem(itemId);
                }
                break;
        }
        ConsoleUtils.pause();
    }

    private void handleCouponManagement() {
        boolean stay = true;
        while (stay) {
            couponService.displayCouponsTable();
            System.out.println("  1. Create or Update a Promo Coupon");
            System.out.println("  2. Toggle Coupon Active / Inactive");
            System.out.println("  0. Back");
            int choice = ConsoleUtils.readInt("Choice", 0, 2);
            switch (choice) {
                case 1:
                    String code = ConsoleUtils.readNonEmptyString("Coupon Code (e.g. SAVE15)", 3).toUpperCase();
                    System.out.println("  1. Percentage Discount\n  2. Flat Amount Discount");
                    int typeChoice = ConsoleUtils.readInt("Discount Type", 1, 2);
                    Coupon.DiscountType type = typeChoice == 1 ? Coupon.DiscountType.PERCENT : Coupon.DiscountType.FLAT;
                    double val = ConsoleUtils.readDouble(type == Coupon.DiscountType.PERCENT ? "Percentage (1-90)" : "Flat Amount (₹)", 1.0, 2000.0);
                    double maxDisc = type == Coupon.DiscountType.PERCENT ? ConsoleUtils.readDouble("Max Discount Cap (0 for no cap)", 0.0, 5000.0) : val;
                    double minOrder = ConsoleUtils.readDouble("Minimum Order Amount (0 for none)", 0.0, 10000.0);
                    boolean singleUse = ConsoleUtils.readYesNo("Restrict to 1 use per user?");
                    couponService.saveCoupon(new Coupon(code, type, val, maxDisc, minOrder, singleUse, true));
                    ConsoleUtils.printSuccess("Saved promo coupon '" + code + "'!");
                    ConsoleUtils.pause();
                    break;
                case 2:
                    String toggleCode = ConsoleUtils.readNonEmptyString("Enter Coupon Code to toggle", 2);
                    if (couponService.toggleCouponActive(toggleCode)) {
                        ConsoleUtils.printSuccess("Updated coupon '" + toggleCode.toUpperCase() + "' status.");
                    } else {
                        ConsoleUtils.printError("Coupon not found.");
                    }
                    ConsoleUtils.pause();
                    break;
                case 0:
                    stay = false;
                    break;
            }
        }
    }

    private void displaySystemSpecs() {
        ConsoleUtils.printHeader("System Architecture & Specifications");
        System.out.println(ConsoleUtils.BOLD + "[SOFTWARE INTERFACE SPECIFICATION]" + ConsoleUtils.RESET);
        System.out.println(Constants.SOFTWARE_SPECS);
        System.out.println();
        System.out.println(ConsoleUtils.BOLD + "[HARDWARE INTERFACE SPECIFICATION]" + ConsoleUtils.RESET);
        System.out.println(Constants.HARDWARE_SPECS);
        System.out.println();
        DatabaseConnection.displayDatabaseStatus();
        if (ConsoleUtils.readYesNo("Toggle Terminal ANSI Colors (currently " + (ConsoleUtils.isColorEnabled() ? "ON" : "OFF") + ")?")) {
            ConsoleUtils.toggleColors();
        }
        ConsoleUtils.pause();
    }
}
