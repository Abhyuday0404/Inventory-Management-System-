package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;

/**
 * Manages the database connection details and provides access to the
 * single, shared Connection instance for the application.
 * Also handles the initial creation of the database schema if needed.
 */
public class DatabaseConnection {

    // Static fields to hold the database connection details
    private static String dbHost;
    private static String dbName;
    private static String dbUser;
    private static String dbPassword;
    private static String dbFullUrl;
    private static Connection connection = null;

    // Character set and collation constants for consistency
    private static final String CHARSET = "utf8mb4";
    private static final String COLLATE = "utf8mb4_unicode_ci";
    private static final String ENGINE_OPTIONS = " ENGINE=InnoDB DEFAULT CHARSET=" + CHARSET + " COLLATE=" + COLLATE;
    private static final String VARCHAR_OPTIONS = " CHARACTER SET " + CHARSET + " COLLATE " + COLLATE;

    /** Sets the database credentials obtained from the user. */
    public static void setCredentials(String host, String name, String user, String password) {
        dbHost = host;
        dbName = name;
        dbUser = user;
        dbPassword = password;
        dbFullUrl = "jdbc:mysql://" + dbHost + "/" + dbName + "?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC&useUnicode=true&characterEncoding=UTF-8"; // Ensure UTF-8 in connection string
        System.out.println("Database credentials stored. Target URL: " + dbFullUrl);
    }

    /** Sets the established database connection instance. */
    public static synchronized void setConnection(Connection conn) {
        if (connection != null) {
            try { if (!connection.isClosed()) { connection.close(); } }
            catch (SQLException e) { System.err.println("Warning: Could not close previous DB connection: " + e.getMessage()); }
        }
        connection = conn;
        System.out.println(connection != null ? "Database connection instance successfully set." : "Warning: Attempted to set a null database connection instance.");
    }

    /** Retrieves the shared database connection instance. */
    public static synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            System.out.println("Connection is null or closed. Attempting to establish/re-establish...");
            if (dbFullUrl == null || dbUser == null || dbPassword == null) {
                throw new SQLException("Database credentials not set. Cannot establish connection.");
            }
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                System.out.println("Connecting using URL: " + dbFullUrl);
                // Ensure connection properties support UTF-8
                java.util.Properties connProps = new java.util.Properties();
                connProps.put("user", dbUser);
                connProps.put("password", dbPassword);
                connProps.put("useUnicode", "true");
                connProps.put("characterEncoding", "UTF-8");
                connection = DriverManager.getConnection(dbFullUrl, connProps);
                System.out.println("Connection established successfully.");
            } catch (ClassNotFoundException e) {
                System.err.println("FATAL: MySQL JDBC Driver not found!"); throw new SQLException("MySQL JDBC Driver not found.", e);
            } catch (SQLException e) {
                System.err.println("FATAL: Failed to establish database connection!"); System.err.println("URL: " + dbFullUrl + ", User: " + dbUser);
                System.err.println("Error: " + e.getMessage() + " | SQLState: " + e.getSQLState() + ", Error Code: " + e.getErrorCode()); throw e;
            }
        } else {
            try { // Validate existing connection
                if (!connection.isValid(2)) {
                     System.out.println("Existing connection is invalid. Reconnecting...");
                     try { connection.close(); } catch (SQLException ignored) {}
                     connection = null; return getConnection();
                 }
             } catch (SQLException e) {
                 System.err.println("Error validating connection: " + e.getMessage() + ". Reconnecting...");
                 try { connection.close(); } catch (SQLException ignored) {}
                 connection = null; return getConnection();
             }
        }
        return connection;
    }

    /** Initializes the database schema (tables, default data). */
    public static synchronized void initializeDatabaseSchema() throws SQLException {
        if (connection == null || connection.isClosed()) {
            throw new SQLException("Database connection is not established. Cannot initialize schema.");
        }
        System.out.println("Starting database schema initialization...");
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("SET FOREIGN_KEY_CHECKS=0;");
            dropExistingTables(stmt);
            createTables(stmt);
            insertSampleCategories(stmt);
            insertSampleProducts(stmt);
            createDefaultUsersAndAdmin(stmt);
            stmt.execute("SET FOREIGN_KEY_CHECKS=1;");
            System.out.println("Database schema initialization completed successfully!");
        } catch (SQLException e) {
            System.err.println("ERROR during database schema initialization: " + e.getMessage());
            try (Statement stmt = connection.createStatement()) { stmt.execute("SET FOREIGN_KEY_CHECKS=1;"); }
            catch (SQLException fkEx) { System.err.println("Failed to re-enable FK checks after error: " + fkEx.getMessage()); }
            throw e;
        }
    }

    private static void dropExistingTables(Statement stmt) throws SQLException {
        System.out.println("  Dropping tables...");
        stmt.execute("DROP TABLE IF EXISTS PurchaseHistory"); stmt.execute("DROP TABLE IF EXISTS Payments");
        stmt.execute("DROP TABLE IF EXISTS OrderDetails"); stmt.execute("DROP TABLE IF EXISTS Orders");
        stmt.execute("DROP TABLE IF EXISTS Cart"); stmt.execute("DROP TABLE IF EXISTS Feedback");
        stmt.execute("DROP TABLE IF EXISTS Admins"); stmt.execute("DROP TABLE IF EXISTS Products");
        stmt.execute("DROP TABLE IF EXISTS Categories"); stmt.execute("DROP TABLE IF EXISTS Users");
        System.out.println("  Finished dropping tables.");
    }

    private static void createTables(Statement stmt) throws SQLException {
        System.out.println("  Creating table: Users...");
        stmt.execute("CREATE TABLE Users (" +
            "UserID VARCHAR(50)" + VARCHAR_OPTIONS + " PRIMARY KEY," + // Added options
            "FullName VARCHAR(100)" + VARCHAR_OPTIONS + " NOT NULL," +
            "Email VARCHAR(100)" + VARCHAR_OPTIONS + " UNIQUE NOT NULL," +
            "Password VARCHAR(255) NOT NULL," + // Hashing recommended
            "PhoneNumber VARCHAR(20)" + VARCHAR_OPTIONS + "," +
            "Address TEXT" + VARCHAR_OPTIONS + "," +
            "Role ENUM('USER', 'ADMIN') NOT NULL DEFAULT 'USER'," +
            "RegistrationDate DATETIME DEFAULT CURRENT_TIMESTAMP," +
            "ProfilePicture VARCHAR(255)" + VARCHAR_OPTIONS +
            ")" + ENGINE_OPTIONS + ";");

        System.out.println("  Creating table: Categories...");
        stmt.execute("CREATE TABLE Categories (" +
            "CategoryID VARCHAR(50)" + VARCHAR_OPTIONS + " PRIMARY KEY," +
            "CategoryName VARCHAR(100)" + VARCHAR_OPTIONS + " NOT NULL UNIQUE" +
            ")" + ENGINE_OPTIONS + ";");

        System.out.println("  Creating table: Products...");
        stmt.execute("CREATE TABLE Products (" +
            "ProductID VARCHAR(50)" + VARCHAR_OPTIONS + " PRIMARY KEY," +
            "Name VARCHAR(100)" + VARCHAR_OPTIONS + " NOT NULL," +
            "Brand VARCHAR(100)" + VARCHAR_OPTIONS + "," +
            "Model VARCHAR(100)" + VARCHAR_OPTIONS + "," +
            "Description TEXT" + VARCHAR_OPTIONS + "," +
            "Price DECIMAL(10, 2) NOT NULL," +
            "Stock INT NOT NULL," +
            "ManufactureDate DATE NULL," +
            "ImageURL VARCHAR(255)" + VARCHAR_OPTIONS + "," +
            "CategoryID VARCHAR(50)" + VARCHAR_OPTIONS + "," + // Added options
            "INDEX idx_prod_name (Name)," +
            "INDEX idx_prod_brand (Brand)," +
            "FOREIGN KEY (CategoryID) REFERENCES Categories(CategoryID) ON DELETE SET NULL ON UPDATE CASCADE" +
            ")" + ENGINE_OPTIONS + ";");

        System.out.println("  Creating table: Orders...");
        stmt.execute("CREATE TABLE Orders (" +
            "OrderID VARCHAR(50)" + VARCHAR_OPTIONS + " PRIMARY KEY," +
            "UserID VARCHAR(50)" + VARCHAR_OPTIONS + "," + // Added options
            "OrderDate DATETIME DEFAULT CURRENT_TIMESTAMP," +
            "TotalAmount DECIMAL(10, 2) NOT NULL," +
            "INDEX idx_order_user (UserID)," +
            "FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE SET NULL ON UPDATE CASCADE" +
            ")" + ENGINE_OPTIONS + ";");

        System.out.println("  Creating table: OrderDetails...");
        stmt.execute("CREATE TABLE OrderDetails (" +
            "OrderDetailID VARCHAR(50)" + VARCHAR_OPTIONS + " PRIMARY KEY," +
            "OrderID VARCHAR(50)" + VARCHAR_OPTIONS + " NOT NULL," +
            "ProductID VARCHAR(50)" + VARCHAR_OPTIONS + "," + // Added options
            "Quantity INT NOT NULL," +
            "Price DECIMAL(10, 2) NOT NULL," +
            "INDEX idx_odetail_order (OrderID)," +
            "INDEX idx_odetail_product (ProductID)," +
            "FOREIGN KEY (OrderID) REFERENCES Orders(OrderID) ON DELETE CASCADE ON UPDATE CASCADE," +
            "FOREIGN KEY (ProductID) REFERENCES Products(ProductID) ON DELETE SET NULL ON UPDATE CASCADE" +
            ")" + ENGINE_OPTIONS + ";");

        System.out.println("  Creating table: Cart...");
        stmt.execute("CREATE TABLE Cart (" +
            "CartID VARCHAR(50)" + VARCHAR_OPTIONS + " PRIMARY KEY," +
            "UserID VARCHAR(50)" + VARCHAR_OPTIONS + " NOT NULL," + // Added options
            "ProductID VARCHAR(50)" + VARCHAR_OPTIONS + " NOT NULL," + // Added options
            "Quantity INT NOT NULL," +
            "INDEX idx_cart_user (UserID)," +
            "UNIQUE KEY uk_cart_user_product (UserID, ProductID)," +
            "FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE ON UPDATE CASCADE," +
            "FOREIGN KEY (ProductID) REFERENCES Products(ProductID) ON DELETE CASCADE ON UPDATE CASCADE" +
            ")" + ENGINE_OPTIONS + ";");

        System.out.println("  Creating table: Payments...");
        stmt.execute("CREATE TABLE Payments (" +
            "PaymentID VARCHAR(50)" + VARCHAR_OPTIONS + " PRIMARY KEY," +
            "OrderID VARCHAR(50)" + VARCHAR_OPTIONS + " NOT NULL," + // Added options
            "PaymentMethod VARCHAR(50)" + VARCHAR_OPTIONS + " NOT NULL," +
            "TransactionID VARCHAR(100)" + VARCHAR_OPTIONS + " UNIQUE," +
            "PaymentDate DATETIME DEFAULT CURRENT_TIMESTAMP," +
            "PaymentStatus ENUM('PENDING', 'COMPLETED', 'FAILED', 'REFUNDED') NOT NULL DEFAULT 'PENDING'," +
            "INDEX idx_payment_order (OrderID)," +
            "FOREIGN KEY (OrderID) REFERENCES Orders(OrderID) ON DELETE RESTRICT ON UPDATE CASCADE" +
            ")" + ENGINE_OPTIONS + ";");

        System.out.println("  Creating table: PurchaseHistory...");
        stmt.execute("CREATE TABLE PurchaseHistory (" +
            "HistoryID VARCHAR(50)" + VARCHAR_OPTIONS + " PRIMARY KEY," +
            "UserID VARCHAR(50)" + VARCHAR_OPTIONS + "," + // Added options
            "OrderID VARCHAR(50)" + VARCHAR_OPTIONS + " NOT NULL," + // Added options
            "PurchaseDate DATETIME DEFAULT CURRENT_TIMESTAMP," +
            "INDEX idx_phistory_user (UserID)," +
            "INDEX idx_phistory_order (OrderID)," +
            "FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE SET NULL ON UPDATE CASCADE," +
            "FOREIGN KEY (OrderID) REFERENCES Orders(OrderID) ON DELETE CASCADE ON UPDATE CASCADE" +
            ")" + ENGINE_OPTIONS + ";");

        System.out.println("  Creating table: Feedback...");
        stmt.execute("CREATE TABLE Feedback (" +
            "FeedbackID VARCHAR(50)" + VARCHAR_OPTIONS + " PRIMARY KEY," +
            "UserID VARCHAR(50)" + VARCHAR_OPTIONS + "," + // Added options
            "ProductID VARCHAR(50)" + VARCHAR_OPTIONS + "," + // Added options
            "Message TEXT" + VARCHAR_OPTIONS + "," +
            "Rating INT CHECK (Rating >= 1 AND Rating <= 5)," +
            "Timestamp DATETIME DEFAULT CURRENT_TIMESTAMP," +
            "INDEX idx_feedback_user (UserID)," +
            "INDEX idx_feedback_product (ProductID)," +
            "FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE SET NULL ON UPDATE CASCADE," +
            "FOREIGN KEY (ProductID) REFERENCES Products(ProductID) ON DELETE SET NULL ON UPDATE CASCADE" +
            ")" + ENGINE_OPTIONS + ";");

        System.out.println("  Creating table: Admins...");
        stmt.execute("CREATE TABLE Admins (" +
            "AdminID VARCHAR(50)" + VARCHAR_OPTIONS + " PRIMARY KEY," +
            "UserID VARCHAR(50)" + VARCHAR_OPTIONS + " UNIQUE NOT NULL," + // Added options
            "Permissions TEXT" + VARCHAR_OPTIONS + "," +
            "FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE ON UPDATE CASCADE" +
            ")" + ENGINE_OPTIONS + ";");

        System.out.println("  Finished creating tables.");
    }

    // --- Methods for inserting sample data and default users (unchanged logic) ---
    private static void insertSampleCategories(Statement stmt) throws SQLException {
        System.out.println("    Inserting sample categories (if needed)...");
        stmt.execute("INSERT IGNORE INTO Categories (CategoryID, CategoryName) VALUES " +
            "('CAT_LAPTOP', 'Laptops'), ('CAT_MOBILE', 'Smartphones'), ('CAT_TABLET', 'Tablets'), " +
            "('CAT_WEAR', 'Wearables'), ('CAT_AUDIO', 'Audio Devices'), ('CAT_TV', 'Televisions'), " +
            "('CAT_GAMING', 'Gaming Consoles'), ('CAT_ACC', 'Accessories'), ('CAT_DESKTOP', 'Desktops')");
    }

    private static void insertSampleProducts(Statement stmt) throws SQLException {
         System.out.println("    Inserting sample products (if table empty)...");
        try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM Products")) {
            rs.next();
            if (rs.getInt(1) == 0) {
                stmt.execute("INSERT INTO Products (ProductID, Name, Brand, Model, Description, Price, Stock, ManufactureDate, CategoryID, ImageURL) VALUES " +
                    "('PROD_MBA_M2', 'MacBook Air', 'Apple', 'M2 13-inch', 'Apple M2 chip, 8GB RAM, 256GB SSD, Lightweight design', 999.00, 50, '2023-06-01', 'CAT_LAPTOP', 'images/mba_m2.jpg'), " +
                    "('PROD_S23_128', 'Galaxy S23', 'Samsung', 'SM-S911B', 'Flagship Android smartphone, 128GB Storage, Pro-grade Camera', 799.99, 100, '2023-02-01', 'CAT_MOBILE', 'images/s23.jpg'), " +
                    "('PROD_XPS15_I7', 'XPS 15 Laptop', 'Dell', '9530', '15-inch InfinityEdge Display, Intel Core i7, 16GB RAM, 512GB SSD, NVIDIA RTX GPU option', 1450.00, 30, '2023-05-15', 'CAT_LAPTOP', 'images/xps15.jpg'), " +
                    "('PROD_PIXW_WF', 'Pixel Watch WiFi', 'Google', 'GWT9R', 'Wear OS Smartwatch with Fitbit integration, Health Tracking, Google Assistant', 349.00, 75, '2022-10-01', 'CAT_WEAR', 'images/pixel_watch.jpg'), " +
                    "('PROD_SNYXM5_B', 'WH-1000XM5 Headphones', 'Sony', 'WH1000XM5/B', 'Industry leading noise canceling wireless headphones, Black', 399.99, 120, '2022-05-01', 'CAT_AUDIO', 'images/sony_xm5.jpg'), " +
                    "('PROD_IPA_A5', 'iPad Air 5th Gen', 'Apple', 'A2588', '10.9-inch Liquid Retina display, M1 chip, 64GB WiFi', 599.00, 60, '2022-03-01', 'CAT_TABLET', 'images/ipad_air.jpg'), "+
                    "('PROD_LG_MX3S', 'MX Master 3S Mouse', 'Logitech', '910-006556', 'Advanced Wireless Ergonomic Mouse with Quiet Clicks', 99.99, 200, '2022-05-24', 'CAT_ACC', 'images/mx_master3s.jpg'), "+
                    "('PROD_PS5_DISC', 'PlayStation 5', 'Sony', 'CFI-1200A', 'Disc Edition Gaming Console, Ultra-fast SSD, DualSense Controller', 499.99, 25, '2020-11-12', 'CAT_GAMING', 'images/ps5.jpg'), "+
                    "('PROD_LG_C365', 'OLED evo C3 65 Inch TV', 'LG', 'OLED65C3PUA', '65-inch 4K Smart TV, Self-Lit Pixels, AI Processor', 2099.00, 15, '2023-03-01', 'CAT_TV', 'images/lg_c3.jpg')");
                System.out.println("    Sample products added.");
            } else { System.out.println("    Products table not empty. Skipping sample data."); }
        }
    }

    private static void createDefaultUsersAndAdmin(Statement stmt) throws SQLException {
        System.out.println("    Creating default user and admin (if needed)...");
        stmt.executeUpdate("INSERT IGNORE INTO Users (UserID, FullName, Email, Password, Role) VALUES ('USR_USER_DEF', 'Default User', 'user@techtove.com', 'user123', 'USER')");
        stmt.executeUpdate("INSERT IGNORE INTO Users (UserID, FullName, Email, Password, Role) VALUES ('USR_ADMIN_DEF', 'Default Admin', 'admin@techtove.com', 'admin123', 'ADMIN')");
        stmt.executeUpdate("INSERT IGNORE INTO Admins (AdminID, UserID, Permissions) VALUES ('ADM_ADMIN_DEF', 'USR_ADMIN_DEF', 'ALL')");
    }

    /** Closes the shared database connection. */
    public static synchronized void closeConnection() {
        if (connection != null) {
            try { if (!connection.isClosed()) { System.out.println("Closing database connection..."); connection.close(); System.out.println("Database connection closed."); } }
            catch (SQLException e) { System.err.println("Error closing database connection: " + e.getMessage()); }
            finally { connection = null; }
        }
    }

    private DatabaseConnection() {} // Prevent instantiation
}