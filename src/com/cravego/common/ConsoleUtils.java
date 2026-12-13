package com.cravego.common;

import java.io.Console;
import java.util.Scanner;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Console UI Utilities & Terminal Formatting
// # ==============================================================================

public class ConsoleUtils {
    // Database Connection Specific Colors
    public static final String DB_RESET = "\u001B[0m";
    public static final String DB_GREEN = "\u001B[32m";
    public static final String DB_YELLOW = "\u001B[33m";
    public static final String DB_RED = "\u001B[31m";
    public static final String DB_CYAN = "\u001B[36m";

    // Application-wide ANSI styling (toggleable via setColorEnabled)
    private static boolean colorEnabled = true;

    public static String RESET = "\u001B[0m";
    public static String BLACK = "\u001B[30m";
    public static String RED = "\u001B[31m";
    public static String GREEN = "\u001B[32m";
    public static String YELLOW = "\u001B[33m";
    public static String BLUE = "\u001B[34m";
    public static String PURPLE = "\u001B[35m";
    public static String CYAN = "\u001B[36m";
    public static String WHITE = "\u001B[37m";
    public static String BOLD = "\u001B[1m";
    public static String UNDERLINE = "\u001B[4m";

    private static final Scanner scanner = new Scanner(System.in);

    public static boolean isColorEnabled() {
        return colorEnabled;
    }

    public static void setColorEnabled(boolean enabled) {
        colorEnabled = enabled;
        if (enabled) {
            RESET = "\u001B[0m";
            BLACK = "\u001B[30m";
            RED = "\u001B[31m";
            GREEN = "\u001B[32m";
            YELLOW = "\u001B[33m";
            BLUE = "\u001B[34m";
            PURPLE = "\u001B[35m";
            CYAN = "\u001B[36m";
            WHITE = "\u001B[37m";
            BOLD = "\u001B[1m";
            UNDERLINE = "\u001B[4m";
        } else {
            RESET = "";
            BLACK = "";
            RED = "";
            GREEN = "";
            YELLOW = "";
            BLUE = "";
            PURPLE = "";
            CYAN = "";
            WHITE = "";
            BOLD = "";
            UNDERLINE = "";
        }
    }

    public static void toggleColors() {
        setColorEnabled(!colorEnabled);
        printInfo("Terminal ANSI colors " + (colorEnabled ? "ENABLED" : "DISABLED") + ".");
    }

    public static String stripAnsi(String text) {
        if (text == null) return "";
        return text.replaceAll("\u001B\\[[0-9;]*m", "");
    }

    public static String padRight(String text, int visibleWidth) {
        String safe = text != null ? text : "";
        int visibleLen = stripAnsi(safe).length();
        if (visibleLen >= visibleWidth) {
            return safe;
        }
        return safe + " ".repeat(visibleWidth - visibleLen);
    }

    public static String truncate(String text, int maxLen) {
        if (text == null) return "";
        if (text.length() <= maxLen) return text;
        if (maxLen <= 3) return text.substring(0, maxLen);
        return text.substring(0, maxLen - 3) + "...";
    }

    public static void printBanner() {
        System.out.println(CYAN + BOLD + "+--------------------------------------------------------------------+" + RESET);
        System.out.println(CYAN + BOLD + "|                              CRAVEGO                               |" + RESET);
        System.out.println(CYAN + BOLD + "|           Smart & Quick Food Ordering System (Terminal)            |" + RESET);
        System.out.println(CYAN + BOLD + "+--------------------------------------------------------------------+" + RESET);
    }

    public static void printHeader(String title) {
        System.out.println();
        System.out.println(BOLD + CYAN + "--- [ " + title.toUpperCase() + " ] " + "-".repeat(Math.max(2, 60 - title.length())) + RESET);
    }

    public static void printSuccess(String message) {
        System.out.println(GREEN + " [SUCCESS] " + message + RESET);
    }

    public static void printError(String message) {
        System.out.println(RED + " [ERROR] " + message + RESET);
    }

    public static void printWarning(String message) {
        System.out.println(YELLOW + " [WARNING] " + message + RESET);
    }

    public static void printInfo(String message) {
        System.out.println(CYAN + " [INFO] " + message + RESET);
    }

    public static void printDivider() {
        System.out.println("---------------------------------------------------------------------------");
    }

    public static void pause() {
        System.out.print("\nPress Enter to continue...");
        if (scanner.hasNextLine()) {
            scanner.nextLine();
        }
    }

    public static String readString(String prompt) {
        System.out.print(prompt + ": ");
        if (!scanner.hasNextLine()) return "";
        return scanner.nextLine().trim();
    }

    public static String readNonEmptyString(String prompt, int minLength) {
        while (true) {
            String value = readString(prompt);
            if (value.length() >= minLength) {
                return value;
            }
            printError("Input must be at least " + minLength + " characters long.");
        }
    }

    public static String readPassword(String prompt) {
        Console console = System.console();
        if (console != null) {
            char[] chars = console.readPassword("%s: ", prompt);
            return chars != null ? new String(chars) : "";
        }
        // Fallback when running inside an IDE or piped stdin without a system console
        return readString(prompt);
    }

    public static String readPhone(String prompt) {
        while (true) {
            String raw = readString(prompt).replaceAll("[\\s-]", "");
            if (raw.startsWith("+91") && raw.length() == 13) {
                raw = raw.substring(3);
            }
            if (raw.matches("^\\d{10}$")) {
                return raw;
            }
            printError("Please enter a valid 10-digit phone number.");
        }
    }

    public static String maskPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return "N/A";
        }
        String digits = phone.trim();
        if (digits.length() <= 4) {
            return "****";
        }
        return "*".repeat(digits.length() - 4) + digits.substring(digits.length() - 4);
    }

    public static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt + " (" + min + "-" + max + "): ");
            if (!scanner.hasNextLine()) return min;
            String input = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    return value;
                }
                printError("Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                printError("Invalid input. Please enter a valid integer.");
            }
        }
    }

    public static double readDouble(String prompt, double min, double max) {
        while (true) {
            System.out.print(prompt + ": ");
            if (!scanner.hasNextLine()) return min;
            String input = scanner.nextLine().trim();
            try {
                double value = Double.parseDouble(input);
                if (value >= min && value <= max) {
                    return value;
                }
                printError("Please enter a value between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                printError("Invalid input. Please enter a valid number.");
            }
        }
    }

    public static boolean readYesNo(String prompt) {
        while (true) {
            System.out.print(prompt + " (y/n): ");
            if (!scanner.hasNextLine()) return false;
            String input = scanner.nextLine().trim().toLowerCase();
            if (input.equals("y") || input.equals("yes")) return true;
            if (input.equals("n") || input.equals("no")) return false;
            printError("Please enter 'y' for yes or 'n' for no.");
        }
    }

    public static boolean hasPendingInput() {
        try {
            return System.in.available() > 0;
        } catch (Exception e) {
            return false;
        }
    }

    public static void drainLineIfAvailable() {
        try {
            if (System.in.available() > 0 && scanner.hasNextLine()) {
                scanner.nextLine();
            }
        } catch (Exception ignored) {}
    }
}
