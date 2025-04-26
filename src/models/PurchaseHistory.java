package models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Represents a record of a completed purchase, linking a User to an Order.
 * Corresponds to a row in the PurchaseHistory database table.
 * This table primarily serves as a historical log or a quick lookup for a user's past orders.
 */
public class PurchaseHistory {
    private String historyId;      // Primary key for the PurchaseHistory table (e.g., HST_XYZ)
    private String userId;         // Foreign key to the Users table (who made the purchase)
    private String orderId;        // Foreign key to the Orders table (the order purchased)
    private LocalDateTime purchaseDate; // Timestamp when the purchase record was created (usually same as order date)

    // Formatter for consistent date/time output
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Constructs a PurchaseHistory object.
     *
     * @param historyId    The unique ID for this history record.
     * @param userId       The ID of the user associated with the purchase. Can be null if user deleted.
     * @param orderId      The ID of the order associated with the purchase.
     * @param purchaseDate The date and time the purchase record was logged. Defaults to now if null.
     */
    public PurchaseHistory(String historyId, String userId, String orderId, LocalDateTime purchaseDate) {
        // Validate required IDs
        if (historyId == null || historyId.trim().isEmpty())
            throw new IllegalArgumentException("History ID cannot be null or empty.");
        if (orderId == null || orderId.trim().isEmpty())
            throw new IllegalArgumentException("Order ID cannot be null or empty for Purchase History.");
        // User ID can be null depending on FK constraints (ON DELETE SET NULL)

        this.historyId = historyId;
        this.userId = userId;
        this.orderId = orderId;
        this.purchaseDate = (purchaseDate != null) ? purchaseDate : LocalDateTime.now();
    }

    // --- Getters ---
    public String getHistoryId() { return historyId; }
    public String getUserId() { return userId; }
    public String getOrderId() { return orderId; }
    public LocalDateTime getPurchaseDate() { return purchaseDate; }

    // --- Setters (Generally less common for a history record) ---
    public void setHistoryId(String historyId) {
        if (historyId == null || historyId.trim().isEmpty())
             throw new IllegalArgumentException("History ID cannot be set to null or empty.");
        this.historyId = historyId;
    }
    public void setUserId(String userId) { this.userId = userId; } // Allow setting null
    public void setOrderId(String orderId) {
        if (orderId == null || orderId.trim().isEmpty())
             throw new IllegalArgumentException("Order ID cannot be set to null or empty.");
        this.orderId = orderId;
    }
    public void setPurchaseDate(LocalDateTime purchaseDate) { this.purchaseDate = purchaseDate; }

    // --- Overrides ---
    @Override
    public String toString() {
        return "PurchaseHistory{" +
               "historyId='" + historyId + '\'' +
               ", userId='" + (userId != null ? userId : "N/A") + '\'' +
               ", orderId='" + orderId + '\'' +
               ", purchaseDate=" + (purchaseDate != null ? purchaseDate.format(DATE_TIME_FORMATTER) : "N/A") +
               '}';
    }

    /**
     * Checks for equality based on the historyId.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PurchaseHistory that = (PurchaseHistory) o;
        return Objects.equals(historyId, that.historyId);
    }

    /**
     * Generates a hash code based on the historyId.
     */
    @Override
    public int hashCode() {
        return Objects.hash(historyId);
    }
}