package managers;

import models.Order;
import models.OrderDetail;
import models.CartItem;
import models.Product;
import db.DatabaseConnection;
import core.IdGenerator;
import exceptions.NoQuantityLeftException;
import exceptions.InvalidProductIdException;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages order creation, retrieval, and related operations like stock updates.
 * Interacts with Orders, OrderDetails, Products, Users, and Cart tables/managers.
 */
public class OrderManager {
    private Connection connection;
    private CartManager cartManager;
    private ProductManager productManager;

    public OrderManager() throws SQLException {
        this.connection = DatabaseConnection.getConnection();
        try {
            this.cartManager = new CartManager();
            this.productManager = new ProductManager();
        } catch (SQLException e) {
            System.err.println("OrderManager FATAL: Failed to initialize dependency managers: " + e.getMessage());
            throw e;
        }
    }

    public void setCurrentUser(String userId) {
        if (cartManager != null) {
            cartManager.setCurrentUser(userId);
        }
        System.out.println("OrderManager user context updated for UserID: " + userId);
    }

    public String placeOrder(String userId, List<CartItem> cartItems, double totalAmount)
            throws SQLException, NoQuantityLeftException, IllegalArgumentException {
        // (Code from previous correct version - unchanged)
        if (userId == null || userId.trim().isEmpty()) throw new IllegalArgumentException("User ID is required.");
        if (cartItems == null || cartItems.isEmpty()) throw new IllegalArgumentException("Cart cannot be empty.");
        if (totalAmount < 0) throw new IllegalArgumentException("Total amount cannot be negative.");
        System.out.printf("Placing order for UserID: %s | Items: %d | Total: %.2f%n", userId, cartItems.size(), totalAmount);
        Connection conn = null; PreparedStatement orderStmt = null; PreparedStatement detailStmt = null;
        PreparedStatement updateStockStmt = null; String orderId = null;
        try {
            conn = DatabaseConnection.getConnection(); conn.setAutoCommit(false);
            System.out.println("  Validating stock..."); validateStockAvailability(conn, cartItems); System.out.println("  Stock validation successful.");
            orderId = IdGenerator.generateOrderId();
            System.out.println("  Inserting Order Header (ID: " + orderId + ")");
            String insertOrderQuery = "INSERT INTO Orders (OrderID, UserID, OrderDate, TotalAmount) VALUES (?, ?, ?, ?)";
            orderStmt = conn.prepareStatement(insertOrderQuery); orderStmt.setString(1, orderId); orderStmt.setString(2, userId);
            orderStmt.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now())); orderStmt.setDouble(4, totalAmount); orderStmt.executeUpdate();
            String insertDetailQuery = "INSERT INTO OrderDetails (OrderDetailID, OrderID, ProductID, Quantity, Price) VALUES (?, ?, ?, ?, ?)";
            detailStmt = conn.prepareStatement(insertDetailQuery);
            String updateStockQuery = "UPDATE Products SET Stock = Stock - ? WHERE ProductID = ? AND Stock >= ?";
            updateStockStmt = conn.prepareStatement(updateStockQuery);
            System.out.println("  Preparing batch operations...");
            for (CartItem item : cartItems) {
                Product product = item.getProduct(); if (product == null) { throw new SQLException("Invalid cart item (null product)"); }
                String productId = product.getProductId(); int quantityOrdered = item.getQuantity();
                detailStmt.setString(1, IdGenerator.generateOrderDetailId()); detailStmt.setString(2, orderId); detailStmt.setString(3, productId);
                detailStmt.setInt(4, quantityOrdered); detailStmt.setDouble(5, product.getPrice()); detailStmt.addBatch();
                updateStockStmt.setInt(1, quantityOrdered); updateStockStmt.setString(2, productId); updateStockStmt.setInt(3, quantityOrdered); updateStockStmt.addBatch();
            }
            System.out.println("  Executing details batch..."); detailStmt.executeBatch();
            System.out.println("  Executing stock batch..."); int[] stockResult = updateStockStmt.executeBatch();
            for (int i = 0; i < stockResult.length; i++) {
                if (stockResult[i] == 0 || stockResult[i] == Statement.EXECUTE_FAILED) {
                    CartItem failedItem = cartItems.get(i); conn.rollback();
                    String errorMsg = String.format("Stock level changed for '%s'. Order cancelled.", failedItem.getProductName());
                    System.err.println(errorMsg); throw new NoQuantityLeftException(errorMsg + " Review cart and try again.");
                }
            } System.out.println("  Stock updates verified.");
            System.out.println("  Clearing cart..."); cartManager.clearCart(userId); System.out.println("  Cart cleared.");
            conn.commit(); System.out.println("Order " + orderId + " placed and committed."); return orderId;
        } catch (SQLException | NoQuantityLeftException | IllegalArgumentException e) {
            if (conn != null) { try { conn.rollback(); } catch (SQLException exRb) { System.err.println("FATAL Rollback failed: " + exRb.getMessage()); } }
            System.err.println("Error placing order: " + e.getMessage()); throw e;
        } finally {
            if (orderStmt != null) try { orderStmt.close(); } catch (SQLException ignored) {}
            if (detailStmt != null) try { detailStmt.close(); } catch (SQLException ignored) {}
            if (updateStockStmt != null) try { updateStockStmt.close(); } catch (SQLException ignored) {}
            // Do NOT reset autocommit here
        }
    }

    public Order getOrderById(String orderId) throws SQLException, IllegalArgumentException {
        // (Code from previous correct version - unchanged)
        if (orderId == null || orderId.trim().isEmpty()) throw new IllegalArgumentException("Order ID required.");
        Order order = null;
        String sql = "SELECT o.*, u.FullName FROM Orders o LEFT JOIN Users u ON o.UserID = u.UserID WHERE o.OrderID = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, orderId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                String customerName = rs.getString("FullName"); if (customerName == null) customerName = "(User Deleted)";
                order = new Order(rs.getString("OrderID"), rs.getString("UserID"), customerName, rs.getTimestamp("OrderDate").toLocalDateTime(), rs.getDouble("TotalAmount"));
                try { order.setOrderDetails(getOrderDetails(orderId)); } catch (SQLException detailError) { System.err.println("Warn: Failed fetch details OrderID " + orderId + ": " + detailError.getMessage());}
            }
             rs.close();
        } catch (SQLException e) { System.err.println("Error fetch order ID '" + orderId + "': " + e.getMessage()); throw e; } return order;
    }

    public List<Order> getAllOrders() throws SQLException {
        // (Code from previous correct version - unchanged)
        List<Order> orders = new ArrayList<>();
        String sql = "SELECT o.*, u.FullName FROM Orders o LEFT JOIN Users u ON o.UserID = u.UserID ORDER BY o.OrderDate DESC";
        try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String customerName = rs.getString("FullName"); if (customerName == null) customerName = "(User Deleted)";
                Order order = new Order(rs.getString("OrderID"), rs.getString("UserID"), customerName, rs.getTimestamp("OrderDate").toLocalDateTime(), rs.getDouble("TotalAmount"));
                 try { order.setOrderDetails(getOrderDetails(order.getOrderId())); } catch (SQLException detailError) { System.err.println("Warn: Failed fetch details OrderID " + order.getOrderId() + ": " + detailError.getMessage()); }
                orders.add(order);
            }
        } catch (SQLException e) { System.err.println("Error fetch all orders: " + e.getMessage()); throw e; } return orders;
    }

    /**
     * Retrieves all orders placed by a specific user. Includes details.
     * @param userId The ID of the user whose orders are requested.
     * @return A List of Order objects for the specified user, ordered by date descending.
     * @throws SQLException If a database error occurs.
     * @throws IllegalArgumentException If userId is null or empty.
     */
    public List<Order> getOrdersByUserId(String userId) throws SQLException, IllegalArgumentException {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID cannot be null or empty when fetching orders.");
        }

        List<Order> orders = new ArrayList<>();
        // SQL joins Orders with Users, filters by UserID
        String sql = "SELECT o.OrderID, o.UserID, o.OrderDate, o.TotalAmount, " +
                     "u.FullName " + // Fetch user's name
                     "FROM Orders o " +
                     "LEFT JOIN Users u ON o.UserID = u.UserID " + // Use LEFT JOIN to still get orders if user deleted
                     "WHERE o.UserID = ? " +
                     "ORDER BY o.OrderDate DESC"; // Newest first

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, userId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                 String customerName = rs.getString("FullName");
                 if (customerName == null) customerName = "(User N/A)"; // Name might be null if LEFT JOIN didn't match
                Order order = new Order(
                    rs.getString("OrderID"),
                    rs.getString("UserID"),
                    customerName,
                    rs.getTimestamp("OrderDate").toLocalDateTime(),
                    rs.getDouble("TotalAmount")
                );
                // Fetch details for each order
                 try {
                    order.setOrderDetails(getOrderDetails(order.getOrderId()));
                 } catch (SQLException detailError) {
                    System.err.println("Warning: Failed to fetch details for User OrderID " + order.getOrderId() + ": " + detailError.getMessage());
                 }
                orders.add(order);
            }
             rs.close();
        } catch (SQLException e) {
            System.err.println("Error fetching orders for UserID '" + userId + "': " + e.getMessage());
            throw e;
        }
        return orders;
    }


    private List<OrderDetail> getOrderDetails(String orderId) throws SQLException {
        // (Code from previous correct version - unchanged)
         List<OrderDetail> details = new ArrayList<>();
         String sql = "SELECT od.*, p.Name AS ProductName FROM OrderDetails od LEFT JOIN Products p ON od.ProductID = p.ProductID WHERE od.OrderID = ?";
         try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, orderId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                String productName = rs.getString("ProductName");
                 if (productName == null && rs.getString("ProductID") != null) productName = "(Product Deleted)";
                 else if (productName == null && rs.getString("ProductID") == null) productName = "(Product Unknown)";
                OrderDetail detail = new OrderDetail(rs.getString("OrderDetailID"), rs.getString("OrderID"), rs.getString("ProductID"), productName, rs.getInt("Quantity"), rs.getDouble("Price"));
                details.add(detail);
            }
             rs.close();
        } catch (SQLException e) { System.err.println("Error fetch details OrderID '" + orderId + "': " + e.getMessage()); throw e; } return details;
    }

    private void validateStockAvailability(Connection conn, List<CartItem> cartItems)
            throws SQLException, NoQuantityLeftException {
        // (Code from previous correct version - unchanged)
        String checkStockQuery = "SELECT Name, Stock FROM Products WHERE ProductID = ?";
        try (PreparedStatement checkStmt = conn.prepareStatement(checkStockQuery)) {
            for (CartItem item : cartItems) {
                if (item.getProduct() == null) throw new SQLException("Invalid cart item: Missing product details.");
                String productId = item.getProduct().getProductId(); int requestedQuantity = item.getQuantity();
                checkStmt.setString(1, productId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next()) {
                        int availableStock = rs.getInt("Stock"); String productName = rs.getString("Name");
                        if (availableStock < requestedQuantity) { System.err.println("Stock FAIL " + productName + ". Req: " + requestedQuantity + ", Avail: " + availableStock); throw new NoQuantityLeftException("Insufficient stock for '" + productName + "'. Only " + availableStock + " avail."); }
                    } else { System.err.println("Stock FAIL: Product ID " + productId + " not found."); throw new SQLException("Product '" + item.getProductName() + "' no longer available. Remove from cart."); }
                }
            }
        }
    }
}