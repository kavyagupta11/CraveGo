# Database Setup Guide (Step-by-Step with .jar Driver)
<!-- # Member 1: Database Setup, JDBC Configuration & SQL Guide -->

This project is built using pure Java without Maven. By default, CraveGo includes an intelligent in-memory/file storage engine, so the terminal app works **immediately out-of-the-box** even before you connect to MySQL.

When you are ready to connect to a real MySQL database, follow the step-by-step instructions below.

---

## Step 1: Download the MySQL Connector/J `.jar` File

1. Visit the official MySQL download page:
   [https://dev.mysql.com/downloads/connector/j/](https://dev.mysql.com/downloads/connector/j/)
   or download directly from Maven Central:
   [https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar](https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar)
2. Save the `.jar` file directly into the `lib/` directory of this project:
   ```bash
   # Download directly via curl into the lib folder:
   curl -L -o lib/mysql-connector-j.jar https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar
   ```

---

## Step 2: Set Up MySQL Server & Execute Schema

1. Open your terminal or MySQL Workbench.
2. Log into MySQL:
   ```bash
   mysql -u root -p
   ```
3. Run the provided schema script:
   ```sql
   source /path/to/CraveGo/schema.sql;
   ```
   Or from your command line:
   ```bash
   mysql -u root -p < schema.sql
   ```
   This creates the `cravego_db` database and populates it with sample tables and starter food items.

---

## Step 3: Configure Database Credentials in CraveGo

Create a `db.properties` file in the project root (you can copy `db.properties.example`) or pass environment variables:
- `CRAVEGO_DB_URL`
- `CRAVEGO_DB_USER`
- `CRAVEGO_DB_PASS`

Example `db.properties`:
```properties
db.url=jdbc:mysql://127.0.0.1:3306/cravego_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.user=root
db.password=your_mysql_password
```

Default fallback values are defined in `src/com/cravego/common/Constants.java` if neither `db.properties` nor environment variables are set. Note that `schema.sql` and `DatabaseInitializer` store all user passwords using **PBKDF2-HMAC-SHA256** salted hashes and automatically upgrade existing `cravego_db` tables on startup.

---

## Step 4: Compile and Run with the `.jar` in Classpath

Because this project does not use Maven, you include the `.jar` using the `-cp` (classpath) argument:

### On macOS / Linux:
```bash
# 1. Compile all Java source files into bin/
javac -d bin -sourcepath src src/com/cravego/CraveGoApp.java

# 2. Run with the lib/ JAR included in the classpath
java -cp "bin:lib/*" com.cravego.CraveGoApp
```

### On Windows (Command Prompt / PowerShell):
```cmd
rem 1. Compile
javac -d bin -sourcepath src src/com/cravego/CraveGoApp.java

rem 2. Run with the semicolon classpath separator
java -cp "bin;lib/*" com.cravego.CraveGoApp
```

---

## Fallback Mode (No .jar Required)
If `mysql-connector-j.jar` is not present in `lib/`, CraveGo's `DatabaseConnection.java` automatically detects this and gracefully activates **In-Memory & File Storage Mode**, allowing you to test all features (Ordering, Customization, Multi-Order Concurrency, Billing, and Admin Inventory) seamlessly!
