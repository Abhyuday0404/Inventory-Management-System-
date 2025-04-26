package managers;

import models.Product;
import db.DatabaseConnection;
import core.IdGenerator;
import exceptions.InvalidProductIdException;
import exceptions.InvalidPriceException;
import exceptions.InvalidQuantityException;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter; // Used only for console view
import java.util.ArrayList;
import java.util.List;

/**
 * Manages product data operations, interacting with the Products table.
 * Handles adding, editing, deleting, and retrieving product information.
 */
public class ProductManager {

    private Connection connection; // Use the shared DB connection
    private static final DateTimeFormatter CONSOLE_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd"); // For console output


    /**
     * Constructs a ProductManager.
     * @throws SQLException If obtaining the database connection fails.
     */
    public ProductManager() throws SQLException {
        this.connection = DatabaseConnection.getConnection();
    }

    /**
     * Adds a new product to the database.
     * Generates a unique Product ID.
     *
     * @param name             Product name (required).
     * @param brand            Product brand (optional).
     * @param model            Product model (optional).
     * @param description      Product description (optional).
     * @param price            Product price (must be non-negative).
     * @param stock            Available stock quantity (must be non-negative).
     * @param manufactureDate  Date of manufacture (optional).
     * @param categoryId       Category ID (must exist in Categories table, optional).
     * @param imageUrl         URL or path to product image (optional).
     * @return The newly created Product object.
     * @throws SQLException If a database error occurs (e.g., invalid CategoryID).
     * @throws InvalidPriceException If price is negative.
     * @throws InvalidQuantityException If stock is negative.
     * @throws IllegalArgumentException If name is empty.
     */
    public Product addProduct(String name, String brand, String model, String description,
                           double price, int stock, LocalDate manufactureDate,
                           String categoryId, String imageUrl)
            throws SQLException, InvalidPriceException, InvalidQuantityException, IllegalArgumentException {

        // --- Input Validation ---
        if (name == null || name.trim().isEmpty())
            throw new IllegalArgumentException("Product name cannot be empty.");
        if (price < 0)
            throw new InvalidPriceException("Product price cannot be negative.");
        if (stock < 0)
            throw new InvalidQuantityException("Product stock cannot be negative.");
        // Other fields are optional or allow null/empty strings

        String productId = IdGenerator.generateProductId(); // Generate a unique ID

        String sql = "INSERT INTO Products (ProductID, Name, Brand, Model, Description, Price, Stock, ManufactureDate, CategoryID, ImageURL) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setString(1, productId);
            pst.setString(2, name.trim());
            pst.setString(3, (brand != null && !brand.trim().isEmpty()) ? brand.trim() : null);
            pst.setString(4, (model != null && !model.trim().isEmpty()) ? model.trim() : null);
            pst.setString(5, (description != null && !description.trim().isEmpty()) ? description.trim() : null);
            pst.setDouble(6, price);
            pst.setInt(7, stock);
            // Set SQL Date or NULL for manufacture date
            if (manufactureDate != null) {
                pst.setDate(8, Date.valueOf(manufactureDate));
            } else {
                pst.setNull(8, Types.DATE);
            }
            // Set Category ID or NULL (FK constraint will handle validation if categoryId is required)
            pst.setString(9, (categoryId != null && !categoryId.trim().isEmpty()) ? categoryId.trim() : null);
            pst.setString(10, (imageUrl != null && !imageUrl.trim().isEmpty()) ? imageUrl.trim() : null);

            pst.executeUpdate();
            System.out.println("Product added successfully: ID=" + productId + ", Name=" + name);

            // Return the newly created product object (fetch it back or construct)
             return new Product(productId, name.trim(), brand, model, description, price, stock, manufactureDate, categoryId, imageUrl);


        } catch (SQLException e) {
            System.err.println("Database error adding product '" + name + "': " + e.getMessage());
            // Check for specific constraint violations
            if (e.getMessage().toLowerCase().contains("foreign key constraint fails") && e.getMessage().toLowerCase().contains("categoryid")) {
                throw new SQLException("Invalid Category ID ('" + categoryId + "'). Category does not exist.", e);
            }
            throw e; // Re-throw other SQL errors
        }
    }

    /**
     * Edits the details of an existing product identified by its Product ID.
     *
     * @param product The Product object containing the updated information (must include ProductID).
     * @throws SQLException If a database error occurs (e.g., invalid CategoryID during update).
     * @throws InvalidProductIdException If the product ID in the object is invalid or not found.
     * @throws InvalidPriceException If the updated price is negative.
     * @throws InvalidQuantityException If the updated stock is negative.
     * @throws IllegalArgumentException If required fields (like name) in the product object are empty.
     */
    public void editProduct(Product product)
        throws SQLException, InvalidProductIdException, InvalidPriceException, InvalidQuantityException, IllegalArgumentException {

        // --- Input Validation ---
        if (product == null)
            throw new IllegalArgumentException("Product object cannot be null for editing.");
        if (product.getProductId() == null || product.getProductId().trim().isEmpty())
            throw new InvalidProductIdException("Product ID is required for editing.");
        if (product.getName() == null || product.getName().trim().isEmpty())
            throw new IllegalArgumentException("Product name cannot be empty.");
        if (product.getPrice() < 0)
            throw new InvalidPriceException("Product price cannot be negative.");
        if (product.getStock() < 0)
            throw new InvalidQuantityException("Product stock cannot be negative.");

        String sql = "UPDATE Products SET Name = ?, Brand = ?, Model = ?, Description = ?, Price = ?, " +
                     "Stock = ?, ManufactureDate = ?, CategoryID = ?, ImageURL = ? " +
                     "WHERE ProductID = ?"; // Use ProductID in WHERE clause

        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            // Set parameters from the product object
            pst.setString(1, product.getName().trim());
            pst.setString(2, (product.getBrand() != null && !product.getBrand().trim().isEmpty()) ? product.getBrand().trim() : null);
            pst.setString(3, (product.getModel() != null && !product.getModel().trim().isEmpty()) ? product.getModel().trim() : null);
            pst.setString(4, (product.getDescription() != null && !product.getDescription().trim().isEmpty()) ? product.getDescription().trim() : null);
            pst.setDouble(5, product.getPrice());
            pst.setInt(6, product.getStock());
            if (product.getManufactureDate() != null) {
                pst.setDate(7, Date.valueOf(product.getManufactureDate()));
            } else {
                pst.setNull(7, Types.DATE);
            }
            pst.setString(8, (product.getCategoryId() != null && !product.getCategoryId().trim().isEmpty()) ? product.getCategoryId().trim() : null);
            pst.setString(9, (product.getImageUrl() != null && !product.getImageUrl().trim().isEmpty()) ? product.getImageUrl().trim() : null);
            // Set the Product ID for the WHERE clause
            pst.setString(10, product.getProductId());

            int rowsAffected = pst.executeUpdate();

            // Check if the update actually modified a row
            if (rowsAffected == 0) {
                System.err.println("Attempted to edit ProductID '" + product.getProductId() + "', but it was not found in the database.");
                // Check if the product actually exists to provide a better error
                if (!checkProductExists(product.getProductId())) {
                     throw new InvalidProductIdException("Product with ID '" + product.getProductId() + "' not found. Cannot edit.");
                } else {
                     // Row exists but wasn't updated (could happen with optimistic locking, but unlikely here)
                     System.err.println("Warning: Update query executed for ProductID '" + product.getProductId() + "' but affected 0 rows.");
                }
            } else {
                 System.out.println("Product updated successfully: ID=" + product.getProductId());
            }

        } catch (SQLException e) {
            System.err.println("Database error editing product '" + product.getProductId() + "': " + e.getMessage());
            if (e.getMessage().toLowerCase().contains("foreign key constraint fails") && e.getMessage().toLowerCase().contains("categoryid")) {
                 throw new SQLException("Invalid Category ID ('" + product.getCategoryId() + "') provided during update. Category does not exist.", e);
            }
            throw e; // Re-throw other SQL errors
        }
    }

    /**
     * Deletes a product from the database using its ID.
     * Note: Dependent records (Cart, OrderDetails, Feedback) might be affected based on FK constraints (CASCADE/SET NULL).
     *
     * @param productId The ID of the product to delete.
     * @throws SQLException If a database error occurs.
     * @throws InvalidProductIdException If the productId is invalid or the product does not exist.
     */
    public void deleteProduct(String productId) throws SQLException, InvalidProductIdException {
        if (productId == null || productId.trim().isEmpty()) {
            throw new InvalidProductIdException("Product ID cannot be empty for deletion.");
        }
        System.out.println("Attempting to delete Product ID: " + productId);

        // Consider FK implications:
        // - Cart items referencing this product will be deleted (ON DELETE CASCADE).
        // - OrderDetails referencing this product will have ProductID set to NULL (ON DELETE SET NULL).
        // - Feedback referencing this product will have ProductID set to NULL (ON DELETE SET NULL).

        String sql = "DELETE FROM Products WHERE ProductID = ?";
        Connection conn = null;
        PreparedStatement pst = null;

        try {
            conn = DatabaseConnection.getConnection();
            // Use a transaction for deletion, although maybe less critical than add/edit
            conn.setAutoCommit(false);

            pst = conn.prepareStatement(sql);
            pst.setString(1, productId);

            int rowsAffected = pst.executeUpdate();
            conn.commit(); // Commit the deletion

            if (rowsAffected == 0) {
                System.err.println("Attempted to delete ProductID '" + productId + "', but it was not found.");
                throw new InvalidProductIdException("Product with ID '" + productId + "' not found. Cannot delete.");
            }
            System.out.println("Product deleted successfully: ID=" + productId);

        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException exRb) { System.err.println("Delete Rollback failed: " + exRb.getMessage()); }
            System.err.println("Database error deleting product '" + productId + "': " + e.getMessage());
            // Foreign key constraints preventing deletion (e.g., if FK was RESTRICT) would throw an SQLException here.
            throw e;
        } finally {
            if (pst != null) try { pst.close(); } catch (SQLException ignored) {}
            if (conn != null) try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    /**
     * Retrieves a single product by its unique ID.
     * @param productId The ID of the product to retrieve.
     * @return The Product object if found, otherwise null.
     * @throws SQLException If a database access error occurs.
     */
    public Product getProductById(String productId) throws SQLException {
        if (productId == null || productId.trim().isEmpty()) {
            return null; // Or throw IllegalArgumentException if ID must be valid
        }

        Product product = null;
        String sql = "SELECT * FROM Products WHERE ProductID = ?";

        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setString(1, productId);
            ResultSet rs = pst.executeQuery();

            if (rs.next()) {
                product = mapResultSetToProduct(rs); // Use helper method
            }
            rs.close();
        } catch (SQLException e) {
            System.err.println("Error fetching product by ID '" + productId + "': " + e.getMessage());
            throw e;
        }
        return product;
    }

    /**
     * Retrieves all products currently in the database.
     * @return A List of Product objects, ordered by name. Returns an empty list if no products exist.
     * @throws SQLException If a database access error occurs.
     */
    public List<Product> getAllProducts() throws SQLException {
        List<Product> products = new ArrayList<>();
        String sql = "SELECT * FROM Products ORDER BY Name ASC"; // Order alphabetically

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                products.add(mapResultSetToProduct(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error fetching all products: " + e.getMessage());
            throw e;
        }
        return products;
    }

    /**
     * Searches for products where the name, brand, or model contains the given search term (case-insensitive).
     * @param searchTerm The text to search for within product names, brands, or models.
     * @return A List of matching Product objects, ordered by name. Returns an empty list if no matches.
     * @throws SQLException If a database access error occurs.
     */
    public List<Product> searchProductsByNameOrBrandOrModel(String searchTerm) throws SQLException {
        List<Product> products = new ArrayList<>();
        // Use LOWER() or UPPER() for case-insensitive matching in the database
        String sql = "SELECT * FROM Products WHERE " +
                     "LOWER(Name) LIKE LOWER(?) OR " +
                     "LOWER(Brand) LIKE LOWER(?) OR " +
                     "LOWER(Model) LIKE LOWER(?) " +
                     "ORDER BY Name ASC";

        // Handle null or empty search term - return all products in this case? Or empty list?
        // Current implementation returns matching if term exists, otherwise could return all if pattern is just "%"
        String searchPattern = (searchTerm == null || searchTerm.trim().isEmpty())
                                ? "%" // Matches everything if search term is empty
                                : "%" + searchTerm.trim() + "%"; // Wildcards for contains search

        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setString(1, searchPattern);
            pst.setString(2, searchPattern);
            pst.setString(3, searchPattern); // Set pattern for name, brand, and model checks
            ResultSet rs = pst.executeQuery();

            while (rs.next()) {
                products.add(mapResultSetToProduct(rs));
            }
            rs.close();
        } catch (SQLException e) {
            System.err.println("Error searching products for term '" + searchTerm + "': " + e.getMessage());
            throw e;
        }
        return products;
    }

     /**
     * Retrieves all products belonging to a specific category.
     * @param categoryId The ID of the category.
     * @return A List of Product objects in that category, ordered by name. Returns an empty list if category ID is invalid or has no products.
     * @throws SQLException If a database access error occurs.
     */
     public List<Product> getProductsByCategory(String categoryId) throws SQLException {
         if (categoryId == null || categoryId.trim().isEmpty()) {
             return new ArrayList<>(); // Return empty list for invalid category ID
         }

         List<Product> products = new ArrayList<>();
         String sql = "SELECT * FROM Products WHERE CategoryID = ? ORDER BY Name ASC";

         try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, categoryId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                products.add(mapResultSetToProduct(rs));
            }
            rs.close();
         } catch (SQLException e) {
            System.err.println("Error fetching products for CategoryID '" + categoryId + "': " + e.getMessage());
            throw e;
         }
         return products;
     }

     /**
     * Updates the stock quantity for a specific product.
     * Ensures stock does not become negative.
     *
     * @param productId The ID of the product whose stock to update.
     * @param changeInStock The amount to add (positive) or remove (negative) from the current stock.
     * @throws SQLException If a database error occurs.
     * @throws InvalidProductIdException If the product ID is not found.
     * @throws InvalidQuantityException If the update would result in negative stock.
     */
    public void updateStock(String productId, int changeInStock)
            throws SQLException, InvalidProductIdException, InvalidQuantityException {

        if (productId == null || productId.trim().isEmpty()) {
             throw new InvalidProductIdException("Product ID cannot be empty for stock update.");
        }
        System.out.println("Updating stock for Product ID: " + productId + " | Change: " + changeInStock);

        // Get current stock and validate before updating
        Product currentProduct = getProductById(productId); // Reuses existing method
        if (currentProduct == null) {
            throw new InvalidProductIdException("Cannot update stock: Product ID '" + productId + "' not found.");
        }

        int currentStock = currentProduct.getStock();
        int newStock = currentStock + changeInStock; // Calculate potential new stock

        if (newStock < 0) {
            throw new InvalidQuantityException("Stock cannot become negative. Current: " + currentStock + ", Requested Change: " + changeInStock);
        }

        // Perform the update
        String sql = "UPDATE Products SET Stock = ? WHERE ProductID = ?";
        Connection conn = null;
        PreparedStatement pst = null;
        try {
            conn = DatabaseConnection.getConnection();
            // Transaction might be overkill for just stock update unless linked to other ops
            conn.setAutoCommit(true); // Assuming simple update is atomic enough here

            pst = conn.prepareStatement(sql);
            pst.setInt(1, newStock);
            pst.setString(2, productId);

            int rowsAffected = pst.executeUpdate();

            if (rowsAffected == 0) {
                // This could indicate a concurrency issue or product deleted just before update
                System.err.println("Warning: Stock update affected 0 rows for ProductID '" + productId + "'.");
                // Re-check existence to throw the right exception
                if (!checkProductExists(productId)) {
                     throw new InvalidProductIdException("Cannot update stock: Product ID '" + productId + "' was not found (potentially deleted).");
                }
                // If it exists, it might be a concurrency issue - could retry or log.
            } else {
                 System.out.println("Stock updated successfully for Product ID '" + productId + "' to " + newStock);
            }

        } catch (SQLException e) {
            System.err.println("Database error updating stock for ProductID '" + productId + "': " + e.getMessage());
            throw e;
        } finally {
            if (pst != null) try { pst.close(); } catch (SQLException ignored) {}
            // Do not close shared connection
        }
    }

    /**
     * Helper method to check if a product with the given ID exists.
     * @param productId The ID to check.
     * @return true if the product exists, false otherwise.
     * @throws SQLException If a database error occurs.
     */
    private boolean checkProductExists(String productId) throws SQLException {
        String sql = "SELECT 1 FROM Products WHERE ProductID = ?"; // Efficient check query
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setString(1, productId);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next(); // Returns true if a row is found
            }
        }
    }


    /**
     * Helper method to map a row from the Products table ResultSet to a Product object.
     * @param rs The ResultSet, positioned at the row to map.
     * @return A populated Product object.
     * @throws SQLException If column access fails.
     */
    private Product mapResultSetToProduct(ResultSet rs) throws SQLException {
        // Extract date carefully, handle potential NULL
        Date sqlDate = rs.getDate("ManufactureDate");
        LocalDate mfgDate = (sqlDate != null) ? sqlDate.toLocalDate() : null;

        return new Product(
            rs.getString("ProductID"),
            rs.getString("Name"),
            rs.getString("Brand"),      // Can be null
            rs.getString("Model"),      // Can be null
            rs.getString("Description"),// Can be null
            rs.getDouble("Price"),
            rs.getInt("Stock"),
            mfgDate,                    // Can be null
            rs.getString("CategoryID"), // Can be null
            rs.getString("ImageURL")    // Can be null
        );
    }


    // --- Console View Method (For testing/reference) ---
     public void viewAllProductsConsole() throws SQLException {
        List<Product> products = getAllProducts();
        if (products.isEmpty()) {
            System.out.println("\nNo products found in the TechTrove inventory.");
            return;
        }

         System.out.println("\n============================= TechTrove Product Inventory =============================");
         // Adjusted format string for console output alignment
         System.out.printf("| %-20s | %-25s | %-18s | %-15s | %-9s | %-5s | %-11s |\n",
                           "Product ID", "Name", "Brand", "Model", "Price", "Stock", "Mfg Date");
         System.out.println("|----------------------|---------------------------|--------------------|-----------------|-----------|-------|-------------|");

         for (Product p : products) {
             String name = p.getName() != null ? p.getName() : "";
             String brand = p.getBrand() != null ? p.getBrand() : "";
             String model = p.getModel() != null ? p.getModel() : "";
             String mfgDateStr = p.getManufactureDate() != null ? p.getManufactureDate().format(CONSOLE_DATE_FORMATTER) : "N/A";

             // Truncate long strings for console display if necessary
             if (name.length() > 25) name = name.substring(0, 22) + "...";
             if (brand.length() > 18) brand = brand.substring(0, 15) + "...";
             if (model.length() > 15) model = model.substring(0, 12) + "...";

            System.out.printf("| %-20s | %-25s | %-18s | %-15s | %9.2f | %5d | %-11s |\n",
                p.getProductId(),
                name,
                brand,
                model,
                p.getPrice(),
                p.getStock(),
                mfgDateStr
            );
        }
         System.out.println("=========================================================================================");
    }
}