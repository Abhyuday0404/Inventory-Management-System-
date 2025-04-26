package managers;

import models.Feedback;
import db.DatabaseConnection;
import core.IdGenerator;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages feedback operations, including adding feedback for products
 * and retrieving feedback for display.
 */
public class FeedbackManager {
    private Connection connection; // Use the shared connection
    private String currentUserId; // Tracks the currently logged-in user for adding feedback

    /**
     * Constructs a FeedbackManager.
     * @throws SQLException If obtaining the database connection fails.
     */
    public FeedbackManager() throws SQLException {
        // Assumes DatabaseConnection is initialized and provides a valid connection
        this.connection = DatabaseConnection.getConnection();
    }

    /**
     * Sets the current user context. Required before adding feedback.
     * @param userId The ID of the user currently logged in.
     */
    public void setCurrentUser(String userId) {
        this.currentUserId = userId;
        System.out.println("FeedbackManager context set for UserID: " + userId);
    }

    /**
     * Adds feedback submitted by the current user for a specific product.
     *
     * @param productId The ID of the product receiving feedback.
     * @param rating    The rating given (1-5).
     * @param comment   The user's textual comment (can be empty or null).
     * @throws SQLException If a database error occurs or required parameters are invalid.
     * @throws IllegalArgumentException If productId is invalid, rating is out of range, or user is not set.
     */
    public void addFeedback(String productId, int rating, String comment)
            throws SQLException, IllegalArgumentException {

        if (currentUserId == null) {
            throw new IllegalArgumentException("User must be logged in to leave feedback.");
        }
        if (productId == null || productId.trim().isEmpty()) {
            throw new IllegalArgumentException("Product ID cannot be empty when adding feedback.");
        }
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be an integer between 1 and 5.");
        }
        // Allow null or empty comments

        // SQL includes ProductID
        String sql = "INSERT INTO Feedback (FeedbackID, UserID, ProductID, Message, Rating, Timestamp) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, IdGenerator.generateFeedbackId());
            pstmt.setString(2, currentUserId);
            pstmt.setString(3, productId);
            // Handle potentially null comment gracefully for the database
            if (comment != null && !comment.trim().isEmpty()) {
                pstmt.setString(4, comment.trim());
            } else {
                pstmt.setNull(4, Types.VARCHAR); // Store NULL if comment is empty/null
            }
            pstmt.setInt(5, rating);
            pstmt.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));

            pstmt.executeUpdate();
            System.out.println("Feedback added successfully for ProductID: " + productId + " by UserID: " + currentUserId);

        } catch (SQLException e) {
            System.err.println("Error adding feedback: " + e.getMessage());
            // Check for specific FK violations (e.g., ProductID doesn't exist)
            if (e.getMessage().toLowerCase().contains("foreign key constraint fails")) {
                 if (e.getMessage().toLowerCase().contains("productid")) {
                    throw new SQLException("Cannot add feedback: Product with ID '" + productId + "' does not exist.", e);
                 } else if (e.getMessage().toLowerCase().contains("userid")) {
                     // This shouldn't happen if currentUserId is validated, but check anyway
                     throw new SQLException("Cannot add feedback: User with ID '" + currentUserId + "' does not exist.", e);
                 }
            }
            throw e; // Re-throw other SQL exceptions
        }
    }

    /**
     * Retrieves all feedback entries for a specific product.
     * Includes the full name of the user who submitted the feedback.
     *
     * @param productId The ID of the product whose feedback is requested.
     * @return A List of Feedback objects, ordered by timestamp descending.
     * @throws SQLException If a database error occurs.
     * @throws IllegalArgumentException If productId is null or empty.
     */
    public List<Feedback> getProductFeedback(String productId) throws SQLException, IllegalArgumentException {
        if (productId == null || productId.trim().isEmpty()) {
            throw new IllegalArgumentException("Product ID cannot be empty when fetching feedback.");
        }

        List<Feedback> feedbackList = new ArrayList<>();
        // SQL joins Feedback with Users, filters by ProductID
        String sql = "SELECT f.FeedbackID, f.UserID, f.ProductID, f.Message, f.Rating, f.Timestamp, " +
                     "u.FullName " + // Get user's name
                     "FROM Feedback f " +
                     "JOIN Users u ON f.UserID = u.UserID " +
                     "WHERE f.ProductID = ? " +
                     "ORDER BY f.Timestamp DESC"; // Newest feedback first

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                Feedback feedback = mapResultSetToFeedback(rs);
                feedback.setUserName(rs.getString("FullName")); // Set the joined user name
                // Product name is not joined here, only needed for getAllFeedback maybe
                feedbackList.add(feedback);
            }
        } catch (SQLException e) {
            System.err.println("Error getting feedback for ProductID " + productId + ": " + e.getMessage());
            throw e;
        }
        return feedbackList;
    }

    /**
     * Retrieves all feedback entries from the database (Admin view).
     * Includes user names and product names for context.
     *
     * @return A List of all Feedback objects, ordered by timestamp descending.
     * @throws SQLException If a database error occurs.
     */
    public List<Feedback> getAllFeedback() throws SQLException {
        List<Feedback> feedbackList = new ArrayList<>();
        // Join Feedback with Users and Products
        String sql = "SELECT f.FeedbackID, f.UserID, f.ProductID, f.Message, f.Rating, f.Timestamp, " +
                     "u.FullName, p.Name as ProductName " + // Get user name and product name
                     "FROM Feedback f " +
                     "JOIN Users u ON f.UserID = u.UserID " +
                     "LEFT JOIN Products p ON f.ProductID = p.ProductID " + // LEFT JOIN: Keep feedback even if product is deleted
                     "ORDER BY f.Timestamp DESC"; // Newest first

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Feedback feedback = mapResultSetToFeedback(rs);
                feedback.setUserName(rs.getString("FullName"));
                // Handle potentially null product name if product was deleted
                feedback.setProductName(rs.getString("ProductName"));
                feedbackList.add(feedback);
            }
        } catch (SQLException e) {
            System.err.println("Error getting all feedback entries: " + e.getMessage());
            throw e;
        }
        return feedbackList;
    }

    /**
     * Calculates the average rating for a specific product based on submitted feedback.
     *
     * @param productId The ID of the product.
     * @return The average rating (double), or 0.0 if no ratings exist or product ID is invalid.
     * @throws SQLException If a database error occurs.
     * @throws IllegalArgumentException If productId is null or empty.
     */
    public double getAverageRating(String productId) throws SQLException, IllegalArgumentException {
        if (productId == null || productId.trim().isEmpty()) {
            throw new IllegalArgumentException("Product ID cannot be empty when calculating average rating.");
        }

        String sql = "SELECT AVG(Rating) as AverageRating FROM Feedback WHERE ProductID = ?";
        double averageRating = 0.0;

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                // AVG() returns NULL if no rows match, getDouble returns 0 for NULL
                averageRating = rs.getDouble("AverageRating");
            }
        } catch (SQLException e) {
            System.err.println("Error calculating average rating for ProductID " + productId + ": " + e.getMessage());
            throw e;
        }
        return averageRating;
    }

    /**
     * Deletes a specific feedback entry by its ID. (Admin function)
     * @param feedbackId The ID of the feedback entry to delete.
     * @return true if deletion was successful, false if feedback was not found.
     * @throws SQLException If a database error occurs.
     * @throws IllegalArgumentException If feedbackId is null or empty.
     */
    public boolean deleteFeedback(String feedbackId) throws SQLException, IllegalArgumentException {
        if (feedbackId == null || feedbackId.trim().isEmpty()) {
            throw new IllegalArgumentException("Feedback ID cannot be empty for deletion.");
        }

        String sql = "DELETE FROM Feedback WHERE FeedbackID = ?";
        int rowsAffected = 0;

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, feedbackId);
            rowsAffected = pstmt.executeUpdate();

            if (rowsAffected > 0) {
                System.out.println("Feedback (ID: " + feedbackId + ") deleted successfully.");
            } else {
                System.out.println("Feedback (ID: " + feedbackId + ") not found for deletion.");
            }
        } catch (SQLException e) {
            System.err.println("Error deleting feedback (ID: " + feedbackId + "): " + e.getMessage());
            throw e;
        }
        return rowsAffected > 0;
    }

    /**
     * Helper method to map a ResultSet row to a Feedback object.
     * Assumes the necessary columns (FeedbackID, UserID, ProductID, Message, Rating, Timestamp) are present.
     * @param rs The ResultSet positioned at the row to map.
     * @return A populated Feedback object.
     * @throws SQLException If a column is missing or a database error occurs during retrieval.
     */
    private Feedback mapResultSetToFeedback(ResultSet rs) throws SQLException {
        // Extract timestamp carefully
        Timestamp ts = rs.getTimestamp("Timestamp");
        LocalDateTime timestamp = (ts != null) ? ts.toLocalDateTime() : null; // Handle potential null timestamp

        return new Feedback(
            rs.getString("FeedbackID"),
            rs.getString("UserID"),
            rs.getString("ProductID"), // Get ProductID
            rs.getString("Message"),   // Can be null
            rs.getInt("Rating"),
            timestamp
        );
        // Note: Joined fields like UserName and ProductName are set separately after calling this.
    }

    // --- Console View Method (For potential testing or CLI version) ---
    public void viewAllFeedbackConsole() throws SQLException {
        List<Feedback> feedbackList = getAllFeedback(); // Gets feedback with User and Product names

        if (feedbackList.isEmpty()) {
            System.out.println("\nNo feedback found in the system.");
            return;
        }

        System.out.println("\n------------------------------ All Customer Feedback ------------------------------");
        // Adjusted table format
        System.out.println("+----------------------+-------------------------+-------------------------+--------+----------------------+---------------------+");
        System.out.println("| Feedback ID          | User                    | Product                 | Rating | Comment Snippet        | Date                |");
        System.out.println("+----------------------+-------------------------+-------------------------+--------+----------------------+---------------------+");

        DateTimeFormatter consoleDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        for (Feedback feedback : feedbackList) {
            String userDisplay = feedback.getUserName() != null ? feedback.getUserName() : feedback.getUserId();
            String productDisplay = feedback.getProductName() != null ? feedback.getProductName() : (feedback.getProductId() != null ? feedback.getProductId() : "(N/A)");
            String messageSnippet = feedback.getMessage() != null ? feedback.getMessage() : "";

            // Truncate for display
            if (userDisplay.length() > 23) userDisplay = userDisplay.substring(0, 20) + "...";
            if (productDisplay.length() > 23) productDisplay = productDisplay.substring(0, 20) + "...";
            if (messageSnippet.length() > 20) messageSnippet = messageSnippet.substring(0, 17) + "...";
            String dateDisplay = feedback.getTimestamp() != null ? feedback.getTimestamp().format(consoleDateFormatter) : "N/A";


            System.out.printf("| %-20s | %-23s | %-23s | %-6d | %-20s | %-19s |\n",
                feedback.getFeedbackId(),
                userDisplay,
                productDisplay,
                feedback.getRating(),
                messageSnippet,
                dateDisplay
            );
        }

        System.out.println("+----------------------+-------------------------+-------------------------+--------+----------------------+---------------------+");
    }
}