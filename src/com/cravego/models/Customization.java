package com.cravego.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Meal Customization Model
// # ==============================================================================

public class Customization implements Serializable {
    private static final long serialVersionUID = 1L;
    public enum SpiceLevel {
        MILD, MEDIUM, SPICY, EXTRA_HOT
    }

    public enum PortionSize {
        REGULAR(1.0, 0.0),
        LARGE(1.3, 40.0),
        FAMILY(1.8, 90.0);

        private final double multiplier;
        private final double additionalCost;

        PortionSize(double multiplier, double additionalCost) {
            this.multiplier = multiplier;
            this.additionalCost = additionalCost;
        }

        public double getMultiplier() {
            return multiplier;
        }

        public double getAdditionalCost() {
            return additionalCost;
        }
    }

    public static class AddOn implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String name;
        private final double price;

        public AddOn(String name, double price) {
            this.name = name;
            this.price = price;
        }

        public String getName() {
            return name;
        }

        public double getPrice() {
            return price;
        }

        @Override
        public String toString() {
            return name + " (+₹" + String.format("%.2f", price) + ")";
        }
    }

    private SpiceLevel spiceLevel;
    private PortionSize portionSize;
    private final List<AddOn> addOns;
    private String specialInstructions;

    public Customization() {
        this.spiceLevel = SpiceLevel.MEDIUM;
        this.portionSize = PortionSize.REGULAR;
        this.addOns = new ArrayList<>();
        this.specialInstructions = "";
    }

    public SpiceLevel getSpiceLevel() {
        return spiceLevel;
    }

    public void setSpiceLevel(SpiceLevel spiceLevel) {
        this.spiceLevel = spiceLevel;
    }

    public PortionSize getPortionSize() {
        return portionSize;
    }

    public void setPortionSize(PortionSize portionSize) {
        this.portionSize = portionSize;
    }

    public List<AddOn> getAddOns() {
        return addOns;
    }

    public void addAddOn(AddOn addOn) {
        if (addOn != null) {
            this.addOns.add(addOn);
        }
    }

    public String getSpecialInstructions() {
        return specialInstructions;
    }

    public void setSpecialInstructions(String specialInstructions) {
        this.specialInstructions = specialInstructions;
    }

    public double getCustomizationCost() {
        double cost = portionSize.getAdditionalCost();
        for (AddOn a : addOns) {
            cost += a.getPrice();
        }
        return cost;
    }

    public String getSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("Size: ").append(portionSize.name());
        sb.append(" | Spice: ").append(spiceLevel.name());
        if (!addOns.isEmpty()) {
            sb.append(" | Add-ons: [");
            for (int i = 0; i < addOns.size(); i++) {
                sb.append(addOns.get(i).getName());
                if (i < addOns.size() - 1) sb.append(", ");
            }
            sb.append("]");
        }
        if (specialInstructions != null && !specialInstructions.trim().isEmpty()) {
            sb.append(" | Note: \"").append(specialInstructions.trim()).append("\"");
        }
        return sb.toString();
    }
}
