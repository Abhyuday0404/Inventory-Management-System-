package managers;

import models.CartItem;
import models.Product;
import db.DatabaseConnection;
import core.IdGenerator;
import exceptions.InvalidProductIdException;
import exceptions.NoQuantityLeftException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages shopping cart operations, interacting with the Cart and Products tables.
 * Handles adding, removing, updating, and viewing cart items for a specific user.
 */
public class CartManager {
    private String currentUserId;
    private ProductManager productManager;

    public CartManager() throws SQLException {
        try {
            this.productManager = new ProductManager();
        } catch (SQLException e) {
            System.err.println("CartManager FATAL: Failed to initialize ProductManager dependency.");
            throw e;
        }
    }

    public void setCurrentUser(String userId) {
        this.currentUserId = userId;
        System.out.println("CartManager context set for UserID: " + userId);
    }

    public List<CartItem> getCartItems() throws SQLException {
        if (currentUserId == null) {
            throw new SQLException("User context not set in CartManager.");
        }
        List<CartItem> cartItems = new ArrayList<>();
        String sql = "SELECT c.CartID, c.Quantity, p.* " +
                     "FROM Cart c JOIN Products p ON c.ProductID = p.ProductID " +
                     "WHERE c.UserID = ? ORDER BY p.Name";
        Connection conn = null; PreparedStatement pst = null; ResultSet rs = null;
        try {
            conn = DatabaseConnection.getConnection();
            pst = conn.prepareStatement(sql);
            pst.setString(1, currentUserId);
            rs = pst.executeQuery();
            while (rs.next()) {
                Date sqlMfgDate = rs.getDate("ManufactureDate");
                Product product = new Product(
                    rs.getString("ProductID"), rs.getString("Name"), rs.getString("Brand"),
                    rs.getString("Model"), rs.getString("Description"), rs.getDouble("Price"),
                    rs.getInt("Stock"), (sqlMfgDate != null) ? sqlMfgDate.toLocalDate() : null,
                    rs.getString("CategoryID"), rs.getString("ImageURL"));
                CartItem item = new CartItem(rs.getString("CartID"), product, rs.getInt("Quantity"));
                cartItems.add(item);
            }
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (pst != null) try { pst.close(); } catch (SQLException ignored) {}
            // DO NOT close conn
        }
        return cartItems;
    }

    public void addToCart(String productId, int quantity)
            throws SQLException, NoQuantityLeftException, InvalidProductIdException, IllegalArgumentException {
        // (Code from previous correct version - unchanged)
        if (currentUserId == null) throw new SQLException("User context not set.");
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive.");
        if (productId == null || productId.trim().isEmpty()) throw new InvalidProductIdException("Product ID cannot be empty.");

        Connection conn = null; PreparedStatement pstCheckCart = null; PreparedStatement pstUpdate = null;
        PreparedStatement pstInsert = null; ResultSet rsCart = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); // Start transaction

            Product product = productManager.getProductById(productId);
            if (product == null) { throw new InvalidProductIdException("Product with ID '" + productId + "' not found."); }
            int availableStock = product.getStock();

            String checkCartSql = "SELECT CartID, Quantity FROM Cart WHERE UserID = ? AND ProductID = ?";
            pstCheckCart = conn.prepareStatement(checkCartSql);
            pstCheckCart.setString(1, currentUserId); pstCheckCart.setString(2, productId);
            rsCart = pstCheckCart.executeQuery();
            if (rsCart.next()) {
                String existingCartId = rsCart.getString("CartID"); int currentCartQuantity = rsCart.getInt("Quantity");
                int finalCartQuantity = currentCartQuantity + quantity;
                if (finalCartQuantity > availableStock) {
                    throw new NoQuantityLeftException(String.format("Cannot add %d more. Only %d more of '%s' available (In cart: %d, Stock: %d).", quantity, product.getName(), (availableStock - currentCartQuantity), currentCartQuantity, availableStock));
                }
                String updateSql = "UPDATE Cart SET Quantity = ? WHERE CartID = ?";
                pstUpdate = conn.prepareStatement(updateSql);
                pstUpdate.setInt(1, finalCartQuantity); pstUpdate.setString(2, existingCartId);
                pstUpdate.executeUpdate(); System.out.println("Updated CartID " + existingCartId + " qty to " + finalCartQuantity);
            } else {
                int finalCartQuantity = quantity;
                if (quantity > availableStock) {
                    throw new NoQuantityLeftException(String.format("Cannot add %d of '%s'. Only %d available.", quantity, product.getName(), availableStock));
                }
                String insertSql = "INSERT INTO Cart (CartID, UserID, ProductID, Quantity) VALUES (?, ?, ?, ?)";
                pstInsert = conn.prepareStatement(insertSql); String newCartId = IdGenerator.generateCartId();
                pstInsert.setString(1, newCartId); pstInsert.setString(2, currentUserId); pstInsert.setString(3, productId);
                pstInsert.setInt(4, finalCartQuantity); pstInsert.executeUpdate();
                System.out.println("Added new CartID " + newCartId + " with quantity " + finalCartQuantity);
            }
            conn.commit(); // Commit transaction
        } catch (SQLException | NoQuantityLeftException | InvalidProductIdException | IllegalArgumentException e) {
            if (conn != null) { try { conn.rollback(); } catch (SQLException exRb) { System.err.println("Rollback failed in addToCart: " + exRb.getMessage()); } }
            System.err.println("Error in addToCart: " + e.getMessage()); throw e;
        } finally {
            if (rsCart != null) try { rsCart.close(); } catch (SQLException ignored) {}
            if (pstCheckCart != null) try { pstCheckCart.close(); } catch (SQLException ignored) {}
            if (pstUpdate != null) try { pstUpdate.close(); } catch (SQLException ignored) {}
            if (pstInsert != null) try { pstInsert.close(); } catch (SQLException ignored) {}
             // Don't manage autocommit state here; handled by the try block
             // if (conn != null) try { conn.setAutoCommit(true); } catch (SQLException ignored) {} // REMOVED
        }
    }


    public void removeFromCart(String cartId) throws SQLException, IllegalArgumentException {
        // (Code from previous correct version - unchanged)
         if (currentUserId == null) throw new SQLException("User context not set.");
        if (cartId == null || cartId.trim().isEmpty()) throw new IllegalArgumentException("Cart ID required.");
        String sql = "DELETE FROM Cart WHERE CartID = ? AND UserID = ?";
        int rowsAffected = 0;
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, cartId); pst.setString(2, currentUserId);
            rowsAffected = pst.executeUpdate();
        } catch (SQLException e) { System.err.println("SQLException removing CartID " + cartId + ": " + e.getMessage()); throw e; }
        if (rowsAffected > 0) { System.out.println("Removed CartID " + cartId); }
        else { System.out.println("No cart item found with CartID " + cartId + " for user " + currentUserId); }
    }

    public void updateQuantity(String cartId, int newQuantity)
            throws SQLException, NoQuantityLeftException, IllegalArgumentException {
        // (Code from previous correct version - unchanged, ensures transaction management)
        if (currentUserId == null) throw new SQLException("User context not set.");
        if (cartId == null || cartId.trim().isEmpty()) throw new IllegalArgumentException("Cart ID required.");
        if (newQuantity < 0) throw new IllegalArgumentException("Quantity cannot be negative.");
        if (newQuantity == 0) { removeFromCart(cartId); return; }

        Connection conn = null; PreparedStatement pstGetProduct = null; PreparedStatement pstUpdateCart = null; ResultSet rsProduct = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); // Start transaction

            String getProductSql = "SELECT p.ProductID, p.Name, p.Stock FROM Cart c JOIN Products p ON c.ProductID = p.ProductID WHERE c.CartID = ? AND c.UserID = ?";
            pstGetProduct = conn.prepareStatement(getProductSql);
            pstGetProduct.setString(1, cartId); pstGetProduct.setString(2, currentUserId);
            rsProduct = pstGetProduct.executeQuery();
            if (!rsProduct.next()) { throw new IllegalArgumentException("Cart item '" + cartId + "' not found."); }
            String productName = rsProduct.getString("Name"); int availableStock = rsProduct.getInt("Stock");

            if (newQuantity > availableStock) { throw new NoQuantityLeftException(String.format("Cannot update qty to %d for '%s'. Only %d available.", newQuantity, productName, availableStock)); }

            String updateSql = "UPDATE Cart SET Quantity = ? WHERE CartID = ? AND UserID = ?";
            pstUpdateCart = conn.prepareStatement(updateSql);
            pstUpdateCart.setInt(1, newQuantity); pstUpdateCart.setString(2, cartId); pstUpdateCart.setString(3, currentUserId);
            int rowsAffected = pstUpdateCart.executeUpdate();
            if (rowsAffected == 0) { throw new SQLException("Failed to update cart item '" + cartId + "'."); }

            conn.commit(); // Commit transaction
            System.out.println("Updated quantity for CartID " + cartId + " to " + newQuantity);
        } catch (SQLException | NoQuantityLeftException | IllegalArgumentException e) {
            if (conn != null) { try { conn.rollback(); } catch (SQLException exRb) { System.err.println("Rollback failed in updateQuantity: " + exRb.getMessage()); } }
            System.err.println("Error in updateQuantity for CartID " + cartId + ": " + e.getMessage()); throw e;
        } finally {
            if (rsProduct != null) try { rsProduct.close(); } catch (SQLException ignored) {}
            if (pstGetProduct != null) try { pstGetProduct.close(); } catch (SQLException ignored) {}
            if (pstUpdateCart != null) try { pstUpdateCart.close(); } catch (SQLException ignored) {}
            // --- IMPORTANT: Do NOT reset autocommit here ---
            // if (conn != null) try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    /**
     * Clears all items from the current user's shopping cart. Manages its own transaction.
     */
    public void clearCart() throws SQLException {
        // (Code from previous correct version - unchanged)
         if (currentUserId == null) throw new SQLException("User context not set in CartManager.");
        String sql = "DELETE FROM Cart WHERE UserID = ?";
        int rowsAffected = 0;
        Connection conn = null; PreparedStatement pst = null; boolean originalAutoCommitState = true;
        try {
            conn = DatabaseConnection.getConnection(); originalAutoCommitState = conn.getAutoCommit();
            if(originalAutoCommitState) { conn.setAutoCommit(false); }
            pst = conn.prepareStatement(sql); pst.setString(1, currentUserId);
            rowsAffected = pst.executeUpdate();
            if(originalAutoCommitState) { conn.commit(); }
        } catch (SQLException e) {
            if (conn != null && originalAutoCommitState) { try { conn.rollback(); } catch (SQLException exRb) { System.err.println("Rollback failed in clearCart: " + exRb.getMessage()); } }
            System.err.println("SQLException during clearCart for UserID " + currentUserId + ": " + e.getMessage()); throw e;
        } finally {
            if (pst != null) try { pst.close(); } catch (SQLException ignored) {}
            if (conn != null && originalAutoCommitState) { try { conn.setAutoCommit(true); } catch (SQLException ignored) {} }
        }
        System.out.println("Cleared cart for UserID " + currentUserId + ". Items removed: " + rowsAffected);
    }

    /**
     * Clears the cart for a *specific* user ID. Used by OrderManager.
     * This version executes the DELETE directly *without* managing transactions or closing the connection,
     * assuming the caller (OrderManager) handles the transaction lifecycle.
     *
     * @param userIdToClear The UserID whose cart should be cleared.
     * @throws SQLException If a database error occurs or the provided userId is null.
     */
    public void clearCart(String userIdToClear) throws SQLException {
        if (userIdToClear == null || userIdToClear.trim().isEmpty()) { // Added empty check
             throw new SQLException("User ID to clear cannot be null or empty.");
        }

        String sql = "DELETE FROM Cart WHERE UserID = ?";
        int rowsAffected = 0;

        // --- CORRECTED IMPLEMENTATION ---
        Connection conn = null;
        PreparedStatement pst = null;
        try {
             // Get the connection, but DO NOT close it here using try-with-resources
             conn = DatabaseConnection.getConnection();
             pst = conn.prepareStatement(sql);
             pst.setString(1, userIdToClear);
             rowsAffected = pst.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Error directly clearing cart for UserID " + userIdToClear + ": " + e.getMessage());
            // Re-throw to allow OrderManager to handle rollback of the *entire* order transaction
            throw e;
        } finally {
             // Close the PreparedStatement, but NOT the Connection
             if (pst != null) {
                 try {
                     pst.close();
                 } catch (SQLException ignored) {}
             }
             // Connection 'conn' remains open for OrderManager to commit/rollback
        }
        System.out.println("Cleared cart via explicit UserID " + userIdToClear + " (within larger transaction). Items removed: " + rowsAffected);
    }
}