package com.cravego.services;

import com.cravego.common.ConsoleUtils;
import com.cravego.db.DatabaseConnection;
import com.cravego.models.Category;
import com.cravego.models.InventoryItem;
import com.cravego.models.MenuItem;
import com.cravego.models.Order;
import com.cravego.models.OrderItem;
import com.cravego.models.OrderStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Admin Control & Analytics Service
// # ==============================================================================

public class AdminService {
    private final MenuService menuService;
    private final InventoryService inventoryService;
    private final OrderService orderService;

    public AdminService(MenuService menuService, InventoryService inventoryService, OrderService orderService) {
        this.menuService = menuService;
        this.inventoryService = inventoryService;
        this.orderService = orderService;
    }

    public void displayDashboardMetrics() {
        ConsoleUtils.printHeader("Admin Performance & Analytics Dashboard");
        List<Order> allOrders = orderService.getAllOrders();
        double totalRevenue = 0.0;
        int activeOrders = 0;
        int completedOrders = 0;
        int cancelledOrders = 0;
        int totalItemsSold = 0;

        Map<String, Double> revenueByPayment = new HashMap<>();
        Map<String, Integer> itemSalesQty = new HashMap<>();
        Map<String, Double> revenueByCategory = new HashMap<>();

        for (Order o : allOrders) {
            if (o.getStatus() == OrderStatus.CANCELLED) {
                cancelledOrders++;
                continue; // Exclude cancelled orders from items sold & revenue
            }
            if (o.getStatus() == OrderStatus.DELIVERED) {
                completedOrders++;
            } else {
                activeOrders++;
            }

            if (o.getBill() != null) {
                double total = o.getBill().getFinalTotal();
                totalRevenue += total;
                String pm = o.getBill().getPaymentMethod() != null ? o.getBill().getPaymentMethod() : "CASH";
                revenueByPayment.merge(pm, total, Double::sum);
            }

            if (o.getItems() != null) {
                for (OrderItem item : o.getItems()) {
                    totalItemsSold += item.getQuantity();
                    itemSalesQty.merge(item.getItemName(), item.getQuantity(), Integer::sum);

                    MenuItem mi = menuService.getMenuItem(item.getItemId());
                    String catName = "Other";
                    if (mi != null) {
                        Category cat = menuService.getCategory(mi.getCategoryId());
                        if (cat != null) catName = cat.getName();
                    }
                    revenueByCategory.merge(catName, item.getSubtotal(), Double::sum);
                }
            }
        }

        List<InventoryItem> lowStock = inventoryService.getLowStockItems();

        System.out.println("  Total Orders Placed     : " + ConsoleUtils.BOLD + allOrders.size() + ConsoleUtils.RESET);
        System.out.println("  Total Food Items Sold   : " + ConsoleUtils.BOLD + totalItemsSold + " items (excl. cancelled)" + ConsoleUtils.RESET);
        System.out.println("  Active Orders in Queue  : " + ConsoleUtils.YELLOW + ConsoleUtils.BOLD + activeOrders + ConsoleUtils.RESET);
        System.out.println("  Completed Orders        : " + ConsoleUtils.GREEN + completedOrders + ConsoleUtils.RESET);
        System.out.println("  Cancelled Orders        : " + ConsoleUtils.RED + cancelledOrders + ConsoleUtils.RESET);
        System.out.printf("  Gross Sales Revenue     : %s₹%.2f%s%n", ConsoleUtils.GREEN + ConsoleUtils.BOLD, totalRevenue, ConsoleUtils.RESET);
        System.out.println("  Total Menu Offerings    : " + menuService.getAllMenuItems().size() + " items");
        System.out.println("  Items with Low Stock    : " + (lowStock.isEmpty()
                ? ConsoleUtils.GREEN + "0 (Healthy)"
                : ConsoleUtils.RED + lowStock.size() + " ALERT") + ConsoleUtils.RESET);

        if (!revenueByPayment.isEmpty()) {
            ConsoleUtils.printDivider();
            System.out.println(ConsoleUtils.BOLD + "  Revenue by Payment Method:" + ConsoleUtils.RESET);
            for (Map.Entry<String, Double> e : revenueByPayment.entrySet()) {
                System.out.printf("    • %-12s : ₹%.2f%n", e.getKey(), e.getValue());
            }
        }

        if (!revenueByCategory.isEmpty()) {
            ConsoleUtils.printDivider();
            System.out.println(ConsoleUtils.BOLD + "  Item Subtotal by Category:" + ConsoleUtils.RESET);
            for (Map.Entry<String, Double> e : revenueByCategory.entrySet()) {
                System.out.printf("    • %-20s : ₹%.2f%n", e.getKey(), e.getValue());
            }
        }

        if (!itemSalesQty.isEmpty()) {
            ConsoleUtils.printDivider();
            System.out.println(ConsoleUtils.BOLD + "  Top Selling Items:" + ConsoleUtils.RESET);
            List<Map.Entry<String, Integer>> top = new ArrayList<>(itemSalesQty.entrySet());
            top.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
            for (int i = 0; i < Math.min(5, top.size()); i++) {
                Map.Entry<String, Integer> entry = top.get(i);
                System.out.printf("    %d. %-28s (%d sold)%n", i + 1, entry.getKey(), entry.getValue());
            }
        }
        ConsoleUtils.printDivider();
    }

    public void addNewFoodItem(int itemId, int categoryId, String name, String description, double price, boolean isVeg, int initialStock) {
        if (menuService.getMenuItem(itemId) != null) {
            ConsoleUtils.printError("Menu item with ID " + itemId + " already exists!");
            return;
        }

        MenuItem newItem = new MenuItem(itemId, categoryId, name, description, price, isVeg, true);
        menuService.addMenuItem(newItem);
        inventoryService.addInventoryItem(new InventoryItem(itemId, name, initialStock, 5));

        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try {
                String sqlMenu = "INSERT INTO menu_items (item_id, category_id, name, description, base_price, is_veg, is_available) VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlMenu)) {
                    ps.setInt(1, itemId);
                    ps.setInt(2, categoryId);
                    ps.setString(3, name);
                    ps.setString(4, description);
                    ps.setDouble(5, price);
                    ps.setBoolean(6, isVeg);
                    ps.setBoolean(7, true);
                    ps.executeUpdate();
                }

                String sqlInv = "INSERT INTO inventory (item_id, stock_quantity, low_stock_threshold) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE stock_quantity = VALUES(stock_quantity)";
                try (PreparedStatement ps = conn.prepareStatement(sqlInv)) {
                    ps.setInt(1, itemId);
                    ps.setInt(2, initialStock);
                    ps.setInt(3, 5);
                    ps.executeUpdate();
                }
            } catch (SQLException e) {
                System.out.println(ConsoleUtils.YELLOW + "  [DB Notice] Note: Item saved locally; MySQL sync: " + e.getMessage() + ConsoleUtils.RESET);
            }
        }

        ConsoleUtils.printSuccess("New food item '" + name + "' added successfully with " + initialStock + " stock units!");
    }

    public void editFoodItem(int itemId, int categoryId, String name, String description, double price, boolean isVeg) {
        MenuItem item = menuService.getMenuItem(itemId);
        if (item == null) {
            ConsoleUtils.printError("Item not found with ID " + itemId);
            return;
        }
        item.setCategoryId(categoryId);
        item.setName(name);
        item.setDescription(description);
        item.setBasePrice(price);
        item.setVeg(isVeg);
        menuService.updateMenuItem(item);
        ConsoleUtils.printSuccess("Updated menu item #" + itemId + " ('" + name + "').");
    }

    public void removeFoodItem(int itemId) {
        MenuItem item = menuService.getMenuItem(itemId);
        if (item == null) {
            ConsoleUtils.printError("Item not found with ID " + itemId);
            return;
        }
        String name = item.getName();
        menuService.removeMenuItem(itemId);
        inventoryService.removeInventoryItem(itemId);
        ConsoleUtils.printSuccess("Removed menu item '" + name + "' (ID: " + itemId + ").");
    }

    public void addNewCategory(String name, String description) {
        int id = menuService.getNextCategoryId();
        Category category = new Category(id, name, description);
        menuService.addCategory(category);
        ConsoleUtils.printSuccess("Added category #" + id + ": " + name);
    }

    public void updateItemPrice(int itemId, double newPrice) {
        MenuItem item = menuService.getMenuItem(itemId);
        if (item != null) {
            double oldPrice = item.getBasePrice();
            item.setBasePrice(newPrice);
            menuService.updateMenuItem(item);
            ConsoleUtils.printSuccess("Updated price for '" + item.getName() + "' from ₹" + oldPrice + " to ₹" + newPrice);
        } else {
            ConsoleUtils.printError("Item not found with ID " + itemId);
        }
    }

    public void toggleItemAvailability(int itemId) {
        MenuItem item = menuService.getMenuItem(itemId);
        if (item != null) {
            boolean newState = !item.isAvailable();
            item.setAvailable(newState);
            menuService.updateMenuItem(item);
            ConsoleUtils.printSuccess("Item '" + item.getName() + "' availability set to: " + (newState ? "AVAILABLE" : "SOLD OUT"));
        } else {
            ConsoleUtils.printError("Item not found with ID " + itemId);
        }
    }
}
