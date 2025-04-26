package gui;

import core.TechTroveTheme;
import models.Order;
import models.OrderDetail;
import models.Product;
import managers.FeedbackManager;
import managers.OrderManager;
import managers.ProductManager;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import java.util.ArrayList; // <<< IMPORT ADDED
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Objects;
import java.util.Comparator;
import java.util.stream.Stream; // <<< IMPORT ADD

/**
 * JPanel allowing users to submit feedback for products they have ordered.
 */
public class UserFeedbackPanel extends JPanel {

    private String userId;
    private FeedbackManager feedbackManager;
    private OrderManager orderManager;
    private ProductManager productManager;

    private JComboBox<ProductSelectionItem> productComboBox;
    private JTextArea commentArea;
    private ButtonGroup ratingGroup;
    private JRadioButton[] ratingButtons;
    private JButton submitButton;
    private JLabel statusLabel;

    /** Represents an item in the product selection dropdown. */
    private static class ProductSelectionItem {
        private String productId;
        private String displayValue;
        public ProductSelectionItem(String productId, String displayValue) { this.productId = productId; this.displayValue = displayValue; }
        public String getProductId() { return productId; }
        public String getDisplayValue() { return displayValue; }
        @Override public String toString() { return displayValue; } // Text shown in JComboBox
        // Optional: equals/hashCode if needed for comparisons
        @Override public boolean equals(Object o) { if (this == o) return true; if (o == null || getClass() != o.getClass()) return false; ProductSelectionItem that = (ProductSelectionItem) o; return Objects.equals(productId, that.productId); }
        @Override public int hashCode() { return Objects.hash(productId); }
    }

    public UserFeedbackPanel(String userId) {
        this.userId = userId;
        try {
            feedbackManager = new FeedbackManager(); feedbackManager.setCurrentUser(userId);
            orderManager = new OrderManager();
            productManager = new ProductManager();
        } catch (SQLException e) {
            System.err.println("Error initializing managers for Feedback Panel: " + e.getMessage());
            setupErrorUI("Feedback service unavailable."); return;
        } catch (Exception e) {
             System.err.println("Unexpected error initializing Feedback Panel: " + e.getMessage());
             e.printStackTrace(); setupErrorUI("Unexpected error initializing feedback."); return;
        }
        initComponents(); setupLayout(); applyTheme(); setupListeners(); loadOrderedProducts();
    }

     private void setupErrorUI(String errorMessage) {
        removeAll(); setLayout(new BorderLayout());
        JLabel errorLabel = new JLabel(errorMessage, SwingConstants.CENTER);
        errorLabel.setFont(TechTroveTheme.SUBHEADER_FONT); errorLabel.setForeground(TechTroveTheme.ERROR_COLOR);
        add(errorLabel, BorderLayout.CENTER); revalidate(); repaint();
    }

    private void initComponents() {
        productComboBox = new JComboBox<>(); commentArea = new JTextArea(5, 30);
        commentArea.setLineWrap(true); commentArea.setWrapStyleWord(true);
        ratingGroup = new ButtonGroup(); ratingButtons = new JRadioButton[5];
        for (int i = 0; i < 5; i++) {
            ratingButtons[i] = new JRadioButton(String.valueOf(i + 1));
            ratingButtons[i].setActionCommand(String.valueOf(i + 1)); ratingGroup.add(ratingButtons[i]);
        }
        submitButton = new JButton("Submit Feedback"); statusLabel = new JLabel(" ", SwingConstants.CENTER);
        productComboBox.setToolTipText("Select a product you have ordered to review.");
        commentArea.setToolTipText("Enter comments about the selected product.");
        submitButton.setToolTipText("Submit your rating and comments.");
    }

    private void setupLayout() {
        setLayout(new GridBagLayout()); setBorder(TechTroveTheme.PANEL_PADDING);
        GridBagConstraints gbc = new GridBagConstraints(); gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.WEST; gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2; gbc.fill = GridBagConstraints.NONE; add(new JLabel("Select Product to Review:"), gbc);
        gbc.gridy = 1; gbc.gridwidth = 2; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0; add(productComboBox, gbc); gbc.weightx = 0.0;
        gbc.gridy = 2; gbc.gridwidth = 2; gbc.fill = GridBagConstraints.NONE; add(new JLabel("Your Rating (1=Poor, 5=Excellent):"), gbc);
        gbc.gridy = 3; gbc.gridwidth = 1; gbc.fill = GridBagConstraints.NONE;
        JPanel ratingPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        for (JRadioButton button : ratingButtons) { ratingPanel.add(button); }
        gbc.gridx = 0; gbc.gridwidth = 2; add(ratingPanel, gbc);
        gbc.gridy = 4; gbc.gridwidth = 2; gbc.fill = GridBagConstraints.NONE; add(new JLabel("Comments:"), gbc);
        gbc.gridy = 5; gbc.gridwidth = 2; gbc.fill = GridBagConstraints.BOTH; gbc.weightx = 1.0; gbc.weighty = 1.0;
        JScrollPane commentScrollPane = new JScrollPane(commentArea); commentScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED); add(commentScrollPane, gbc);
        gbc.weightx = 0.0; gbc.weighty = 0.0;
        gbc.gridy = 6; gbc.gridwidth = 2; gbc.fill = GridBagConstraints.NONE; gbc.anchor = GridBagConstraints.CENTER; add(submitButton, gbc);
        gbc.gridy = 7; gbc.gridwidth = 2; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.anchor = GridBagConstraints.CENTER; add(statusLabel, gbc);
    }

    private void applyTheme() {
        this.setBackground(TechTroveTheme.BACKGROUND_COLOR);
        for (Component comp : getComponents()) {
            if (comp instanceof JLabel) { ((JLabel) comp).setFont(TechTroveTheme.BODY_FONT); ((JLabel) comp).setForeground(TechTroveTheme.TEXT_COLOR); }
            else if (comp instanceof JScrollPane) {
                 JScrollPane scroll = (JScrollPane) comp; scroll.setBorder(TechTroveTheme.SCROLL_PANE_BORDER); scroll.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);
                 if (scroll.getViewport().getView() instanceof JTextArea) {
                     JTextArea area = (JTextArea)scroll.getViewport().getView(); area.setBackground(TechTroveTheme.INPUT_BACKGROUND); area.setForeground(TechTroveTheme.TEXT_COLOR); area.setFont(TechTroveTheme.BODY_FONT);
                     area.setBorder(BorderFactory.createEmptyBorder(5,5,5,5)); area.setCaretColor(TechTroveTheme.PRIMARY_COLOR);
                 }
            } else if (comp instanceof JComboBox) { ((JComboBox<?>) comp).setBackground(TechTroveTheme.INPUT_BACKGROUND); ((JComboBox<?>) comp).setForeground(TechTroveTheme.TEXT_COLOR); ((JComboBox<?>) comp).setFont(TechTroveTheme.BODY_FONT); }
            else if (comp instanceof JButton) { JButton btn = (JButton) comp; btn.setFont(TechTroveTheme.BUTTON_FONT); btn.setBackground(TechTroveTheme.SUCCESS_COLOR); btn.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR); btn.setBorder(TechTroveTheme.BUTTON_PADDING); btn.setFocusPainted(false); btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); }
            else if (comp instanceof JPanel) { JPanel pnl = (JPanel) comp; pnl.setOpaque(false); for (Component radio : pnl.getComponents()) { if (radio instanceof JRadioButton) { ((JRadioButton) radio).setFont(TechTroveTheme.BODY_FONT); ((JRadioButton) radio).setForeground(TechTroveTheme.TEXT_COLOR); ((JRadioButton) radio).setOpaque(false); ((JRadioButton) radio).setFocusPainted(false); } } }
        }
        statusLabel.setFont(TechTroveTheme.SMALL_FONT);
    }

    private void setupListeners() {
        submitButton.addActionListener(e -> submitFeedback());
    }

    private void loadOrderedProducts() {
        productComboBox.removeAllItems();
        productComboBox.addItem(new ProductSelectionItem(null, "-- Select a Product --"));

        SwingWorker<List<ProductSelectionItem>, Void> worker = new SwingWorker<List<ProductSelectionItem>, Void>() {
            @Override
            protected List<ProductSelectionItem> doInBackground() throws Exception {
                List<Order> orders = orderManager.getOrdersByUserId(userId);
                // Collect unique product IDs and fetch their names
                Map<String, String> uniqueProducts = orders.stream()
                    .filter(Objects::nonNull) // Filter out null orders
                    .flatMap(order -> order.getOrderDetails() != null ? order.getOrderDetails().stream() : Stream.empty()) // Flatten details, handle null details list
                    .filter(Objects::nonNull) // Filter out null details
                    .map(OrderDetail::getProductId) // Get product IDs
                    .filter(Objects::nonNull) // Filter out null product IDs
                    .distinct()
                    .collect(Collectors.toMap(
                        (String id) -> id,        // Key mapper (explicitly typed) <<< FIX 1
                        this::fetchProductName,   // Value mapper (using helper method)
                        (name1, name2) -> name1   // Merge function (keep first)
                    ));

                List<ProductSelectionItem> items = new ArrayList<>();
                uniqueProducts.forEach((id, name) -> {
                     if(name != null && !name.contains("Error") && !name.contains("Unavailable")) { // Only add valid products
                        items.add(new ProductSelectionItem(id, name + " (ID: " + id + ")"));
                    }
                });
                 // Sort using explicit lambda <<< FIX 2
                items.sort(Comparator.comparing(item -> item.getDisplayValue()));
                return items;
            }

            private String fetchProductName(String productId) { // Make helper instance method or static
                if (productId == null) return null;
                try {
                    Product p = productManager.getProductById(productId);
                    return (p != null) ? p.getName() : "(Product Data Unavailable)";
                } catch (SQLException e) {
                    System.err.println("Error fetching product name '" + productId + "' for feedback list: " + e.getMessage());
                    return "(Error Loading Name)";
                }
            }

            @Override
            protected void done() {
                try {
                    List<ProductSelectionItem> productItems = get();
                    if (!productItems.isEmpty()) {
                         productItems.forEach(productComboBox::addItem); // Use method reference here (usually safe)
                        productComboBox.setEnabled(true); submitButton.setEnabled(true); statusLabel.setText(" ");
                    } else {
                        productComboBox.setEnabled(false); submitButton.setEnabled(false);
                        statusLabel.setText("No previously ordered products found to review.");
                        statusLabel.setForeground(TechTroveTheme.SECONDARY_COLOR);
                    }
                } catch (Exception e) {
                    System.err.println("Error loading ordered products for feedback: " + e.getMessage()); e.printStackTrace();
                    statusLabel.setText("Error loading products for review."); statusLabel.setForeground(TechTroveTheme.ERROR_COLOR);
                    productComboBox.setEnabled(false); submitButton.setEnabled(false);
                }
            }
        };
        worker.execute();
    }

    private void submitFeedback() {
        Object selectedItem = productComboBox.getSelectedItem();
        if (!(selectedItem instanceof ProductSelectionItem) || ((ProductSelectionItem) selectedItem).getProductId() == null) {
            JOptionPane.showMessageDialog(this, "Please select a product.", "Selection Required", JOptionPane.WARNING_MESSAGE); return;
        }
        String productId = ((ProductSelectionItem) selectedItem).getProductId();

        ButtonModel selectedRatingModel = ratingGroup.getSelection();
        if (selectedRatingModel == null) {
            JOptionPane.showMessageDialog(this, "Please select a rating (1-5).", "Rating Required", JOptionPane.WARNING_MESSAGE); return;
        }
        int rating = Integer.parseInt(selectedRatingModel.getActionCommand());
        String comment = commentArea.getText().trim();

        setStatus("Submitting...", false);
        submitButton.setEnabled(false); setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        SwingWorker<Boolean, Void> worker = new SwingWorker<Boolean, Void>() {
            private String errorMsg = null;
            @Override protected Boolean doInBackground() throws Exception {
                try { feedbackManager.addFeedback(productId, rating, comment); return true; }
                catch (SQLException | IllegalArgumentException e) { errorMsg = e.getMessage(); System.err.println("Error submitting feedback: " + e.getMessage()); return false; }
            }
            @Override protected void done() {
                 try {
                     boolean success = get();
                     if (success) { setStatus("Feedback submitted! Thank you.", false); productComboBox.setSelectedIndex(0); ratingGroup.clearSelection(); commentArea.setText(""); }
                     else { setStatus("Error submitting feedback: " + errorMsg, true); }
                 } catch (Exception e) { setStatus("Unexpected error during submission.", true); System.err.println("Error processing feedback result: " + e.getMessage()); e.printStackTrace(); }
                 finally { submitButton.setEnabled(true); setCursor(Cursor.getDefaultCursor()); }
            }
        };
        worker.execute();
    }

    private void setStatus(String message, boolean isError) {
        statusLabel.setText(message);
        statusLabel.setForeground(isError ? TechTroveTheme.ERROR_COLOR : TechTroveTheme.SUCCESS_COLOR);
    }
}