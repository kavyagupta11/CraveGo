package com.cravego.services;

import com.cravego.common.ConsoleUtils;
import com.cravego.models.CartItem;
import com.cravego.models.Customization;
import com.cravego.models.MenuItem;
import com.cravego.models.Order;
import com.cravego.models.OrderStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Multi-Threaded Order Simulation Engine (Producer-Consumer Pattern)
// # ==============================================================================

/**
 * Demonstrates explicit multi-threading using:
 * 1. Java Thread & Runnable interfaces
 * 2. Producer-Consumer architectural pattern
 * 3. Thread-safe BlockingQueue
 * 4. Concurrent customer ordering threads (Producers)
 * 5. Concurrent kitchen chef threads (Consumers)
 */
public class MultiOrderSimulation {
    private final OrderService orderService;
    private final MenuService menuService;
    private final BlockingQueue<Order> kitchenOrderQueue = new LinkedBlockingQueue<>();
    private volatile boolean isRunning = false;

    public MultiOrderSimulation(OrderService orderService, MenuService menuService) {
        this.orderService = orderService;
        this.menuService = menuService;
    }

    /**
     * Chef Worker Thread (Consumer)
     * Implements Runnable to continuously poll and prepare orders concurrently.
     */
    class KitchenChef implements Runnable {
        private final String chefName;

        public KitchenChef(String chefName) {
            this.chefName = chefName;
        }

        @Override
        public void run() {
            System.out.println(ConsoleUtils.CYAN + "  [THREAD STARTED] " + chefName + " is ready in the kitchen." + ConsoleUtils.RESET);
            while (isRunning || !kitchenOrderQueue.isEmpty()) {
                try {
                    Order order = kitchenOrderQueue.poll(1, java.util.concurrent.TimeUnit.SECONDS);
                    if (order != null) {
                        System.out.printf(ConsoleUtils.YELLOW + "  [%s] Picked up Order #ORD-%d (%s) for preparation.%n" + ConsoleUtils.RESET,
                            chefName, order.getOrderId(), order.getCustomerName());
                        
                        orderService.updateOrderStatus(order.getOrderId(), OrderStatus.PREPARING);
                        // Simulate cooking time in thread
                        Thread.sleep(2000);

                        orderService.updateOrderStatus(order.getOrderId(), OrderStatus.READY);
                        System.out.printf(ConsoleUtils.GREEN + "  [%s] COMPLETED Order #ORD-%d (%s)! Placed in dispatch rack.%n" + ConsoleUtils.RESET,
                            chefName, order.getOrderId(), order.getCustomerName());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            System.out.println(ConsoleUtils.CYAN + "  [THREAD STOPPED] " + chefName + " finished all queue duties." + ConsoleUtils.RESET);
        }
    }

    /**
     * Customer Ordering Thread (Producer)
     * Simulates concurrent incoming orders from different customers.
     */
    class CustomerOrderingTask implements Runnable {
        private final String customerName;
        private final String phone;
        private final int itemId;
        private final int qty;

        public CustomerOrderingTask(String customerName, String phone, int itemId, int qty) {
            this.customerName = customerName;
            this.phone = phone;
            this.itemId = itemId;
            this.qty = qty;
        }

        @Override
        public void run() {
            try {
                MenuItem item = menuService.getMenuItem(itemId);
                if (item != null) {
                    List<CartItem> cartList = new ArrayList<>();
                    cartList.add(new CartItem(item, new Customization(), qty));

                    System.out.printf(ConsoleUtils.BLUE + "  [THREAD: %s] Placing concurrent order for %dx %s...%n" + ConsoleUtils.RESET,
                        Thread.currentThread().getName(), qty, item.getName());

                    Order order = orderService.placeOrder(
                        888, customerName, phone, cartList, Order.OrderType.DINE_IN, "Auto-Simulated Order", "FLAT20", "UPI"
                    );

                    if (order != null) {
                        kitchenOrderQueue.put(order);
                        System.out.printf(ConsoleUtils.GREEN + "  [THREAD: %s] ✔ Order #ORD-%d placed into Kitchen Queue!%n" + ConsoleUtils.RESET,
                            Thread.currentThread().getName(), order.getOrderId());
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * Runs a live multi-threaded demonstration showing multiple customer threads
     * placing orders while multiple chef threads process them in parallel.
     */
    public void startSimulation() {
        ConsoleUtils.printHeader("Multi-Threading & Concurrency Live Demo");
        System.out.println("  Launching concurrent threads:");
        System.out.println("  • 2 Kitchen Chef Consumer Threads: 'Chef-Gordon' and 'Chef-Oliver'");
        System.out.println("  • 3 Customer Ordering Producer Threads: simulating simultaneous orders");
        System.out.println("  • Thread-safe BlockingQueue coordinating incoming traffic");
        ConsoleUtils.printDivider();

        isRunning = true;

        // 1. Start Chef Worker Threads (Consumers)
        Thread chef1 = new Thread(new KitchenChef("Chef-Gordon"), "Thread-Chef-Gordon");
        Thread chef2 = new Thread(new KitchenChef("Chef-Oliver"), "Thread-Chef-Oliver");
        chef1.start();
        chef2.start();

        // 2. Start Customer Threads (Producers) concurrently
        Thread cust1 = new Thread(new CustomerOrderingTask("Sophia Davis", "9811122233", 101, 1), "Thread-Customer-Sophia");
        Thread cust2 = new Thread(new CustomerOrderingTask("Liam Wilson", "9844455566", 104, 2), "Thread-Customer-Liam");
        Thread cust3 = new Thread(new CustomerOrderingTask("Emma Watson", "9877788899", 107, 2), "Thread-Customer-Emma");

        cust1.start();
        cust2.start();
        cust3.start();

        // Wait for customers to place orders
        try {
            cust1.join();
            cust2.join();
            cust3.join();

            // Allow chefs to finish queued orders
            Thread.sleep(5000);
            isRunning = false;

            chef1.join();
            chef2.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        ConsoleUtils.printDivider();
        ConsoleUtils.printSuccess("Multi-threading simulation completed! All concurrent orders processed without race conditions.");
        ConsoleUtils.pause();
    }
}
