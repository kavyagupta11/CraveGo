package com.cravego.services;

import com.cravego.common.ConsoleUtils;
import com.cravego.common.Constants;
import com.cravego.models.Bill;
import com.cravego.models.Order;
import com.cravego.models.OrderItem;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.concurrent.atomic.AtomicInteger;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Billing, Invoice Generation & Receipt Export Service
// # ==============================================================================

public class BillingService {
    private static final AtomicInteger billIdGenerator = new AtomicInteger(1001);
    private final CouponService couponService;

    public BillingService() {
        this(new CouponService());
    }

    public BillingService(CouponService couponService) {
        this.couponService = couponService;
    }

    public CouponService getCouponService() {
        return couponService;
    }

    public Bill generateBill(int orderId, double subtotal, Order.OrderType orderType, String couponCode, String paymentMethod) {
        return generateBill(orderId, subtotal, orderType, couponCode, paymentMethod, 0);
    }

    public Bill generateBill(int orderId, double subtotal, Order.OrderType orderType,
                             String couponCode, String paymentMethod, int userId) {
        double packagingFee = (orderType == Order.OrderType.TAKEAWAY || orderType == Order.OrderType.DELIVERY)
                ? Constants.PACKAGING_FEE : 0.0;
        double deliveryFee = (orderType == Order.OrderType.DELIVERY) ? Constants.DELIVERY_FEE : 0.0;

        CouponService.CouponValidationResult couponResult =
                couponService.validateAndCalculate(couponCode, subtotal, userId);

        double discount = couponResult.isValid() ? couponResult.getDiscountAmount() : 0.0;
        String appliedCode = couponResult.isValid() ? couponResult.getNormalizedCode() : "NONE";

        double discountedSubtotal = Math.max(0.0, subtotal - discount);
        double taxableAmount = discountedSubtotal + packagingFee + deliveryFee;
        double taxAmount = taxableAmount * Constants.GST_RATE;
        double finalTotal = taxableAmount + taxAmount;

        int billId = billIdGenerator.getAndIncrement();
        return new Bill(billId, orderId, subtotal, packagingFee, deliveryFee,
                discount, appliedCode, taxAmount, finalTotal, paymentMethod, true);
    }

    public double calculateDiscount(double subtotal, String couponCode) {
        return couponService.validateAndCalculate(couponCode, subtotal, 0).getDiscountAmount();
    }

    public String formatReceiptText(Order order) {
        Bill bill = order.getBill();
        if (bill == null) return "";

        StringBuilder sb = new StringBuilder();
        sb.append("  ****************************************************************\n");
        sb.append("                       CRAVEGO FOODS PVT LTD                      \n");
        sb.append("               Smart & Quick Food Ordering System                \n");
        sb.append("                     GSTIN: 29AAAAA0000A1Z5                      \n");
        sb.append("  ****************************************************************\n");
        sb.append(String.format("  Receipt No : #INV-%d           Date: %s%n", bill.getBillId(), order.getFormattedTimestamp()));
        sb.append(String.format("  Order ID   : #ORD-%d           Type: %s%n", order.getOrderId(), order.getOrderType()));
        sb.append(String.format("  Customer   : %-22s Phone: %s%n", order.getCustomerName(), ConsoleUtils.maskPhone(order.getCustomerPhone())));
        sb.append("  ----------------------------------------------------------------\n");
        sb.append(String.format("  %-32s | %-4s | %-9s | %-9s%n", "Item Name & Customization", "Qty", "Price", "Total"));
        sb.append("  ----------------------------------------------------------------\n");

        for (OrderItem item : order.getItems()) {
            sb.append(String.format("  %-32s | %-4d | ₹%-8.2f | ₹%-8.2f%n",
                    ConsoleUtils.truncate(item.getItemName(), 32),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getSubtotal()));
            if (item.getCustomizationDetails() != null && !item.getCustomizationDetails().isEmpty()) {
                sb.append(String.format("    └─ %s%n", item.getCustomizationDetails()));
            }
        }

        sb.append("  ----------------------------------------------------------------\n");
        sb.append(String.format("  Subtotal                                         : ₹%.2f%n", bill.getSubtotal()));
        if (bill.getDiscountAmount() > 0) {
            sb.append(String.format("  Discount (%-10s)                            : -₹%.2f%n",
                    bill.getAppliedCoupon(), bill.getDiscountAmount()));
        }
        if (bill.getPackagingFee() > 0) {
            sb.append(String.format("  Packaging & Hygiene Charge                       : ₹%.2f%n", bill.getPackagingFee()));
        }
        if (bill.getDeliveryFee() > 0) {
            sb.append(String.format("  Delivery & Handling Fee                          : ₹%.2f%n", bill.getDeliveryFee()));
        }
        sb.append(String.format("  GST (5.00%%)                                      : ₹%.2f%n", bill.getTaxAmount()));
        sb.append("  ----------------------------------------------------------------\n");
        sb.append(String.format("  FINAL TOTAL PAYABLE                              : ₹%.2f%n", bill.getFinalTotal()));
        sb.append(String.format("  Payment Mode: %-15s Status: PAID%n", bill.getPaymentMethod()));
        sb.append("  ****************************************************************\n");
        sb.append("            Thank you for ordering with CraveGo! Enjoy!           \n");
        sb.append("  ****************************************************************\n");
        return sb.toString();
    }

    public void printThermalReceipt(Order order) {
        if (order == null || order.getBill() == null) {
            ConsoleUtils.printError("No bill found for Order.");
            return;
        }
        System.out.println();
        System.out.print(formatReceiptText(order));
    }

    public String saveReceiptToFile(Order order) {
        if (order == null || order.getBill() == null) {
            return null;
        }
        File dir = new File(Constants.RECEIPTS_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File outFile = new File(dir, "INV-" + order.getBill().getBillId() + "_ORD-" + order.getOrderId() + ".txt");
        try (PrintWriter writer = new PrintWriter(new FileWriter(outFile))) {
            writer.print(formatReceiptText(order));
            return outFile.getPath();
        } catch (IOException e) {
            return null;
        }
    }
}
