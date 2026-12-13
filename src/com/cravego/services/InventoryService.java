package com.cravego.services;

import com.cravego.common.ConsoleUtils;
import com.cravego.db.DatabaseConnection;
import com.cravego.db.FilePersistenceService;
import com.cravego.models.CartItem;
import com.cravego.models.InventoryItem;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Inventory & Stock Management Service
// # ==============================================================================

public class InventoryService {
    private static final String INVENTORY_FILE = "inventory.dat";
    private final Map<Integer, InventoryItem> inventoryMap = new ConcurrentHashMap<>();

    public InventoryService() {
        seedOrLoadLocalInventory();
        loadInventoryFromDatabase();
    }

    @SuppressWarnings("unchecked")
    private void seedOrLoadLocalInventory() {
        Map<Integer, InventoryItem> saved = FilePersistenceService.loadObject(INVENTORY_FILE, Map.class);
        if (saved != null && !saved.isEmpty()) {
            inventoryMap.putAll(saved);
        } else {
            addInventoryItem(new InventoryItem(101, "Classic Cheesy Burger", 25, 5));
            addInventoryItem(new InventoryItem(102, "Smoky BBQ Chicken Burger", 20, 5));
            addInventoryItem(new InventoryItem(103, "Crispy Paneer Tikka Wrap", 15, 4));
            addInventoryItem(new InventoryItem(104, "Margherita Basil Pizza", 18, 5));
            addInventoryItem(new InventoryItem(105, "Fiery Peri-Peri Chicken Pizza", 12, 3));
            addInventoryItem(new InventoryItem(106, "Creamy Alfredo Penne", 14, 4));
            addInventoryItem(new InventoryItem(107, "Iced Caramel Macchiato", 30, 8));
            addInventoryItem(new InventoryItem(108, "Fresh Mint Mojito", 40, 10));
            addInventoryItem(new InventoryItem(109, "Warm Chocolate Lava Cake", 10, 3));
            addInventoryItem(new InventoryItem(110, "New York Cheesecake Slice", 8, 2));
            persistInventory();
        }
    }

    private void persistInventory() {
        FilePersistenceService.saveObject(INVENTORY_FILE, new HashMap<>(inventoryMap));
    }

    public void loadInventoryFromDatabase() {
        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try {
                String sql = "SELECT i.item_id, m.name, i.stock_quantity, i.low_stock_threshold " +
                             "FROM inventory i JOIN menu_items m ON i.item_id = m.item_id";
                try (Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(sql)) {
                    Map<Integer, InventoryItem> dbInv = new HashMap<>();
                    while (rs.next()) {
                        int id = rs.getInt("item_id");
                        String name = rs.getString("name");
                        int qty = rs.getInt("stock_quantity");
                        int threshold = rs.getInt("low_stock_threshold");
                        dbInv.put(id, new InventoryItem(id, name, qty, threshold));
                    }
                    if (!dbInv.isEmpty()) {
                        inventoryMap.clear();
                        inventoryMap.putAll(dbInv);
                        persistInventory();
                    }
                }
            } catch (SQLException ignored) {}
        }
    }

    public void addInventoryItem(InventoryItem item) {
        inventoryMap.put(item.getItemId(), item);
        persistInventory();
    }

    public void removeInventoryItem(int itemId) {
        if (inventoryMap.remove(itemId) != null) {
            persistInventory();
        }
    }

    public InventoryItem getInventoryItem(int itemId) {
        loadInventoryFromDatabase();
        return inventoryMap.get(itemId);
    }

    public List<InventoryItem> getAllInventoryItems() {
        loadInventoryFromDatabase();
        List<InventoryItem> list = new ArrayList<>(inventoryMap.values());
        list.sort(Comparator.comparingInt(InventoryItem::getItemId));
        return list;
    }

    /**
     * Atomically validates and deducts stock for every item in a cart.
     * Aggregates quantities per itemId so duplicate menu items with different
     * customizations cannot bypass stock checks, and guarantees all-or-nothing deduction.
     */
    public synchronized boolean reserveStockForCart(List<CartItem> cartItems) {
        if (cartItems == null || cartItems.isEmpty()) {
            return false;
        }
        Map<Integer, Integer> requiredByItem = new HashMap<>();
        for (CartItem ci : cartItems) {
            int itemId = ci.getMenuItem().getItemId();
            requiredByItem.merge(itemId, ci.getQuantity(), Integer::sum);
        }

        // Phase 1: Validate all stock levels before deducting anything
        for (Map.Entry<Integer, Integer> entry : requiredByItem.entrySet()) {
            InventoryItem item = inventoryMap.get(entry.getKey());
            if (item == null || item.getStockQuantity() < entry.getValue()) {
                String name = item != null ? item.getItemName() : ("Item #" + entry.getKey());
                ConsoleUtils.printError("Order placement failed: Insufficient stock for '" + name + "'!");
                return false;
            }
        }

        // Phase 2: Deduct stock and sync persistence
        for (Map.Entry<Integer, Integer> entry : requiredByItem.entrySet()) {
            checkAndDeductStock(entry.getKey(), entry.getValue());
        }
        return true;
    }

    public synchronized boolean checkAndDeductStock(int itemId, int quantity) {
        InventoryItem item = inventoryMap.get(itemId);
        if (item == null) {
            return false;
        }
        if (item.getStockQuantity() >= quantity) {
            item.deductStock(quantity);
            persistInventory();
            syncStockToDatabase(itemId, item.getStockQuantity());

            if (item.isLowStock()) {
                ConsoleUtils.printWarning("LOW STOCK ALERT: Item '" + item.getItemName() +
                        "' (ID: " + itemId + ") remaining stock: " + item.getStockQuantity() + " units!");
            }
            return true;
        }
        return false;
    }

    public synchronized void restockItem(int itemId, int quantity) {
        InventoryItem item = inventoryMap.get(itemId);
        if (item != null && quantity > 0) {
            item.addStock(quantity);
            persistInventory();
            syncStockToDatabase(itemId, item.getStockQuantity());

            ConsoleUtils.printSuccess("Restocked " + quantity + " units for '" + item.getItemName() +
                    "'. New Total: " + item.getStockQuantity());
        }
    }

    public synchronized boolean updateLowStockThreshold(int itemId, int newThreshold) {
        InventoryItem item = inventoryMap.get(itemId);
        if (item == null || newThreshold < 0) return false;
        item.setLowStockThreshold(newThreshold);
        persistInventory();

        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE inventory SET low_stock_threshold = ? WHERE item_id = ?")) {
                ps.setInt(1, newThreshold);
                ps.setInt(2, itemId);
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        }
        return true;
    }

    private void syncStockToDatabase(int itemId, int stockQuantity) {
        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE inventory SET stock_quantity = ? WHERE item_id = ?")) {
                ps.setInt(1, stockQuantity);
                ps.setInt(2, itemId);
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        }
    }

    public List<InventoryItem> getLowStockItems() {
        loadInventoryFromDatabase();
        List<InventoryItem> lowStockList = new ArrayList<>();
        for (InventoryItem item : inventoryMap.values()) {
            if (item.isLowStock()) {
                lowStockList.add(item);
            }
        }
        lowStockList.sort(Comparator.comparingInt(InventoryItem::getStockQuantity));
        return lowStockList;
    }

    public void displayInventoryTable() {
        displayInventoryRows(getAllInventoryItems(), "Real-Time Inventory & Stock Dashboard");
    }

    public void displayLowStockAlerts() {
        List<InventoryItem> low = getLowStockItems();
        if (low.isEmpty()) {
            ConsoleUtils.printHeader("Low-Stock Alerts");
            ConsoleUtils.printSuccess("All items are sufficiently stocked!");
            ConsoleUtils.printDivider();
            return;
        }
        displayInventoryRows(low, "Low-Stock & Out-of-Stock Alerts");
    }

    private void displayInventoryRows(List<InventoryItem> items, String title) {
        ConsoleUtils.printHeader(title);
        System.out.printf("%-6s | %-30s | %-10s | %-10s | %-12s%n",
                "ID", "Item Name", "Stock Qty", "Threshold", "Status");
        ConsoleUtils.printDivider();
        for (InventoryItem item : items) {
            String status = item.isOutOfStock() ? ConsoleUtils.RED + "OUT OF STOCK" + ConsoleUtils.RESET
                    : (item.isLowStock() ? ConsoleUtils.YELLOW + "LOW STOCK" + ConsoleUtils.RESET
                                         : ConsoleUtils.GREEN + "IN STOCK" + ConsoleUtils.RESET);

            System.out.printf("%-6d | %-30s | %-10d | %-10d | %s%n",
                    item.getItemId(),
                    ConsoleUtils.truncate(item.getItemName(), 30),
                    item.getStockQuantity(),
                    item.getLowStockThreshold(),
                    ConsoleUtils.padRight(status, 12));
        }
        ConsoleUtils.printDivider();
    }
}
