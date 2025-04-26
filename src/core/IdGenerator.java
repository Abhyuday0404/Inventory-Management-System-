package core; // Moved to core package

import java.util.UUID;

/**
 * Utility class for generating unique IDs for various application entities.
 * Uses a prefix combined with a portion of a random UUID.
 */
public class IdGenerator {

    /**
     * Generates a unique ID string with a specified prefix.
     * The generated ID includes the prefix, an underscore, and the first 8 characters
     * (uppercased) of a randomly generated UUID.
     * Example: generateId("USR") might return "USR_A1B2C3D4".
     *
     * @param prefix A short, uppercase string indicating the entity type (e.g., "PROD", "ORD").
     * @return A unique ID string.
     */
    public static String generateId(String prefix) {
        // Ensure prefix is not null and reasonably short
        String safePrefix = (prefix == null) ? "ID" : prefix.trim().toUpperCase();
        // Generate a random UUID and take the first 8 characters
        String uuidPart = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return safePrefix + "_" + uuidPart;
    }

    // --- Convenience methods for specific entity types ---

    public static String generateUserId() {
        return generateId("USR");
    }

    /** Renamed from generateMedicineId */
    public static String generateProductId() {
        return generateId("PROD");
    }

    public static String generateCategoryId() {
        return generateId("CAT");
    }

    public static String generateCartId() {
        // Cart items are often transient or identified by UserID+ProductID,
        // but a unique ID per row can be useful.
        return generateId("CRT");
    }

    public static String generateOrderId() {
        return generateId("ORD");
    }

    public static String generateOrderDetailId() {
        return generateId("ODT");
    }

    public static String generatePaymentId() {
        return generateId("PAY");
    }

    public static String generateHistoryId() {
        return generateId("HST");
    }

    public static String generateFeedbackId() {
        return generateId("FBK");
    }

    public static String generateAdminId() {
        // Used for the primary key in the Admins table (separate from UserID)
        return generateId("ADM");
    }

    // Prevent instantiation
    private IdGenerator() {}
}