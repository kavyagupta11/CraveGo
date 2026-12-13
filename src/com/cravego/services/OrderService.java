package com.cravego.services;

import com.cravego.common.ConsoleUtils;
import com.cravego.db.DatabaseConnection;
import com.cravego.db.DatabaseInitializer;
import com.cravego.db.FilePersistenceService;
import com.cravego.models.Bill;
import com.cravego.models.CartItem;
import com.cravego.models.Order;
import com.cravego.models.OrderItem;
import com.cravego.models.OrderStatus;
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
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Order Processing & Concurrency Management Service
// # ==============================================================================

public class OrderService {
    private static final String ORDERS_FILE = "orders.dat";
    private static final AtomicInteger orderIdCounter = new AtomicInteger(5001);
    private final Map<Integer, Order> ordersMap = new ConcurrentHashMap<>();
    private final BillingService billingService;
    private final InventoryService inventoryService;
    private final ScheduledExecutorService kitchenWorkerPool;

    public OrderService(BillingService billingService, InventoryService inventoryService) {
        this.billingService = billingService;
        this.inventoryService = inventoryService;
        this.kitchenWorkerPool = Executors.newScheduledThreadPool(2, r -> {
            Thread t = new Thread(r, "CraveGo-KitchenWorker");
            t.setDaemon(true);
            return t;
        });

        seedOrLoadLocalOrders();
        loadOrdersFromDatabase();
    }

    @SuppressWarnings("unchecked")
    private void seedOrLoadLocalOrders() {
        Map<Integer, Order> saved = FilePersistenceService.loadObject(ORDERS_FILE, Map.class);
        if (saved != null && !saved.isEmpty()) {
            ordersMap.putAll(saved);
            int maxId = 5000;
            for (Integer id : ordersMap.keySet()) {
                if (id > maxId) maxId = id;
            }
            orderIdCounter.set(maxId + 1);
        } else {
            List<OrderItem> items1 = new ArrayList<>();
            items1.add(new OrderItem(101, "Classic Cheesy Burger", 2, 149.00, "Size: REGULAR | Spice: MEDIUM", 298.00));
            items1.add(new OrderItem(107, "Iced Caramel Macchiato", 1, 119.00, "Size: REGULAR", 119.00));

            Order o1 = new Order(5001, 2, "Alex Morgan", "9123456780", items1, Order.OrderType.DINE_IN, "Extra ketchup packets");
            Bill b1 = billingService.generateBill(5001, 417.00, Order.OrderType.DINE_IN, "FLAT20", "UPI", 2);
            o1.setBill(b1);
            o1.setPaymentMethod("UPI");
            o1.setStatus(OrderStatus.PREPARING);
            ordersMap.put(o1.getOrderId(), o1);
            orderIdCounter.set(5002);
            persistOrders();
        }
    }

    private void persistOrders() {
        FilePersistenceService.saveObject(ORDERS_FILE, new HashMap<>(ordersMap));
    }

    public synchronized Order placeOrder(int userId, String customerName, String customerPhone,
                                         List<CartItem> cartItems, Order.OrderType orderType,
                                         String specialInstructions, String couponCode, String paymentMethod) {
        // 1. Atomically verify and deduct stock for all items in cart
        if (!inventoryService.reserveStockForCart(cartItems)) {
            return null;
        }

        // 2. Convert CartItems to OrderItems
        List<OrderItem> orderItems = new ArrayList<>();
        double subtotal = 0.0;
        for (CartItem ci : cartItems) {
            OrderItem oi = new OrderItem(
                    ci.getMenuItem().getItemId(),
                    ci.getMenuItem().getName(),
                    ci.getQuantity(),
                    ci.getEffectiveUnitPrice(),
                    ci.getCustomization().getSummary(),
                    ci.getSubtotal()
            );
            orderItems.add(oi);
            subtotal += ci.getSubtotal();
        }

        // 3. Generate unique thread-safe Order ID
        int orderId = orderIdCounter.getAndIncrement();

        // 4. Construct Order entity
        Order order = new Order(orderId, userId, customerName, customerPhone, orderItems, orderType, specialInstructions);
        order.setPaymentMethod(paymentMethod);

        // 5. Generate and attach Bill (with dynamic coupon validation)
        Bill bill = billingService.generateBill(orderId, subtotal, orderType, couponCode, paymentMethod, userId);
        order.setBill(bill);
        if (bill.getDiscountAmount() > 0 && !"NONE".equals(bill.getAppliedCoupon())) {
            billingService.getCouponService().recordUsage(bill.getAppliedCoupon(), userId);
        }

        // 6. Save in thread-safe map & local file
        ordersMap.put(orderId, order);
        persistOrders();

        // 7. Persist to MySQL database if connected
        saveOrderToDatabase(order, bill);

        // 8. Schedule concurrent kitchen preparation simulation
        scheduleKitchenWorkflow(order);

        return order;
    }

    private void saveOrderToDatabase(Order order, Bill bill) {
        DatabaseInitializer.ensureSchemaUpgrades();
        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try {
                String sql = "INSERT INTO orders (order_id, user_id, customer_name, customer_phone, total_amount, " +
                             "packaging_fee, delivery_fee, tax_amount, discount_amount, applied_coupon, final_amount, " +
                             "payment_method, order_status, order_type, special_instructions) " +
                             "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, order.getOrderId());
                    if (order.getUserId() > 0 && order.getUserId() < 900) {
                        ps.setInt(2, order.getUserId());
                    } else {
                        ps.setNull(2, java.sql.Types.INTEGER);
                    }
                    ps.setString(3, order.getCustomerName());
                    ps.setString(4, order.getCustomerPhone());
                    ps.setDouble(5, bill.getSubtotal());
                    ps.setDouble(6, bill.getPackagingFee());
                    ps.setDouble(7, bill.getDeliveryFee());
                    ps.setDouble(8, bill.getTaxAmount());
                    ps.setDouble(9, bill.getDiscountAmount());
                    ps.setString(10, bill.getAppliedCoupon());
                    ps.setDouble(11, bill.getFinalTotal());
                    ps.setString(12, bill.getPaymentMethod());
                    ps.setString(13, order.getStatus().name());
                    ps.setString(14, order.getOrderType().name());
                    ps.setString(15, order.getSpecialInstructions());
                    ps.executeUpdate();
                }

                String itemSql = "INSERT INTO order_items (order_id, item_id, item_name, quantity, unit_price, customization_details, subtotal) " +
                                 "VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement itemPs = conn.prepareStatement(itemSql)) {
                    for (OrderItem oi : order.getItems()) {
                        itemPs.setInt(1, order.getOrderId());
                        itemPs.setInt(2, oi.getItemId());
                        itemPs.setString(3, oi.getItemName());
                        itemPs.setInt(4, oi.getQuantity());
                        itemPs.setDouble(5, oi.getUnitPrice());
                        itemPs.setString(6, oi.getCustomizationDetails());
                        itemPs.setDouble(7, oi.getSubtotal());
                        itemPs.addBatch();
                    }
                    itemPs.executeBatch();
                }
            } catch (SQLException ignored) {}
        }
    }

    private void scheduleKitchenWorkflow(Order order) {
        kitchenWorkerPool.schedule(() -> {
            if (order.getStatus() == OrderStatus.PLACED) {
                updateOrderStatus(order.getOrderId(), OrderStatus.PREPARING);
            }
        }, 8, TimeUnit.SECONDS);

        kitchenWorkerPool.schedule(() -> {
            if (order.getStatus() == OrderStatus.PREPARING) {
                updateOrderStatus(order.getOrderId(), OrderStatus.READY);
            }
        }, 20, TimeUnit.SECONDS);

        kitchenWorkerPool.schedule(() -> {
            if (order.getStatus() == OrderStatus.READY) {
                if (order.getOrderType() == Order.OrderType.DELIVERY) {
                    updateOrderStatus(order.getOrderId(), OrderStatus.OUT_FOR_DELIVERY);
                } else {
                    updateOrderStatus(order.getOrderId(), OrderStatus.DELIVERED);
                }
            }
        }, 35, TimeUnit.SECONDS);

        if (order.getOrderType() == Order.OrderType.DELIVERY) {
            kitchenWorkerPool.schedule(() -> {
                if (order.getStatus() == OrderStatus.OUT_FOR_DELIVERY) {
                    updateOrderStatus(order.getOrderId(), OrderStatus.DELIVERED);
                }
            }, 50, TimeUnit.SECONDS);
        }
    }

    public Order getOrder(int orderId) {
        return ordersMap.get(orderId);
    }

    public void loadOrdersFromDatabase() {
        DatabaseInitializer.ensureSchemaUpgrades();
        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try {
                String sql = "SELECT * FROM orders ORDER BY order_id ASC";
                try (Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(sql)) {
                    int maxId = Math.max(5000, orderIdCounter.get() - 1);
                    while (rs.next()) {
                        int orderId = rs.getInt("order_id");
                        if (orderId > maxId) maxId = orderId;
                        int userId = rs.getInt("user_id");
                        String customerName = rs.getString("customer_name");
                        String customerPhone = rs.getString("customer_phone");
                        double totalAmount = rs.getDouble("total_amount");
                        double packagingFee = rs.getDouble("packaging_fee");
                        double deliveryFee = rs.getDouble("delivery_fee");
                        double taxAmount = rs.getDouble("tax_amount");
                        double discountAmount = rs.getDouble("discount_amount");
                        String appliedCoupon = rs.getString("applied_coupon");
                        double finalAmount = rs.getDouble("final_amount");
                        String paymentMethod = rs.getString("payment_method");
                        String statusStr = rs.getString("order_status");
                        String typeStr = rs.getString("order_type");
                        String instructions = rs.getString("special_instructions");

                        OrderStatus status = OrderStatus.PLACED;
                        try { status = OrderStatus.valueOf(statusStr); } catch (Exception ignored) {}
                        Order.OrderType orderType = Order.OrderType.DINE_IN;
                        try { orderType = Order.OrderType.valueOf(typeStr); } catch (Exception ignored) {}

                        List<OrderItem> items = new ArrayList<>();
                        String itemSql = "SELECT * FROM order_items WHERE order_id = ?";
                        try (PreparedStatement itemPs = conn.prepareStatement(itemSql)) {
                            itemPs.setInt(1, orderId);
                            try (ResultSet itemRs = itemPs.executeQuery()) {
                                while (itemRs.next()) {
                                    items.add(new OrderItem(
                                            itemRs.getInt("item_id"),
                                            itemRs.getString("item_name"),
                                            itemRs.getInt("quantity"),
                                            itemRs.getDouble("unit_price"),
                                            itemRs.getString("customization_details"),
                                            itemRs.getDouble("subtotal")
                                    ));
                                }
                            }
                        }

                        Order o = new Order(orderId, userId, customerName, customerPhone, items, orderType, instructions);
                        o.setStatus(status);
                        o.setPaymentMethod(paymentMethod != null ? paymentMethod : "CASH");
                        Bill b = new Bill(orderId, orderId, totalAmount, packagingFee, deliveryFee,
                                discountAmount, appliedCoupon != null ? appliedCoupon : "NONE",
                                taxAmount, finalAmount, paymentMethod != null ? paymentMethod : "CASH", true);
                        o.setBill(b);
                        ordersMap.put(orderId, o);
                    }
                    orderIdCounter.set(maxId + 1);
                    persistOrders();
                }
            } catch (SQLException ignored) {}
        }
    }

    public List<Order> getAllOrders() {
        loadOrdersFromDatabase();
        List<Order> list = new ArrayList<>(ordersMap.values());
        list.sort((a, b) -> Integer.compare(b.getOrderId(), a.getOrderId()));
        return list;
    }

    public List<Order> getOrdersByCustomer(int userId) {
        loadOrdersFromDatabase();
        List<Order> customerOrders = new ArrayList<>();
        for (Order o : ordersMap.values()) {
            if (o.getUserId() == userId) {
                customerOrders.add(o);
            }
        }
        customerOrders.sort((a, b) -> Integer.compare(b.getOrderId(), a.getOrderId()));
        return customerOrders;
    }

    public Set<Integer> getTopSellingItemIds(int limit) {
        Map<Integer, Integer> counts = new HashMap<>();
        for (Order o : ordersMap.values()) {
            if (o.getStatus() == OrderStatus.CANCELLED || o.getItems() == null) continue;
            for (OrderItem oi : o.getItems()) {
                counts.merge(oi.getItemId(), oi.getQuantity(), Integer::sum);
            }
        }
        List<Map.Entry<Integer, Integer>> sorted = new ArrayList<>(counts.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        Set<Integer> top = new HashSet<>();
        for (int i = 0; i < Math.min(limit, sorted.size()); i++) {
            top.add(sorted.get(i).getKey());
        }
        return top;
    }

    public synchronized boolean updateOrderStatus(int orderId, OrderStatus newStatus) {
        Order order = ordersMap.get(orderId);
        if (order != null) {
            order.setStatus(newStatus);
            persistOrders();
            Connection conn = DatabaseConnection.getConnection();
            if (conn != null) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE orders SET order_status = ? WHERE order_id = ?")) {
                    ps.setString(1, newStatus.name());
                    ps.setInt(2, orderId);
                    ps.executeUpdate();
                } catch (SQLException ignored) {}
            }
            return true;
        }
        return false;
    }

    public synchronized boolean cancelOrder(int orderId) {
        return cancelOrder(orderId, true);
    }

    public synchronized boolean cancelOrder(int orderId, boolean isAdmin) {
        Order order = ordersMap.get(orderId);
        if (order == null) return false;

        OrderStatus current = order.getStatus();
        boolean cancellable = (current == OrderStatus.PLACED) ||
                              (isAdmin && current == OrderStatus.PREPARING);
        if (!cancellable) {
            return false;
        }

        updateOrderStatus(orderId, OrderStatus.CANCELLED);
        for (OrderItem oi : order.getItems()) {
            inventoryService.restockItem(oi.getItemId(), oi.getQuantity());
        }
        return true;
    }

    public void displayOrdersTable(List<Order> orders, String title) {
        ConsoleUtils.printHeader(title);
        if (orders.isEmpty()) {
            System.out.println("  No orders found.");
            ConsoleUtils.printDivider();
            return;
        }

        System.out.printf("%-9s | %-16s | %-10s | %-6s | %-10s | %-22s%n",
                "Order ID", "Customer", "Type", "Items", "Amount", "Current Status");
        ConsoleUtils.printDivider();

        for (Order o : orders) {
            String statusColor = ConsoleUtils.CYAN;
            if (o.getStatus() == OrderStatus.DELIVERED) statusColor = ConsoleUtils.GREEN;
            else if (o.getStatus() == OrderStatus.CANCELLED) statusColor = ConsoleUtils.RED;
            else if (o.getStatus() == OrderStatus.PREPARING) statusColor = ConsoleUtils.YELLOW;

            double finalAmt = o.getBill() != null ? o.getBill().getFinalTotal() : 0.0;
            String coloredStatus = statusColor + o.getStatus().getDisplayTitle() + ConsoleUtils.RESET;
            System.out.printf("#ORD-%-4d | %-16s | %-10s | %-6d | ₹%-9.2f | %s%n",
                    o.getOrderId(),
                    ConsoleUtils.truncate(o.getCustomerName(), 16),
                    o.getOrderType(),
                    o.getItems().size(),
                    finalAmt,
                    ConsoleUtils.padRight(coloredStatus, 22));
        }
        ConsoleUtils.printDivider();
    }
}
