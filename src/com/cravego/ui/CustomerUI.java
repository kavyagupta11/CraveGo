package com.cravego.ui;

import com.cravego.common.ConsoleUtils;
import com.cravego.common.Constants;
import com.cravego.db.DatabaseInitializer;
import com.cravego.models.Category;
import com.cravego.models.Coupon;
import com.cravego.models.Customization;
import com.cravego.models.MenuItem;
import com.cravego.models.Order;
import com.cravego.models.OrderItem;
import com.cravego.models.OrderStatus;
import com.cravego.models.User;
import com.cravego.services.BillingService;
import com.cravego.services.CartService;
import com.cravego.services.CouponService;
import com.cravego.services.FavoriteService;
import com.cravego.services.InventoryService;
import com.cravego.services.MenuService;
import com.cravego.services.OrderService;
import com.cravego.services.RatingService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Customer & Guest Terminal Interface
// # ==============================================================================

public class CustomerUI {
    public interface GuestAuthPrompt {
        User promptLoginOrRegister();
    }

    private final MenuService menuService;
    private final CartService cartService;
    private final OrderService orderService;
    private final BillingService billingService;
    private final InventoryService inventoryService;
    private final OrderTrackingUI trackingUI;
    private final CouponService couponService;
    private final RatingService ratingService;
    private final FavoriteService favoriteService;

    public CustomerUI(MenuService menuService, CartService cartService, OrderService orderService,
                      BillingService billingService, InventoryService inventoryService,
                      OrderTrackingUI trackingUI, CouponService couponService,
                      RatingService ratingService, FavoriteService favoriteService) {
        this.menuService = menuService;
        this.cartService = cartService;
        this.orderService = orderService;
        this.billingService = billingService;
        this.inventoryService = inventoryService;
        this.trackingUI = trackingUI;
        this.couponService = couponService;
        this.ratingService = ratingService;
        this.favoriteService = favoriteService;
    }

    /**
     * Guest Menu Browsing (No Login Required).
     * Guests can explore the full catalog, filter, sort, search, and build a cart;
     * authentication is requested only when proceeding to checkout.
     */
    public User runGuestMenu(GuestAuthPrompt authPrompt) {
        boolean running = true;
        while (running) {
            ConsoleUtils.printHeader("Guest Menu Explorer (No Login Required)" +
                    (cartService.isEmpty() ? "" : " (Cart: " + cartService.getCartItems().size() + " items)"));
            System.out.println("  1. Browse Complete Menu (with Ratings & Bestsellers)");
            System.out.println("  2. Browse Menu by Category");
            System.out.println("  3. Filter by Dietary Preference (Veg / Non-Veg)");
            System.out.println("  4. Sort Menu by Price");
            System.out.println("  5. Search Food Items by Name/Keyword");
            System.out.println("  6. Add Item to Cart (Customize Meal)");
            System.out.println("  7. View & Modify Shopping Cart");
            System.out.println("  8. Proceed to Checkout (Sign In / Register)");
            System.out.println("  0. Return to Main Menu");
            ConsoleUtils.printDivider();

            int choice = ConsoleUtils.readInt("Select an option", 0, 8);
            switch (choice) {
                case 1:
                    displayEnhancedMenu(menuService.getAllMenuItems(), "CraveGo Delicious Menu Catalog");
                    ConsoleUtils.pause();
                    break;
                case 2:
                    handleCategoryBrowse();
                    break;
                case 3:
                    handleDietaryFilter();
                    break;
                case 4:
                    handlePriceSort();
                    break;
                case 5:
                    handleSearch();
                    break;
                case 6:
                    handleCustomizeAndAdd();
                    break;
                case 7:
                    handleCartManagement();
                    break;
                case 8:
                    if (cartService.isEmpty()) {
                        ConsoleUtils.printError("Your cart is empty! Add items before checking out.");
                        ConsoleUtils.pause();
                        break;
                    }
                    ConsoleUtils.printInfo("Sign in or create a quick account to complete your order (your cart will be preserved).");
                    User authenticated = authPrompt.promptLoginOrRegister();
                    if (authenticated != null) {
                        handleCheckout(authenticated);
                        return authenticated;
                    }
                    break;
                case 0:
                    running = false;
                    break;
            }
        }
        return null;
    }

    public void runCustomerMenu(User user) {
        boolean running = true;
        while (running) {
            ConsoleUtils.printHeader("Customer Hub – Welcome " + user.getFullName() +
                    (cartService.isEmpty() ? "" : " (Cart: " + cartService.getCartItems().size() + " items)"));
            System.out.println("  1.  Browse Complete Menu (with Ratings & Bestsellers)");
            System.out.println("  2.  Browse Menu by Category");
            System.out.println("  3.  Filter by Dietary Preference (Veg / Non-Veg)");
            System.out.println("  4.  Sort Menu by Price");
            System.out.println("  5.  Search Food Items by Name/Keyword");
            System.out.println("  6.  Place Order (Customize Meal & Add to Cart)");
            System.out.println("  7.  View & Modify Shopping Cart");
            System.out.println("  8.  Proceed to Checkout & Pay");
            System.out.println("  9.  My Order History (Reorder / Cancel / Rate / Receipt)");
            System.out.println("  10. My Favorite Dishes");
            System.out.println("  11. Live Order Status Tracker");
            System.out.println("  12. Account Profile & Change Password");
            System.out.println("  0.  Logout & Return to Main Menu");
            ConsoleUtils.printDivider();

            int choice = ConsoleUtils.readInt("Select an option", 0, 12);
            switch (choice) {
                case 1:
                    displayEnhancedMenu(menuService.getAllMenuItems(), "CraveGo Delicious Menu Catalog");
                    ConsoleUtils.pause();
                    break;
                case 2:
                    handleCategoryBrowse();
                    break;
                case 3:
                    handleDietaryFilter();
                    break;
                case 4:
                    handlePriceSort();
                    break;
                case 5:
                    handleSearch();
                    break;
                case 6:
                    handleCustomizeAndAdd();
                    break;
                case 7:
                    handleCartManagement();
                    break;
                case 8:
                    handleCheckout(user);
                    break;
                case 9:
                    handleOrderHistoryActions(user);
                    break;
                case 10:
                    handleFavorites(user);
                    break;
                case 11:
                    trackingUI.trackOrderPrompt(user.getUserId(), false);
                    break;
                case 12:
                    handleProfileAndSecurity(user);
                    break;
                case 0:
                    running = false;
                    break;
            }
        }
    }

    private void displayEnhancedMenu(List<MenuItem> items, String title) {
        Set<Integer> bestsellers = orderService.getTopSellingItemIds(3);
        menuService.displayMenu(items, title, ratingService, orderService.getAllOrders(), bestsellers);
    }

    private void handleCategoryBrowse() {
        ConsoleUtils.printHeader("Browse by Category");
        List<Category> categories = menuService.getAllCategories();
        if (categories.isEmpty()) {
            ConsoleUtils.printWarning("No categories available.");
            ConsoleUtils.pause();
            return;
        }
        for (int i = 0; i < categories.size(); i++) {
            Category cat = categories.get(i);
            System.out.println("  " + (i + 1) + ". " + cat.getName() + " (" + cat.getDescription() + ")");
        }
        int selection = ConsoleUtils.readInt("Select Category", 1, categories.size());
        Category selected = categories.get(selection - 1);
        displayEnhancedMenu(menuService.getItemsByCategory(selected.getCategoryId()), selected.getName());
        ConsoleUtils.pause();
    }

    private void handleDietaryFilter() {
        ConsoleUtils.printHeader("Dietary Preference Filter");
        System.out.println("  1. Pure Vegetarian Only");
        System.out.println("  2. Non-Vegetarian Only");
        int pref = ConsoleUtils.readInt("Select option", 1, 2);
        boolean vegOnly = (pref == 1);
        List<MenuItem> items = menuService.getItemsByDietary(vegOnly);
        displayEnhancedMenu(items, vegOnly ? "Pure Vegetarian Delights" : "Non-Vegetarian Specialties");
        ConsoleUtils.pause();
    }

    private void handlePriceSort() {
        ConsoleUtils.printHeader("Sort Menu by Price");
        System.out.println("  1. Price: Low to High");
        System.out.println("  2. Price: High to Low");
        int choice = ConsoleUtils.readInt("Select sort order", 1, 2);
        List<MenuItem> sorted = menuService.sortByPrice(menuService.getAllMenuItems(), choice == 1);
        displayEnhancedMenu(sorted, choice == 1 ? "Menu (Lowest Price First)" : "Menu (Highest Price First)");
        ConsoleUtils.pause();
    }

    private void handleSearch() {
        ConsoleUtils.printHeader("Search Food Items");
        String keyword = ConsoleUtils.readNonEmptyString("Enter search keyword (e.g. Burger, Pizza, Mocha)", 1);
        List<MenuItem> results = menuService.searchByName(keyword);
        displayEnhancedMenu(results, "Search Results for '" + keyword + "'");
        ConsoleUtils.pause();
    }

    private void handleCustomizeAndAdd() {
        ConsoleUtils.printHeader("Place Order – Add Item to Cart");
        int itemId = ConsoleUtils.readInt("Enter Item ID to order", 1, 9999);
        MenuItem item = menuService.getMenuItem(itemId);

        if (item == null) {
            ConsoleUtils.printError("Invalid Item ID!");
            ConsoleUtils.pause();
            return;
        }

        if (!item.isAvailable()) {
            ConsoleUtils.printError("Sorry! '" + item.getName() + "' is currently sold out.");
            ConsoleUtils.pause();
            return;
        }

        System.out.println("Selected: " + ConsoleUtils.BOLD + item.getName() + ConsoleUtils.RESET +
                " (Base Price: ₹" + item.getBasePrice() + ")");

        Customization customization = new Customization();

        System.out.println("\nSelect Portion Size:");
        System.out.println(" 1. REGULAR (Standard portion, +₹0)");
        System.out.println(" 2. LARGE (Generous meal, +₹40)");
        System.out.println(" 3. FAMILY PACK (Sharing meal, +₹90)");
        int sizeChoice = ConsoleUtils.readInt("Size", 1, 3);
        if (sizeChoice == 2) customization.setPortionSize(Customization.PortionSize.LARGE);
        else if (sizeChoice == 3) customization.setPortionSize(Customization.PortionSize.FAMILY);

        System.out.println("\nSelect Spice Level:");
        System.out.println(" 1. MILD       (Low heat, kid-friendly)");
        System.out.println(" 2. MEDIUM     (Standard chef's balance)");
        System.out.println(" 3. SPICY      (Bold kick)");
        System.out.println(" 4. EXTRA HOT  (Flaming spicy)");
        int spiceChoice = ConsoleUtils.readInt("Spice", 1, 4);
        switch (spiceChoice) {
            case 1: customization.setSpiceLevel(Customization.SpiceLevel.MILD); break;
            case 2: customization.setSpiceLevel(Customization.SpiceLevel.MEDIUM); break;
            case 3: customization.setSpiceLevel(Customization.SpiceLevel.SPICY); break;
            case 4: customization.setSpiceLevel(Customization.SpiceLevel.EXTRA_HOT); break;
        }

        boolean addMoreAddons = ConsoleUtils.readYesNo("Would you like to select delicious add-ons?");
        if (addMoreAddons) {
            System.out.println("Available Add-ons:");
            System.out.println(" 1. Extra Melted Cheese (+₹30.00)");
            System.out.println(" 2. Jalapeno & Red Paprika (+₹20.00)");
            System.out.println(" 3. Double Gourmet Patty (+₹60.00)");
            System.out.println(" 4. Artisanal Garlic Dip (+₹25.00)");
            System.out.println(" 5. Crispy Bacon Strips (+₹50.00)");

            String selectedAddons = ConsoleUtils.readString("Enter add-on numbers separated by commas (e.g. 1, 2) or press Enter to skip");
            if (!selectedAddons.trim().isEmpty()) {
                String[] parts = selectedAddons.split(",");
                for (String p : parts) {
                    try {
                        int num = Integer.parseInt(p.trim());
                        switch (num) {
                            case 1: customization.addAddOn(new Customization.AddOn("Extra Cheese", 30.00)); break;
                            case 2: customization.addAddOn(new Customization.AddOn("Jalapeno & Paprika", 20.00)); break;
                            case 3: customization.addAddOn(new Customization.AddOn("Double Patty", 60.00)); break;
                            case 4: customization.addAddOn(new Customization.AddOn("Garlic Dip", 25.00)); break;
                            case 5: customization.addAddOn(new Customization.AddOn("Crispy Bacon", 50.00)); break;
                        }
                    } catch (NumberFormatException ignored) {}
                }
            }
        }

        String notes = ConsoleUtils.readString("Special requests / Chef instructions (e.g., 'no mayo, crispy bun') [or press Enter]");
        customization.setSpecialInstructions(notes);

        int quantity = ConsoleUtils.readInt("Enter quantity", 1, 20);
        cartService.addItem(item, customization, quantity);
        ConsoleUtils.pause();
    }

    private void handleCartManagement() {
        cartService.displayCart();
        if (cartService.isEmpty()) {
            ConsoleUtils.pause();
            return;
        }

        System.out.println("  1. Update Item Quantity");
        System.out.println("  2. Remove an Item from Cart");
        System.out.println("  3. Clear Entire Cart");
        System.out.println("  0. Back");
        int action = ConsoleUtils.readInt("Choice", 0, 3);
        if (action == 1) {
            int itemNum = ConsoleUtils.readInt("Enter Item # from cart", 1, cartService.getCartItems().size());
            int newQty = ConsoleUtils.readInt("Enter new quantity (0 to remove)", 0, 50);
            cartService.updateQuantity(itemNum - 1, newQty);
        } else if (action == 2) {
            int itemNum = ConsoleUtils.readInt("Enter Item # to remove", 1, cartService.getCartItems().size());
            cartService.removeItem(itemNum - 1);
        } else if (action == 3) {
            if (ConsoleUtils.readYesNo("Are you sure you want to empty your cart?")) {
                cartService.clearCart();
                ConsoleUtils.printSuccess("Cart cleared.");
            }
        }
        ConsoleUtils.pause();
    }

    private void handleCheckout(User user) {
        if (cartService.isEmpty()) {
            ConsoleUtils.printError("Your cart is empty! Please add items before checking out.");
            ConsoleUtils.pause();
            return;
        }

        cartService.displayCart();
        if (!ConsoleUtils.readYesNo("Proceed to order placement and checkout?")) {
            return;
        }

        ConsoleUtils.printHeader("Order & Delivery Details");
        System.out.println("Select Dining Option:");
        System.out.println("  1. Dine-In (Table Service)");
        System.out.println("  2. Takeaway / Self-Pickup (+₹" + Constants.PACKAGING_FEE + " packaging)");
        System.out.println("  3. Express Home Delivery (+₹" + (Constants.PACKAGING_FEE + Constants.DELIVERY_FEE) + ")");
        int typeChoice = ConsoleUtils.readInt("Dining Option", 1, 3);
        Order.OrderType orderType = (typeChoice == 1) ? Order.OrderType.DINE_IN
                : (typeChoice == 2 ? Order.OrderType.TAKEAWAY : Order.OrderType.DELIVERY);

        String deliveryNotes = "";
        if (orderType == Order.OrderType.DINE_IN) {
            deliveryNotes = "Table #" + ConsoleUtils.readNonEmptyString("Enter Table Number", 1);
        } else if (orderType == Order.OrderType.DELIVERY) {
            String saved = user.getSavedAddress();
            if (saved != null && !saved.isEmpty() && ConsoleUtils.readYesNo("Use saved address (" + saved + ")?")) {
                deliveryNotes = "Delivery Address: " + saved;
            } else {
                String addr = ConsoleUtils.readNonEmptyString("Enter Complete Delivery Address", 5);
                deliveryNotes = "Delivery Address: " + addr;
                if (ConsoleUtils.readYesNo("Save this address to your profile for future orders?")) {
                    DatabaseInitializer.updateProfile(user, user.getFullName(), user.getPhone(), addr);
                }
            }
        }

        List<Coupon> activeCoupons = couponService.getActiveCoupons();
        if (!activeCoupons.isEmpty()) {
            System.out.println("\nAvailable Promo Coupons:");
            for (Coupon c : activeCoupons) {
                System.out.println("  • " + c.getCode() + " : " + c.getDescription());
            }
        }
        String coupon = "";
        double subtotal = cartService.calculateSubtotal();
        while (true) {
            String entered = ConsoleUtils.readString("Enter Coupon Code (or press Enter to skip)");
            if (entered.isEmpty()) {
                break;
            }
            CouponService.CouponValidationResult res = couponService.validateAndCalculate(entered, subtotal, user.getUserId());
            if (res.isValid()) {
                coupon = res.getNormalizedCode();
                ConsoleUtils.printSuccess(res.getMessage());
                break;
            } else {
                ConsoleUtils.printError(res.getMessage());
                if (!ConsoleUtils.readYesNo("Try another coupon code?")) {
                    break;
                }
            }
        }

        System.out.println("\nSelect Payment Method:");
        System.out.println("  1. UPI (Google Pay, PhonePe, Paytm)");
        System.out.println("  2. Credit / Debit Card (Visa, MasterCard)");
        System.out.println("  3. CraveGo Instant Wallet");
        System.out.println("  4. Cash on Delivery / Pay at Counter");
        int payChoice = ConsoleUtils.readInt("Payment Option", 1, 4);
        String paymentMethod;
        switch (payChoice) {
            case 1: paymentMethod = "UPI"; break;
            case 2: paymentMethod = "CARD"; break;
            case 3: paymentMethod = "WALLET"; break;
            default: paymentMethod = "CASH"; break;
        }

        ConsoleUtils.printInfo("Processing order and verifying live inventory...");
        Order placedOrder = orderService.placeOrder(
                user.getUserId(),
                user.getFullName(),
                user.getPhone(),
                cartService.getCartItems(),
                orderType,
                deliveryNotes,
                coupon,
                paymentMethod
        );

        if (placedOrder != null) {
            cartService.clearCart();
            ConsoleUtils.printSuccess("Order placed successfully! Generated Order ID: #ORD-" + placedOrder.getOrderId());
            billingService.printThermalReceipt(placedOrder);
            if (ConsoleUtils.readYesNo("Save a copy of this receipt to a .txt file?")) {
                String path = billingService.saveReceiptToFile(placedOrder);
                if (path != null) {
                    ConsoleUtils.printSuccess("Receipt saved to: " + path);
                } else {
                    ConsoleUtils.printError("Could not save receipt file.");
                }
            }
            ConsoleUtils.printInfo("Your order is now being queued in the kitchen.");
            ConsoleUtils.pause();
        } else {
            ConsoleUtils.printError("Could not place order. Please review item quantities or stock.");
            ConsoleUtils.pause();
        }
    }

    private void handleOrderHistoryActions(User user) {
        List<Order> history = orderService.getOrdersByCustomer(user.getUserId());
        orderService.displayOrdersTable(history, "My Order History");
        if (history.isEmpty()) {
            ConsoleUtils.pause();
            return;
        }

        System.out.println("  1. Reorder from a Past Order (Add Items to Cart)");
        System.out.println("  2. Cancel a Placed Order");
        System.out.println("  3. Rate a Delivered Order");
        System.out.println("  4. View & Export Order Receipt (.txt)");
        System.out.println("  0. Back");
        int action = ConsoleUtils.readInt("Choice", 0, 4);
        if (action == 0) return;

        int orderId = ConsoleUtils.readInt("Enter Order ID (e.g. 5001)", 1000, 99999);
        Order target = orderService.getOrder(orderId);
        if (target == null || target.getUserId() != user.getUserId()) {
            ConsoleUtils.printError("Order #ORD-" + orderId + " not found in your account!");
            ConsoleUtils.pause();
            return;
        }

        switch (action) {
            case 1:
                int added = 0;
                for (OrderItem oi : target.getItems()) {
                    MenuItem mi = menuService.getMenuItem(oi.getItemId());
                    if (mi != null && mi.isAvailable()) {
                        cartService.addItem(mi, new Customization(), oi.getQuantity());
                        added++;
                    }
                }
                if (added == 0) {
                    ConsoleUtils.printWarning("None of the items in #ORD-" + orderId + " are currently available.");
                } else {
                    ConsoleUtils.printSuccess("Added " + added + " item(s) from #ORD-" + orderId + " to your cart!");
                }
                ConsoleUtils.pause();
                break;
            case 2:
                if (orderService.cancelOrder(orderId, false)) {
                    ConsoleUtils.printSuccess("Order #ORD-" + orderId + " has been cancelled and stock restored.");
                } else {
                    ConsoleUtils.printError("Only orders in PLACED status can be cancelled by customers (Current: "
                            + target.getStatus().getDisplayTitle() + ").");
                }
                ConsoleUtils.pause();
                break;
            case 3:
                if (target.getStatus() != OrderStatus.DELIVERED) {
                    ConsoleUtils.printError("You can rate an order once it has been DELIVERED.");
                } else {
                    int stars = ConsoleUtils.readInt("Rate your experience (1-5 stars)", 1, 5);
                    String comment = ConsoleUtils.readString("Leave a short review (or press Enter)");
                    if (ratingService.submitRating(target, user.getUserId(), stars, comment)) {
                        ConsoleUtils.printSuccess("Thank you for rating #ORD-" + orderId + " (" + stars + "/5)!");
                    }
                }
                ConsoleUtils.pause();
                break;
            case 4:
                billingService.printThermalReceipt(target);
                String path = billingService.saveReceiptToFile(target);
                if (path != null) {
                    ConsoleUtils.printSuccess("Receipt exported to: " + path);
                }
                ConsoleUtils.pause();
                break;
        }
    }

    private void handleFavorites(User user) {
        boolean stay = true;
        while (stay) {
            Set<Integer> favIds = favoriteService.getFavoriteItemIds(user.getUserId());
            List<MenuItem> favItems = new ArrayList<>();
            for (Integer id : favIds) {
                MenuItem mi = menuService.getMenuItem(id);
                if (mi != null) favItems.add(mi);
            }
            displayEnhancedMenu(favItems, "My Favorite Dishes");
            System.out.println("  1. Add an Item to Favorites");
            System.out.println("  2. Remove an Item from Favorites");
            System.out.println("  3. Quick-Add a Favorite to Cart");
            System.out.println("  0. Back");
            int choice = ConsoleUtils.readInt("Choice", 0, 3);
            switch (choice) {
                case 1:
                    int addId = ConsoleUtils.readInt("Enter Item ID to favorite", 1, 9999);
                    MenuItem toAdd = menuService.getMenuItem(addId);
                    if (toAdd != null) {
                        favoriteService.addFavorite(user.getUserId(), addId);
                        ConsoleUtils.printSuccess("Saved '" + toAdd.getName() + "' to favorites!");
                    } else {
                        ConsoleUtils.printError("Item not found.");
                    }
                    ConsoleUtils.pause();
                    break;
                case 2:
                    int remId = ConsoleUtils.readInt("Enter Item ID to remove", 1, 9999);
                    if (favoriteService.removeFavorite(user.getUserId(), remId)) {
                        ConsoleUtils.printSuccess("Removed item #" + remId + " from favorites.");
                    } else {
                        ConsoleUtils.printError("Item was not in your favorites.");
                    }
                    ConsoleUtils.pause();
                    break;
                case 3:
                    int orderId = ConsoleUtils.readInt("Enter Favorite Item ID to add to cart", 1, 9999);
                    MenuItem fav = menuService.getMenuItem(orderId);
                    if (fav != null && fav.isAvailable()) {
                        int qty = ConsoleUtils.readInt("Quantity", 1, 20);
                        cartService.addItem(fav, new Customization(), qty);
                    } else {
                        ConsoleUtils.printError("Item unavailable or not found.");
                    }
                    ConsoleUtils.pause();
                    break;
                case 0:
                    stay = false;
                    break;
            }
        }
    }

    private void handleProfileAndSecurity(User user) {
        ConsoleUtils.printHeader("My Profile & Security");
        System.out.println("  Username      : " + user.getUsername());
        System.out.println("  Full Name     : " + user.getFullName());
        System.out.println("  Phone         : " + user.getPhone());
        System.out.println("  Saved Address : " + (user.getSavedAddress().isEmpty() ? "(not set)" : user.getSavedAddress()));
        ConsoleUtils.printDivider();
        System.out.println("  1. Update Name / Phone / Delivery Address");
        System.out.println("  2. Change Password");
        System.out.println("  3. Toggle Terminal ANSI Colors (" + (ConsoleUtils.isColorEnabled() ? "ON" : "OFF") + ")");
        System.out.println("  0. Back");
        int choice = ConsoleUtils.readInt("Choice", 0, 3);
        switch (choice) {
            case 1:
                String newName = ConsoleUtils.readString("New Full Name (Enter to keep '" + user.getFullName() + "')");
                String newPhone = ConsoleUtils.readString("New 10-digit Phone (Enter to keep '" + user.getPhone() + "')");
                if (!newPhone.isEmpty() && !newPhone.matches("^\\d{10}$")) {
                    ConsoleUtils.printError("Invalid 10-digit phone number. Phone not changed.");
                    newPhone = user.getPhone();
                }
                String newAddr = ConsoleUtils.readString("New Default Address (Enter to keep current)");
                DatabaseInitializer.updateProfile(
                        user,
                        newName.isEmpty() ? user.getFullName() : newName,
                        newPhone.isEmpty() ? user.getPhone() : newPhone,
                        newAddr.isEmpty() ? user.getSavedAddress() : newAddr
                );
                ConsoleUtils.printSuccess("Profile updated!");
                ConsoleUtils.pause();
                break;
            case 2:
                String currentPass = ConsoleUtils.readPassword("Current Password");
                String newPass = ConsoleUtils.readPassword("New Password (min " + Constants.MIN_PASSWORD_LENGTH + " chars)");
                String confirmPass = ConsoleUtils.readPassword("Confirm New Password");
                if (!newPass.equals(confirmPass)) {
                    ConsoleUtils.printError("New passwords do not match.");
                } else if (newPass.length() < Constants.MIN_PASSWORD_LENGTH) {
                    ConsoleUtils.printError("Password must be at least " + Constants.MIN_PASSWORD_LENGTH + " characters.");
                } else if (DatabaseInitializer.changePassword(user, currentPass, newPass)) {
                    ConsoleUtils.printSuccess("Password changed and hashed securely!");
                } else {
                    ConsoleUtils.printError("Current password is incorrect.");
                }
                ConsoleUtils.pause();
                break;
            case 3:
                ConsoleUtils.toggleColors();
                ConsoleUtils.pause();
                break;
            case 0:
                break;
        }
    }
}
