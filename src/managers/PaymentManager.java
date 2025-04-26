package managers;

import models.Payment;
import models.Order;
import db.DatabaseConnection;
import core.IdGenerator;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages payment processing and retrieval.
 * Currently simulates payment success but records payment details in the database.
 */
public class PaymentManager {
    private Connection connection;
    private OrderManager orderManager; // To verify order existence and amount

    // Optional: Track current user if needed for user-specific payment views/actions
    // private String currentUserId;

    /**
     * Constructs a PaymentManager.
     * @throws SQLException If obtaining the database connection or initializing OrderManager fails.
     */
    public PaymentManager() throws SQLException {
        this.connection = DatabaseConnection.getConnection();
        try {
            this.orderManager = new OrderManager();
        } catch (SQLException e) {
             System.err.println("PaymentManager FATAL: Failed to initialize OrderManager dependency.");
             throw e;
        }
    }

    /**
     * Sets the current user context if needed for other operations.
     * @param userId The ID of the currently logged-in user.
     */
    public void setCurrentUser(String userId) {
        // this.currentUserId = userId;
        // Propagate to orderManager if it needs context from here
        if (this.orderManager != null) {
            this.orderManager.setCurrentUser(userId);
        }
        System.out.println("PaymentManager context potentially set for UserID: " + userId);
    }

    /**
     * Simulates processing a payment for a given order.
     * Verifies order existence and amount, checks for existing payments,
     * and records the payment transaction (simulated as successful).
     *
     * @param orderId        The ID of the order to process payment for.
     * @param paymentMethod  The method used for payment (e.g., "Credit Card").
     * @param expectedAmount The amount expected for this payment (should match order total).
     * @return true if the payment was successfully processed and recorded, false otherwise.
     * @throws SQLException If a database error occurs, order is not found, amount mismatches, or payment already exists.
     * @throws IllegalArgumentException If orderId or paymentMethod is invalid.
     */
    public boolean processPayment(String orderId, String paymentMethod, double expectedAmount)
            throws SQLException, IllegalArgumentException {

        // --- Input Validation ---
        if (orderId == null || orderId.trim().isEmpty())
            throw new IllegalArgumentException("Order ID cannot be empty for payment processing.");
        if (paymentMethod == null || paymentMethod.trim().isEmpty())
            throw new IllegalArgumentException("Payment method cannot be empty.");
        if (expectedAmount < 0)
             throw new IllegalArgumentException("Expected payment amount cannot be negative.");

        System.out.println("Processing payment for Order ID: " + orderId + " | Method: " + paymentMethod + " | Amount: " + expectedAmount);

        // 1. Verify Order and Amount
        Order order = orderManager.getOrderById(orderId);
        if (order == null) {
            System.err.println("Payment failed: Order '" + orderId + "' not found.");
            throw new SQLException("Order with ID '" + orderId + "' not found.");
        }

        // Use a tolerance for comparing double values
        double tolerance = 0.01; // e.g., 1 cent difference allowed
        if (Math.abs(order.getTotalAmount() - expectedAmount) > tolerance) {
            String errorMsg = String.format("Payment amount mismatch for Order '%s'. Expected: %.2f, Provided: %.2f",
                                            orderId, order.getTotalAmount(), expectedAmount);
            System.err.println("Payment failed: " + errorMsg);
            throw new SQLException(errorMsg);
        }
        System.out.println("  Order amount verified.");

        // 2. Check for Existing Completed/Pending Payment for this Order
        String checkSql = "SELECT PaymentStatus FROM Payments WHERE OrderID = ?";
        try (PreparedStatement checkStmt = connection.prepareStatement(checkSql)) {
            checkStmt.setString(1, orderId);
            ResultSet rs = checkStmt.executeQuery();
            if (rs.next()) {
                String statusStr = rs.getString("PaymentStatus");
                // Prevent processing if already Completed or Pending
                if (Payment.PaymentStatus.COMPLETED.toString().equals(statusStr) ||
                    Payment.PaymentStatus.PENDING.toString().equals(statusStr)) {
                    String errorMsg = "Payment already exists for Order '" + orderId + "' with status: " + statusStr;
                    System.err.println("Payment failed: " + errorMsg);
                    throw new SQLException(errorMsg);
                }
                 // Allow processing if previous payment Failed or was Refunded
                 System.out.println("  Previous payment existed with status " + statusStr + ". Allowing new payment attempt.");
            }
            rs.close();
        } // Statement and ResultSet closed here

        // 3. Simulate Payment Processing & Record Transaction
        // In a real app, this is where you'd integrate with a payment gateway API.
        boolean paymentGatewaySuccess = true; // *** SIMULATION: Assume payment is successful ***
        String transactionId = null;
        String paymentId = null;

        Connection conn = null; // Local connection for transaction
        PreparedStatement insertStmt = null;

        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); // --- START TRANSACTION ---

            paymentId = IdGenerator.generatePaymentId();
            // Generate a more descriptive transaction ID if needed
            transactionId = generateTransactionId(paymentMethod, orderId);
            Payment.PaymentStatus finalStatus = paymentGatewaySuccess
                                                ? Payment.PaymentStatus.COMPLETED
                                                : Payment.PaymentStatus.FAILED;

            String insertSql = "INSERT INTO Payments (PaymentID, OrderID, PaymentMethod, TransactionID, " +
                               "PaymentDate, PaymentStatus) VALUES (?, ?, ?, ?, ?, ?)";
            insertStmt = conn.prepareStatement(insertSql);

            insertStmt.setString(1, paymentId);
            insertStmt.setString(2, orderId);
            insertStmt.setString(3, paymentMethod);
            insertStmt.setString(4, transactionId); // Store the generated/real Tx ID
            insertStmt.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
            insertStmt.setString(6, finalStatus.toString()); // Store enum value as string

            insertStmt.executeUpdate();

            conn.commit(); // --- COMMIT TRANSACTION ---
            System.out.println("Payment recorded successfully for Order '" + orderId + "'. Status: " + finalStatus + ", TxID: " + transactionId);
            return paymentGatewaySuccess;

        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException exRb) { System.err.println("Payment Rollback failed: " + exRb.getMessage()); }
            System.err.println("Payment processing DB error for Order '" + orderId + "': " + e.getMessage());
            e.printStackTrace(); // Log details
            // Re-throw wrapped in a more context-specific exception if desired
            throw new SQLException("Database error during payment recording: " + e.getMessage(), e);
        } finally {
            if (insertStmt != null) try { insertStmt.close(); } catch (SQLException ignored) {}
            if (conn != null) try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
            // Do NOT close shared connection
        }
    }

    /**
     * Retrieves payment details for a specific Payment ID.
     * @param paymentId The unique ID of the payment.
     * @return The Payment object if found, otherwise null.
     * @throws SQLException If a database error occurs.
     */
    public Payment getPaymentById(String paymentId) throws SQLException {
        if (paymentId == null || paymentId.trim().isEmpty()) return null;

        String sql = "SELECT * FROM Payments WHERE PaymentID = ?";
        Payment payment = null;
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, paymentId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                payment = mapResultSetToPayment(rs);
            }
            rs.close();
        } catch (SQLException e) {
            System.err.println("Error fetching payment by ID '" + paymentId + "': " + e.getMessage());
            throw e;
        }
        return payment;
    }

    /**
     * Retrieves payment details associated with a specific Order ID.
     * Assumes at most one relevant payment per order for simplicity (might need adjustment).
     * @param orderId The ID of the order.
     * @return The Payment object if found, otherwise null.
     * @throws SQLException If a database error occurs.
     */
    public Payment getPaymentByOrderId(String orderId) throws SQLException {
        if (orderId == null || orderId.trim().isEmpty()) return null;

        // Fetches the LATEST payment record for the order if multiple exist (e.g., failed then success)
        String sql = "SELECT * FROM Payments WHERE OrderID = ? ORDER BY PaymentDate DESC LIMIT 1";
        Payment payment = null;
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, orderId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                payment = mapResultSetToPayment(rs);
            }
             rs.close();
        } catch (SQLException e) {
            System.err.println("Error fetching payment by OrderID '" + orderId + "': " + e.getMessage());
            throw e;
        }
        return payment;
    }

    /**
     * Retrieves all payments made by a specific user. Requires user context to be set.
     * @param userId The ID of the user whose payments are to be retrieved.
     * @return A List of Payment objects, ordered by date descending.
     * @throws SQLException If a database error occurs.
     */
    public List<Payment> getUserPayments(String userId) throws SQLException {
         if (userId == null || userId.trim().isEmpty()) {
            System.err.println("Cannot get user payments: UserID is invalid.");
            return new ArrayList<>(); // Return empty list for invalid user ID
        }

        List<Payment> payments = new ArrayList<>();
        // SQL joins Payments with Orders to filter by UserID
        String sql = "SELECT p.* FROM Payments p " +
                     "JOIN Orders o ON p.OrderID = o.OrderID " +
                     "WHERE o.UserID = ? " +
                     "ORDER BY p.PaymentDate DESC"; // Newest first

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, userId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                payments.add(mapResultSetToPayment(rs));
            }
             rs.close();
        } catch (SQLException e) {
            System.err.println("Error fetching payments for UserID '" + userId + "': " + e.getMessage());
            throw e;
        }
        return payments;
    }

    /**
     * Retrieves all payments recorded in the system (Admin view).
     * Includes associated user and order information for context.
     *
     * @return A List of all Payment objects, ordered by date descending.
     * @throws SQLException If a database error occurs.
     */
    public List<Payment> getAllPayments() throws SQLException {
        List<Payment> payments = new ArrayList<>();
        // Join Payments with Orders and Users for comprehensive admin view
        String sql = "SELECT p.*, o.UserID, u.FullName " +
                     "FROM Payments p " +
                     "JOIN Orders o ON p.OrderID = o.OrderID " +
                     "LEFT JOIN Users u ON o.UserID = u.UserID " + // LEFT JOIN if user might be deleted
                     "ORDER BY p.PaymentDate DESC"; // Newest first

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Payment payment = mapResultSetToPayment(rs);
                // Optionally add user details to Payment object if the model supports it
                // payment.setCustomerId(rs.getString("UserID"));
                // payment.setCustomerName(rs.getString("FullName"));
                payments.add(payment);
            }
        } catch (SQLException e) {
            System.err.println("Error fetching all payments: " + e.getMessage());
            throw e;
        }
        return payments;
    }

    /**
     * Marks a completed payment as refunded. (Admin function).
     * Does not handle actual money transfer or stock adjustments (should be separate logic).
     *
     * @param paymentId The ID of the payment to refund.
     * @throws SQLException If payment is not found, not completed, or a database error occurs.
     */
    public void refundPayment(String paymentId) throws SQLException {
        if (paymentId == null || paymentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Payment ID cannot be empty for refund.");
        }
        System.out.println("Attempting to refund Payment ID: " + paymentId);

        // 1. Verify Payment exists and is COMPLETED
        Payment payment = getPaymentById(paymentId);
        if (payment == null) {
            System.err.println("Refund failed: Payment '" + paymentId + "' not found.");
            throw new SQLException("Payment not found.");
        }
        if (payment.getStatus() != Payment.PaymentStatus.COMPLETED) {
             String errorMsg = "Cannot refund payment (ID: " + paymentId + ") with current status: " + payment.getStatus();
            System.err.println("Refund failed: " + errorMsg);
            throw new SQLException(errorMsg);
        }

        // 2. Update Payment Status to REFUNDED
        String sql = "UPDATE Payments SET PaymentStatus = ? WHERE PaymentID = ?";
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); // --- START TRANSACTION ---

            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, Payment.PaymentStatus.REFUNDED.toString()); // New status
            pstmt.setString(2, paymentId);

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected == 0) {
                // Should not happen if getPaymentById worked, but check anyway
                conn.rollback(); // Rollback before throwing
                throw new SQLException("Failed to update payment '" + paymentId + "' status to REFUNDED (record may have changed).");
            }

            conn.commit(); // --- COMMIT TRANSACTION ---
            System.out.println("Payment '" + paymentId + "' status successfully updated to REFUNDED.");

            // TODO: Implement additional refund logic if needed (e.g., trigger stock return, notify accounting)

        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException exRb) { System.err.println("Refund Rollback failed: " + exRb.getMessage()); }
            System.err.println("Refund DB error for Payment '" + paymentId + "': " + e.getMessage());
            throw e; // Re-throw
        } finally {
            if (pstmt != null) try { pstmt.close(); } catch (SQLException ignored) {}
            if (conn != null) try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    // --- Helper Methods ---

    /** Maps a row from the Payments table ResultSet to a Payment object. */
    private Payment mapResultSetToPayment(ResultSet rs) throws SQLException {
        String statusStr = rs.getString("PaymentStatus");
        Payment.PaymentStatus status = Payment.PaymentStatus.PENDING; // Default if parsing fails
        try {
            status = Payment.PaymentStatus.valueOf(statusStr);
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("Warning: Invalid payment status '" + statusStr + "' found for PaymentID " + rs.getString("PaymentID") + ". Defaulting to PENDING.");
        }

        return new Payment(
            rs.getString("PaymentID"),
            rs.getString("OrderID"),
            rs.getString("PaymentMethod"),
            rs.getString("TransactionID"), // Can be null
            rs.getTimestamp("PaymentDate").toLocalDateTime(),
            status
        );
    }

    /** Generates a unique dummy transaction ID (replace with real ID from gateway). */
    private String generateTransactionId(String method, String orderId) {
        String prefix = "TXN_"; // Default prefix
        if (method != null) {
            switch (method.toUpperCase()) {
                case "CREDIT CARD": prefix = "CC_"; break;
                case "PAYPAL":      prefix = "PP_"; break;
                case "BANK":        prefix = "BK_"; break;
                // Add other common methods
            }
        }
        // Include part of order ID and timestamp for uniqueness
        String orderPart = orderId.length() > 4 ? orderId.substring(orderId.length() - 4) : orderId;
        return prefix + orderPart + "_" + System.currentTimeMillis();
    }
}