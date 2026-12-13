# CraveGo – Smart & Quick Food Ordering System
**Terminal-Based Java Console Application**

---

## 1. Project Overview & Problem Statement

### Problem Statement
Traditional food ordering systems often involve long waiting times, manual order management, error-prone billing, and severe difficulties in tracking orders and maintaining real-time food inventory. During peak hours, restaurants face congestion and order mishandling because multiple incoming customer orders are handled without systematic queue concurrency and synchronization.

### Project Objective
The aim of **CraveGo** is to develop a robust, modular Java-based smart food ordering system that:
- Enables guests to browse menus without logging in (category, Veg/Non-Veg filter, price sorting, keyword search) and sign in only at checkout, while registered customers can customize meals, manage favorites, reorder, rate delivered orders, export `.txt` receipts, and track live order progress.
- Secures user accounts with **PBKDF2-HMAC-SHA256** salted password hashing, masked terminal password input, login rate limiting, and masked phone numbers in public order tracking.
- Empowers administrators to manage food items, monitor multi-order queues concurrently, update live order statuses, and manage inventory levels with automated low-stock warnings.
- Operates in a terminal-based command-line interface (CLI) with clean table layouts, intuitive navigation, and ANSI terminal formatting.
- Eliminates Maven dependencies, employing a clean plain-Java architecture that compiles with standard `javac` and links to SQL databases via external `.jar` JDBC connectors.

---

## 2. System Interface Specifications

### A. Software Interface Specifications
| Component | Requirement Specification |
| :--- | :--- |
| **Operating System** | Cross-platform: macOS (11+), Windows (10/11), Linux (Ubuntu, Debian, Fedora, Arch) |
| **Java Platform** | Standard Edition (Java SE) Development Kit (JDK) 8 or higher (tested on OpenJDK 17, 21, and 26) |
| **Terminal / Console** | ANSI-compliant Terminal (macOS Terminal, iTerm2, Windows Terminal, PowerShell 7+, Linux Bash/Zsh) with UTF-8 character support |
| **Database Management System (DBMS)** | MySQL Server 8.0+ or MariaDB 10.5+ (Relational SQL Database) |
| **Database Connector** | `mysql-connector-j-8.x.x.jar` (placed in `lib/` directory) |
| **Build & Tooling** | Native Java tools (`javac`, `java`) — **Zero Maven / Zero Gradle dependencies** |
| **Data Persistence Mode** | Dual-mode: Automatic MySQL connection via `.jar` with automatic fallback to high-speed in-memory & file storage |

### B. Hardware Interface Specifications
| Component | Minimum Specification | Recommended Specification |
| :--- | :--- | :--- |
| **Processor (CPU)** | 1.0 GHz Dual-Core x86_64 or ARM64 | 2.0 GHz Quad-Core Intel / AMD / Apple Silicon (M-series) |
| **System Memory (RAM)** | 512 MB available RAM | 2 GB or more available RAM |
| **Secondary Storage** | 50 MB free disk space | 200 MB free disk space (includes log history & database records) |
| **Display Device** | 80 columns × 24 rows character terminal display | 100+ columns × 30+ rows terminal resolution |
| **Input Devices** | Standard QWERTY Keyboard | Standard QWERTY Keyboard |
| **Network Interface** | Local Loopback interface (`localhost` / `127.0.0.1` for local SQL socket) | 100 Mbps Ethernet / Wi-Fi for remote SQL connectivity (optional) |

---

## 3. Team Member Division & Responsibilities

The project is architected and clearly annotated across all documentation and Java source code for **three team members**:

### 🛡️ Member 1: Core Architecture, Database Layer, and Admin & Inventory Management
*Code annotations: `// # Member 1: ...`*
1. **Database Layer**:
   - `schema.sql`: Relational database schema with 6 relational tables and constraints.
   - `DatabaseConnection.java`: Dynamic JDBC driver loader supporting external `.jar` files and fallback storage.
   - `DatabaseInitializer.java`: Database seeding and mock data loader.
   - `db_setup_guide.md`: Comprehensive step-by-step SQL & JDBC driver documentation.
2. **Administration & Inventory**:
   - `InventoryItem.java` & `InventoryService.java`: Stock quantity tracking, re-stocking, and low-stock alerts.
   - `AdminService.java`: Administrative controls (item additions/edits, sales reports, queue monitoring).
   - `AdminUI.java`: Terminal menus for restaurant administrators.

### 🍔 Member 2: Menu System, Meal Customization & Customer Cart Management
*Code annotations: `// # Member 2: ...`*
1. **Catalog & Models**:
   - `Category.java`: Category entities (Burgers, Pizzas, Beverages, Desserts, etc.).
   - `MenuItem.java`: Food item attributes (ID, name, description, price, veg/non-veg flag, availability).
   - `Customization.java`: Add-ons (extra cheese, bacon, dips), spice levels, portion sizes, special notes.
   - `CartItem.java`: Aggregated cart entry with customized pricing and quantities.
2. **Menu & Cart Services**:
   - `MenuService.java`: Search, category filtering, veg/non-veg filtering, item lookup.
   - `CartService.java`: Real-time cart calculations, item additions, quantity updates, and cart clearance.
   - `CustomerUI.java` (Menu browsing & customization flows).

### 🧾 Member 3: Order Processing, Multi-Order Concurrency, Billing & Status Tracking
*Code annotations: `// # Member 3: ...`*
1. **Order Processing & Concurrency**:
   - `Order.java` & `OrderItem.java`: Comprehensive order entities with timestamps and unique IDs.
   - `OrderStatus.java`: Order state machine (`PLACED` ➔ `PREPARING` ➔ `READY` ➔ `OUT_FOR_DELIVERY` ➔ `DELIVERED` / `CANCELLED`).
   - `OrderService.java`: Thread-safe multi-order processing queue with simulated concurrent kitchen preparation.
   - `MultiOrderSimulation.java`: Producer-Consumer multithreading worker threads engine.
2. **Billing & Tracking**:
   - `Bill.java` & `BillingService.java`: Itemized receipt generator with subtotal, GST (5%), discount promo codes, and payment methods.
   - `OrderTracker.java` & `OrderTrackingUI.java`: Live order status visual tracker with animated stage progress bar.
   - `CraveGoApp.java`: Main terminal console application entry point.

---

## 4. Directory Structure

```text
CraveGo/
├── README.md                      # System documentation & interface specifications
├── db_setup_guide.md              # Step-by-step guide to connect MySQL using .jar
├── schema.sql                     # Full relational database script
├── compile.sh                     # Bash compilation script (macOS/Linux)
├── run.sh                         # Bash execution script (macOS/Linux)
├── compile.bat                    # Windows batch compilation script
├── run.bat                        # Windows batch execution script
├── lib/                           # Put mysql-connector-j-*.jar here when ready
├── bin/                           # Compiled Java .class files
└── src/
    └── com/
        └── cravego/
            ├── CraveGoApp.java              # Main Application Entry Point
            ├── common/
            │   ├── ConsoleUtils.java        # Terminal UI formatting, colors & tables
            │   └── Constants.java           # System configurations & promo codes
            ├── db/                          # [Member 1]
            │   ├── DatabaseConnection.java  # JDBC .jar connector & fallback storage
            │   └── DatabaseInitializer.java # Data seeder
            ├── models/                      # [Member 1, 2, 3]
            │   ├── User.java                # [Member 1] User model (Admin/Customer)
            │   ├── InventoryItem.java       # [Member 1] Inventory stock entity
            │   ├── Category.java            # [Member 2] Category entity
            │   ├── MenuItem.java            # [Member 2] Food item entity
            │   ├── Customization.java       # [Member 2] Add-on & spice customization
            │   ├── CartItem.java            # [Member 2] Cart item entity
            │   ├── Order.java               # [Member 3] Order entity
            │   ├── OrderItem.java           # [Member 3] Order line item entity
            │   ├── OrderStatus.java         # [Member 3] Lifecycle status enum
            │   └── Bill.java                # [Member 3] Bill & receipt entity
            ├── services/
            │   ├── InventoryService.java    # [Member 1] Inventory control service
            │   ├── AdminService.java        # [Member 1] Admin operations
            │   ├── MenuService.java         # [Member 2] Catalog & search service
            │   ├── CartService.java         # [Member 2] Cart management service
            │   ├── OrderService.java        # [Member 3] Multi-order concurrency & queue
            │   ├── MultiOrderSimulation.java# [Member 3] Worker Threads & Producer-Consumer Engine
            │   └── BillingService.java      # [Member 3] Receipt & tax calculator
            └── ui/
                ├── AdminUI.java             # [Member 1] Admin terminal screens
                ├── CustomerUI.java          # [Member 2 & 3] Customer terminal screens
                └── OrderTrackingUI.java     # [Member 3] Live status progress screens
```

---

## 5. How to Compile & Run (Without Maven)

### On Windows (Command Prompt / PowerShell):
**Method A: Using provided batch scripts (Easiest)**
- Double-click `compile.bat` to compile.
- Double-click `run.bat` to run the application.

**Method B: Via Command Prompt / PowerShell manually**
```cmd
rem 1. Compile all Java sources into bin/
javac -d bin -cp "src;lib/*" src/com/cravego/*.java src/com/cravego/common/*.java src/com/cravego/db/*.java src/com/cravego/models/*.java src/com/cravego/services/*.java src/com/cravego/ui/*.java

rem 2. Run with semicolon classpath
java -cp "bin;lib/*" com.cravego.CraveGoApp
```

### On macOS / Linux:
```bash
# 1. Compile
./compile.sh

# 2. Run
./run.sh
```

---

## 6. Default Login Credentials
- **Administrator**: Username: `admin` | Password: `admin123`
- **Customer**: Fast guest login or username: `customer1` | Password: `pass123`

---

## 7. Multi-Threading & Concurrency Architecture

CraveGo incorporates comprehensive multithreading to manage high-volume simultaneous customer orders and kitchen workflows:
1. **Producer-Consumer Design Pattern**:
   - **Customer Producer Threads**: Simulated or actual customer threads generating concurrent orders simultaneously.
   - **Kitchen Chef Consumer Threads (`Runnable`)**: Parallel background chef worker threads (`Chef-Gordon`, `Chef-Oliver`) that pick up pending orders from a thread-safe `BlockingQueue` and prepare them in parallel.
2. **Asynchronous Order Lifecycle Progression (`ScheduledExecutorService`)**:
   - Orders automatically transition through stages (`PLACED` ➔ `PREPARING` ➔ `READY` ➔ `DELIVERED`) on background daemon threads without blocking user interaction in the terminal.
3. **Thread Safety & Race Condition Prevention**:
   - `AtomicInteger` for unique thread-safe Order ID and Bill ID generation across threads.
   - `ConcurrentHashMap` for lock-free order storage and lookup.
   - Synchronized stock deduction (`synchronized boolean checkAndDeductStock(...)`) to guarantee that two simultaneous orders for the last item cannot cause a negative inventory race condition.
4. **Background Queue Engine (`MultiOrderSimulation.java`):**
   - Producer-Consumer kitchen simulation class with active chef threads (`Chef-Gordon`, `Chef-Oliver`) and concurrent customer order producers.
