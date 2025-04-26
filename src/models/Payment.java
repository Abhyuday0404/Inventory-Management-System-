package models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Represents a payment transaction associated with an Order.
 * Corresponds to a row in the Payments database table.
 */
public class Payment {
    private String paymentId;     // Primary key for the Payments table
    private String orderId;       // Foreign key linking to the associated Order
    private String paymentMethod; // Description of the payment method (e.g., "Credit Card", "PayPal")
    private String transactionId; // Optional external transaction identifier (e.g., from payment gateway)
    private LocalDateTime paymentDate; // Timestamp when the payment was recorded
    private PaymentStatus status;      // Current status of the payment

    /**
     * Defines the possible states of a payment transaction.
     */
    public enum PaymentStatus {
        PENDING,    // Payment initiated but not yet confirmed or failed.
        COMPLETED,  // Payment was successful.
        FAILED,     // Payment attempt failed.
        REFUNDED    // Payment was previously completed but has been refunded.
    }

    // Formatter for consistent date/time output
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Constructs a Payment object.
     *
     * @param paymentId     The unique ID for this payment record.
     * @param orderId       The ID of the order this payment relates to.
     * @param paymentMethod The method used for payment.
     * @param transactionId An optional external transaction reference ID.
     * @param paymentDate   The date and time the payment was processed/recorded.
     * @param status        The current status of the payment.
     */
    public Payment(String paymentId, String orderId, String paymentMethod,
                   String transactionId, LocalDateTime paymentDate, PaymentStatus status) {
        // Validate essential IDs
        if (paymentId == null || paymentId.trim().isEmpty())
            throw new IllegalArgumentException("Payment ID cannot be null or empty.");
        if (orderId == null || orderId.trim().isEmpty())
            throw new IllegalArgumentException("Order ID cannot be null or empty.");
        if (paymentMethod == null || paymentMethod.trim().isEmpty())
            throw new IllegalArgumentException("Payment Method cannot be null or empty.");


        this.paymentId = paymentId;
        this.orderId = orderId;
        this.paymentMethod = paymentMethod;
        this.transactionId = transactionId; // Allow null transaction ID
        // Default timestamp and status if null provided
        this.paymentDate = (paymentDate != null) ? paymentDate : LocalDateTime.now();
        this.status = (status != null) ? status : PaymentStatus.PENDING; // Sensible default
    }

    // --- Getters ---
    public String getPaymentId() { return paymentId; }
    public String getOrderId() { return orderId; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getTransactionId() { return transactionId; }
    public LocalDateTime getPaymentDate() { return paymentDate; }
    public PaymentStatus getStatus() { return status; }

    // --- Setters ---
    // Setters might be restricted depending on whether payments are considered immutable after creation.
    public void setPaymentId(String paymentId) { this.paymentId = paymentId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    public void setPaymentDate(LocalDateTime paymentDate) { this.paymentDate = paymentDate; }
    public void setStatus(PaymentStatus status) { this.status = status; }

    // --- Overrides ---
    @Override
    public String toString() {
        return String.format("Payment{ID=%s, OrdID=%s, Meth=%s, TxID=%s, Date=%s, Stat=%s}",
                paymentId, orderId, paymentMethod,
                (transactionId != null ? transactionId : "N/A"),
                (paymentDate != null ? paymentDate.format(DATE_TIME_FORMATTER) : "N/A"),
                status);
    }

    /**
     * Checks for equality based on the paymentId.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Payment payment = (Payment) o;
        return Objects.equals(paymentId, payment.paymentId);
    }

    /**
     * Generates a hash code based on the paymentId.
     */
    @Override
    public int hashCode() {
        return Objects.hash(paymentId);
    }
}