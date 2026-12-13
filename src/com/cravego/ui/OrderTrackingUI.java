package com.cravego.ui;

import com.cravego.common.ConsoleUtils;
import com.cravego.models.Order;
import com.cravego.models.OrderItem;
import com.cravego.models.OrderRating;
import com.cravego.models.OrderStatus;
import com.cravego.services.OrderService;
import com.cravego.services.RatingService;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Live Order Tracking UI
// # ==============================================================================

public class OrderTrackingUI {
    private final OrderService orderService;
    private final RatingService ratingService;

    public OrderTrackingUI(OrderService orderService, RatingService ratingService) {
        this.orderService = orderService;
        this.ratingService = ratingService;
    }

    public void trackOrderPrompt() {
        trackOrderPrompt(0, false);
    }

    public void trackOrderPrompt(int viewerUserId, boolean isAdmin) {
        ConsoleUtils.printHeader("Track Order Status");
        int orderId = ConsoleUtils.readInt("Enter your Order ID (e.g. 5001)", 1000, 99999);
        Order order = orderService.getOrder(orderId);
        if (order == null) {
            ConsoleUtils.printError("Order #ORD-" + orderId + " not found!");
            ConsoleUtils.pause();
            return;
        }
        boolean showSensitive = isAdmin || (viewerUserId > 0 && order.getUserId() == viewerUserId);
        renderTrackingView(orderId, showSensitive);
    }

    public void renderTrackingView(int orderId) {
        renderTrackingView(orderId, false);
    }

    public void renderTrackingView(int orderId, boolean showSensitiveDetails) {
        Order order = orderService.getOrder(orderId);
        if (order == null) {
            ConsoleUtils.printError("Order #ORD-" + orderId + " not found!");
            ConsoleUtils.pause();
            return;
        }

        printOrderSnapshot(order, showSensitiveDetails);

        OrderStatus status = order.getStatus();
        if (status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED) {
            if (ConsoleUtils.readYesNo("Watch live auto-refreshing status updates?")) {
                watchLiveUpdates(order, showSensitiveDetails);
                return;
            }
        }
        ConsoleUtils.pause();
    }

    private void watchLiveUpdates(Order order, boolean showSensitiveDetails) {
        System.out.println(ConsoleUtils.CYAN + "  [LIVE WATCH] Refreshing every 2s (press Enter to stop watching)..." + ConsoleUtils.RESET);
        OrderStatus lastSeen = order.getStatus();
        for (int cycle = 0; cycle < 30; cycle++) {
            if (ConsoleUtils.hasPendingInput()) {
                ConsoleUtils.drainLineIfAvailable();
                break;
            }
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            OrderStatus current = order.getStatus();
            if (current != lastSeen) {
                lastSeen = current;
                printOrderSnapshot(order, showSensitiveDetails);
            }
            if (current == OrderStatus.DELIVERED || current == OrderStatus.CANCELLED) {
                ConsoleUtils.printSuccess("Order #ORD-" + order.getOrderId() + " reached final state: " + current.getDisplayTitle());
                break;
            }
        }
        ConsoleUtils.pause();
    }

    private void printOrderSnapshot(Order order, boolean showSensitiveDetails) {
        ConsoleUtils.printHeader("Live Tracking – Order #ORD-" + order.getOrderId());
        String phoneDisplay = showSensitiveDetails
                ? order.getCustomerPhone()
                : ConsoleUtils.maskPhone(order.getCustomerPhone());
        System.out.println("  Customer: " + order.getCustomerName() + " | Phone: " + phoneDisplay);
        System.out.println("  Ordered at: " + order.getFormattedTimestamp() + " | Type: " + order.getOrderType());
        if (order.getSpecialInstructions() != null && !order.getSpecialInstructions().isEmpty()) {
            String notes = order.getSpecialInstructions();
            if (!showSensitiveDetails && notes.startsWith("Delivery Address:")) {
                notes = "Delivery Address: [Hidden for privacy]";
            }
            System.out.println("  Instructions: \"" + notes + "\"");
        }
        ConsoleUtils.printDivider();

        renderProgressBar(order.getStatus(), order.getOrderType());

        System.out.println();
        System.out.println(ConsoleUtils.BOLD + "  Current Status : " + ConsoleUtils.RESET +
                ConsoleUtils.CYAN + order.getStatus().getDisplayTitle() + ConsoleUtils.RESET);
        System.out.println("  Details        : " + order.getStatus().getDescription());
        ConsoleUtils.printDivider();

        System.out.println("  Ordered Items:");
        for (OrderItem item : order.getItems()) {
            System.out.printf("   • %dx %-28s (₹%.2f)%n", item.getQuantity(), item.getItemName(), item.getSubtotal());
            if (item.getCustomizationDetails() != null && !item.getCustomizationDetails().isEmpty()) {
                System.out.printf("     %s↳ %s%s%n", ConsoleUtils.WHITE, item.getCustomizationDetails(), ConsoleUtils.RESET);
            }
        }
        ConsoleUtils.printDivider();
        if (order.getBill() != null) {
            System.out.printf("  Total Paid: ₹%.2f via %s%n", order.getBill().getFinalTotal(), order.getBill().getPaymentMethod());
        }
        if (ratingService != null) {
            OrderRating rating = ratingService.getRatingForOrder(order.getOrderId());
            if (rating != null) {
                System.out.println("  Your Rating: " + "★".repeat(rating.getStars()) + "☆".repeat(5 - rating.getStars())
                        + (rating.getComment().isEmpty() ? "" : " - \"" + rating.getComment() + "\""));
            }
        }
        ConsoleUtils.printDivider();
    }

    private void renderProgressBar(OrderStatus status, Order.OrderType type) {
        if (status == OrderStatus.CANCELLED) {
            System.out.println(ConsoleUtils.RED + ConsoleUtils.BOLD +
                    "  [ ✘ ORDER CANCELLED ]" + ConsoleUtils.RESET);
            return;
        }

        int step = 1;
        switch (status) {
            case PLACED: step = 1; break;
            case PREPARING: step = 2; break;
            case READY: step = 3; break;
            case OUT_FOR_DELIVERY: step = 4; break;
            case DELIVERED: step = 5; break;
            default: break;
        }

        String finalStepName = (type == Order.OrderType.DELIVERY) ? "DELIVERED" : "PICKED UP";
        String s1 = step >= 1 ? ConsoleUtils.GREEN + "● PLACED" + ConsoleUtils.RESET : "○ PLACED";
        String s2 = step >= 2 ? ConsoleUtils.GREEN + "● PREPARING" + ConsoleUtils.RESET : "○ PREPARING";
        String s3 = step >= 3 ? ConsoleUtils.GREEN + "● READY" + ConsoleUtils.RESET : "○ READY";
        String s4 = step >= 4 ? ConsoleUtils.GREEN + "● DISPATCHED" + ConsoleUtils.RESET : "○ DISPATCHED";
        String s5 = step >= 5 ? ConsoleUtils.GREEN + "● " + finalStepName + ConsoleUtils.RESET : "○ " + finalStepName;

        System.out.println("  " + s1 + " ──► " + s2 + " ──► " + s3 + " ──► " + s4 + " ──► " + s5);
    }
}
