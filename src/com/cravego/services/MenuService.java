package com.cravego.services;

import com.cravego.common.ConsoleUtils;
import com.cravego.db.DatabaseConnection;
import com.cravego.db.FilePersistenceService;
import com.cravego.models.Category;
import com.cravego.models.MenuItem;
import com.cravego.models.Order;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Menu Catalog Service
// # ==============================================================================

public class MenuService {
    private static final String CATEGORIES_FILE = "categories.dat";
    private static final String MENU_FILE = "menu_items.dat";

    private final Map<Integer, Category> categories = new ConcurrentHashMap<>();
    private final Map<Integer, MenuItem> menuItems = new ConcurrentHashMap<>();

    public MenuService() {
        seedOrLoadLocalData();
        loadFromDatabase();
    }

    @SuppressWarnings("unchecked")
    private void seedOrLoadLocalData() {
        Map<Integer, Category> savedCats = FilePersistenceService.loadObject(CATEGORIES_FILE, Map.class);
        if (savedCats != null && !savedCats.isEmpty()) {
            categories.putAll(savedCats);
        } else {
            categories.put(1, new Category(1, "Burgers & Wraps", "Gourmet burgers and fresh artisanal wraps"));
            categories.put(2, new Category(2, "Pizzas & Pastas", "Wood-fired pizzas and creamy hand-crafted pasta"));
            categories.put(3, new Category(3, "Beverages", "Refreshing mocktails, craft sodas, and hot coffee"));
            categories.put(4, new Category(4, "Desserts", "Decadent sweet treats and pastries"));
            persistCategories();
        }

        Map<Integer, MenuItem> savedItems = FilePersistenceService.loadObject(MENU_FILE, Map.class);
        if (savedItems != null && !savedItems.isEmpty()) {
            menuItems.putAll(savedItems);
        } else {
            menuItems.put(101, new MenuItem(101, 1, "Classic Cheesy Burger", "Grilled patty with cheddar cheese & lettuce", 149.00, true, true));
            menuItems.put(102, new MenuItem(102, 1, "Smoky BBQ Chicken Burger", "Crispy chicken breast with smoked bbq glaze", 199.00, false, true));
            menuItems.put(103, new MenuItem(103, 1, "Crispy Paneer Tikka Wrap", "Tandoori paneer rolled with onions & mint chutney", 129.00, true, true));
            menuItems.put(104, new MenuItem(104, 2, "Margherita Basil Pizza", "Fresh mozzarella, basil leaves & tomato sauce", 249.00, true, true));
            menuItems.put(105, new MenuItem(105, 2, "Fiery Peri-Peri Chicken Pizza", "Spicy grilled chicken with bell peppers", 329.00, false, true));
            menuItems.put(106, new MenuItem(106, 2, "Creamy Alfredo Penne", "Rich white sauce pasta tossed with sauteed mushrooms", 219.00, true, true));
            menuItems.put(107, new MenuItem(107, 3, "Iced Caramel Macchiato", "Cold espresso layered with vanilla and salted caramel", 119.00, true, true));
            menuItems.put(108, new MenuItem(108, 3, "Fresh Mint Mojito", "Crushed mint, lime wedges, and sparkling soda", 89.00, true, true));
            menuItems.put(109, new MenuItem(109, 4, "Warm Chocolate Lava Cake", "Gooey dark chocolate center served hot", 139.00, true, true));
            menuItems.put(110, new MenuItem(110, 4, "New York Cheesecake Slice", "Classic baked cheesecake with blueberry compote", 169.00, true, true));
            persistMenuItems();
        }
    }

    private void persistCategories() {
        FilePersistenceService.saveObject(CATEGORIES_FILE, new HashMap<>(categories));
    }

    private void persistMenuItems() {
        FilePersistenceService.saveObject(MENU_FILE, new HashMap<>(menuItems));
    }

    public void loadFromDatabase() {
        loadCategoriesFromDatabase();
        loadMenuItemsFromDatabase();
    }

    public void loadCategoriesFromDatabase() {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT category_id, name, description FROM categories")) {
            Map<Integer, Category> dbCats = new HashMap<>();
            while (rs.next()) {
                int id = rs.getInt("category_id");
                String name = rs.getString("name");
                String desc = rs.getString("description");
                dbCats.put(id, new Category(id, name, desc));
            }
            if (!dbCats.isEmpty()) {
                categories.clear();
                categories.putAll(dbCats);
                persistCategories();
            }
        } catch (SQLException ignored) {}
    }

    public void loadMenuItemsFromDatabase() {
        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try {
                String sql = "SELECT item_id, category_id, name, description, base_price, is_veg, is_available FROM menu_items";
                try (Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(sql)) {
                    Map<Integer, MenuItem> dbItems = new HashMap<>();
                    while (rs.next()) {
                        int id = rs.getInt("item_id");
                        int catId = rs.getInt("category_id");
                        String name = rs.getString("name");
                        String desc = rs.getString("description");
                        double price = rs.getDouble("base_price");
                        boolean isVeg = rs.getBoolean("is_veg");
                        boolean isAvail = rs.getBoolean("is_available");
                        dbItems.put(id, new MenuItem(id, catId, name, desc, price, isVeg, isAvail));
                    }
                    if (!dbItems.isEmpty()) {
                        menuItems.clear();
                        menuItems.putAll(dbItems);
                        persistMenuItems();
                    }
                }
            } catch (SQLException ignored) {}
        }
    }

    public void addCategory(Category category) {
        categories.put(category.getCategoryId(), category);
        persistCategories();

        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            String sql = "INSERT INTO categories (category_id, name, description) VALUES (?, ?, ?) " +
                         "ON DUPLICATE KEY UPDATE name=VALUES(name), description=VALUES(description)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, category.getCategoryId());
                ps.setString(2, category.getName());
                ps.setString(3, category.getDescription());
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        }
    }

    public int getNextCategoryId() {
        int max = 0;
        for (Integer id : categories.keySet()) {
            if (id > max) max = id;
        }
        return max + 1;
    }

    public void addMenuItem(MenuItem item) {
        menuItems.put(item.getItemId(), item);
        persistMenuItems();
    }

    public void updateMenuItem(MenuItem item) {
        menuItems.put(item.getItemId(), item);
        persistMenuItems();

        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            String sql = "UPDATE menu_items SET category_id=?, name=?, description=?, base_price=?, is_veg=?, is_available=? WHERE item_id=?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, item.getCategoryId());
                ps.setString(2, item.getName());
                ps.setString(3, item.getDescription());
                ps.setDouble(4, item.getBasePrice());
                ps.setBoolean(5, item.isVeg());
                ps.setBoolean(6, item.isAvailable());
                ps.setInt(7, item.getItemId());
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        }
    }

    public MenuItem getMenuItem(int itemId) {
        loadMenuItemsFromDatabase();
        return menuItems.get(itemId);
    }

    public boolean removeMenuItem(int itemId) {
        boolean removed = menuItems.remove(itemId) != null;
        if (removed) {
            persistMenuItems();
            Connection conn = DatabaseConnection.getConnection();
            if (conn != null) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM menu_items WHERE item_id = ?")) {
                    ps.setInt(1, itemId);
                    ps.executeUpdate();
                } catch (SQLException ignored) {}
            }
        }
        return removed;
    }

    public List<Category> getAllCategories() {
        loadCategoriesFromDatabase();
        List<Category> list = new ArrayList<>(categories.values());
        list.sort(Comparator.comparingInt(Category::getCategoryId));
        return list;
    }

    public Category getCategory(int categoryId) {
        loadCategoriesFromDatabase();
        return categories.get(categoryId);
    }

    public List<MenuItem> getAllMenuItems() {
        loadMenuItemsFromDatabase();
        List<MenuItem> items = new ArrayList<>(menuItems.values());
        items.sort(Comparator.comparingInt(MenuItem::getItemId));
        return items;
    }

    public List<MenuItem> getItemsByCategory(int categoryId) {
        loadMenuItemsFromDatabase();
        List<MenuItem> filtered = new ArrayList<>();
        for (MenuItem item : menuItems.values()) {
            if (item.getCategoryId() == categoryId) {
                filtered.add(item);
            }
        }
        filtered.sort(Comparator.comparingInt(MenuItem::getItemId));
        return filtered;
    }

    public List<MenuItem> searchByName(String keyword) {
        loadMenuItemsFromDatabase();
        List<MenuItem> matches = new ArrayList<>();
        String query = keyword.toLowerCase();
        for (MenuItem item : menuItems.values()) {
            if (item.getName().toLowerCase().contains(query) ||
                item.getDescription().toLowerCase().contains(query)) {
                matches.add(item);
            }
        }
        matches.sort(Comparator.comparingInt(MenuItem::getItemId));
        return matches;
    }

    public List<MenuItem> getItemsByDietary(boolean vegOnly) {
        loadMenuItemsFromDatabase();
        List<MenuItem> filtered = new ArrayList<>();
        for (MenuItem item : menuItems.values()) {
            if (item.isVeg() == vegOnly) {
                filtered.add(item);
            }
        }
        filtered.sort(Comparator.comparingInt(MenuItem::getItemId));
        return filtered;
    }

    public List<MenuItem> sortByPrice(List<MenuItem> items, boolean ascending) {
        List<MenuItem> sorted = new ArrayList<>(items);
        sorted.sort((a, b) -> ascending
                ? Double.compare(a.getBasePrice(), b.getBasePrice())
                : Double.compare(b.getBasePrice(), a.getBasePrice()));
        return sorted;
    }

    public void displayMenu(List<MenuItem> items, String headerTitle) {
        displayMenu(items, headerTitle, null, null, Collections.emptySet());
    }

    public void displayMenu(List<MenuItem> items, String headerTitle,
                            RatingService ratingService, Collection<Order> allOrders,
                            Set<Integer> bestsellerIds) {
        ConsoleUtils.printHeader(headerTitle);
        System.out.printf("%-5s | %-5s | %-28s | %-8s | %-10s | %-6s | %-30s%n",
                "ID", "Type", "Item Name", "Price", "Status", "Rating", "Description");
        ConsoleUtils.printDivider();
        if (items.isEmpty()) {
            System.out.println("  No items found in this selection.");
            ConsoleUtils.printDivider();
            return;
        }

        for (MenuItem item : items) {
            String typeBadge = item.isVeg() ? ConsoleUtils.GREEN + "[VEG]" + ConsoleUtils.RESET
                                            : ConsoleUtils.RED + "[NON]" + ConsoleUtils.RESET;
            String status = item.isAvailable() ? ConsoleUtils.GREEN + "Available" + ConsoleUtils.RESET
                                               : ConsoleUtils.RED + "Sold Out" + ConsoleUtils.RESET;
            String displayName = item.getName();
            if (bestsellerIds != null && bestsellerIds.contains(item.getItemId())) {
                displayName = "* " + displayName;
            }
            String ratingStr = "-";
            if (ratingService != null && allOrders != null) {
                double avg = ratingService.getAverageItemRating(item.getItemId(), allOrders);
                if (avg > 0) {
                    ratingStr = String.format("%.1f/5", avg);
                }
            }
            String desc = ConsoleUtils.truncate(item.getDescription(), 30);

            System.out.printf("%-5d | %s | %-28s | ₹%-7.2f | %s | %-6s | %-30s%n",
                    item.getItemId(),
                    ConsoleUtils.padRight(typeBadge, 5),
                    ConsoleUtils.truncate(displayName, 28),
                    item.getBasePrice(),
                    ConsoleUtils.padRight(status, 10),
                    ratingStr,
                    desc);
        }
        if (bestsellerIds != null && !bestsellerIds.isEmpty()) {
            System.out.println("  * = Bestseller");
        }
        ConsoleUtils.printDivider();
    }
}
