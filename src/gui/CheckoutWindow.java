package gui;

import core.TechTroveTheme;
import models.CartItem;
import models.Product;
import managers.OrderManager;
import managers.CartManager;
import exceptions.NoQuantityLeftException;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.List;

/**
 * A modal dialog window presented to the user to review their cart items
 * and confirm placing the order.
 */
public class CheckoutWindow extends JDialog {

    private final List<CartItem> cartItems;
    private final String userId;
    private JTextArea billArea;
    private final double totalAmount;
    private final CartManager cartManager;
    private final OrderManager orderManager;
    private boolean orderConfirmed = false;

    // Scroll pane reference for theming
    private JScrollPane billScrollPane;

    /**
     * Creates the Checkout Window.
     * @param parent The parent frame (used for modality and positioning).
     * @param userId The ID of the user placing the order.
     * @param items  The list of CartItem objects to display and process.
     */
    public CheckoutWindow(Frame parent, String userId, List<CartItem> items) {
        super(parent, "Confirm Your Order - TechTrove", true);
        this.cartItems = items;
        this.userId = userId;
        this.totalAmount = calculateTotal();

        OrderManager tempOrderManager = null;
        CartManager tempCartManager = null;
        try {
            tempOrderManager = new OrderManager();
            tempCartManager = new CartManager();
            tempOrderManager.setCurrentUser(userId);
            tempCartManager.setCurrentUser(userId);
        } catch (SQLException e) {
            System.err.println("Checkout FATAL: Failed to initialize managers - " + e.getMessage());
            e.printStackTrace();
            JOptionPane.showMessageDialog(parent,
                "Error preparing checkout services.\nPlease try again later.",
                "Checkout Initialization Error", JOptionPane.ERROR_MESSAGE);
            SwingUtilities.invokeLater(this::dispose); // Close dialog as it cannot function
        }
        this.orderManager = tempOrderManager;
        this.cartManager = tempCartManager;

        if (this.orderManager != null && this.cartManager != null) {
            initComponents();
            setupLayout();
            applyTheme();
            displayBill();
            configureDialog();
            setupWindowListener();
        }
    }

    private void initComponents() {
        billArea = new JTextArea();
        billArea.setEditable(false);
        // Create scroll pane here to hold the reference
        billScrollPane = new JScrollPane(billArea);
        billScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        billScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    }

    private void setupLayout() {
        setLayout(new BorderLayout(10, 15));
        getRootPane().setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // Add the scroll pane (which contains the text area)
        add(billScrollPane, BorderLayout.CENTER);

        // Button Panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        JButton confirmButton = new JButton("Confirm & Place Order");
        JButton cancelButton = new JButton("Cancel");

        confirmButton.addActionListener(e -> confirmOrder());
        cancelButton.addActionListener(e -> {
            System.out.println("Checkout cancelled by user via Cancel button.");
            orderConfirmed = false;
            dispose();
        });

        confirmButton.setToolTipText("Finalize and submit your order.");
        cancelButton.setToolTipText("Return to the shopping cart without placing the order.");

        buttonPanel.add(confirmButton);
        buttonPanel.add(cancelButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void applyTheme() {
        getContentPane().setBackground(TechTroveTheme.BACKGROUND_COLOR);

        billArea.setFont(TechTroveTheme.MONOSPACED_FONT);
        billArea.setBackground(TechTroveTheme.INPUT_BACKGROUND);
        billArea.setForeground(TechTroveTheme.TEXT_COLOR);
        billArea.setMargin(new Insets(8, 10, 8, 10));

        // Theme scroll pane using the stored reference
        billScrollPane.setBorder(TechTroveTheme.SCROLL_PANE_BORDER);
        billScrollPane.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);

        // Theme Button Panel and Buttons
        JPanel buttonPanel = (JPanel) getContentPane().getComponent(1);
        buttonPanel.setOpaque(false);

        for (Component comp : buttonPanel.getComponents()) {
            if (comp instanceof JButton) {
                JButton button = (JButton) comp;
                button.setFont(TechTroveTheme.BUTTON_FONT);
                button.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
                button.setFocusPainted(false);
                button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                button.setBorder(TechTroveTheme.BUTTON_PADDING);

                if (button.getText().contains("Confirm")) {
                    button.setBackground(TechTroveTheme.SUCCESS_COLOR);
                } else {
                    button.setBackground(TechTroveTheme.SECONDARY_COLOR);
                }
            }
        }
    }

    private double calculateTotal() {
        if (cartItems == null) return 0.0;
        return cartItems.stream()
                .filter(item -> item != null && item.getProduct() != null)
                .mapToDouble(item -> item.getQuantity() * item.getProduct().getPrice())
                .sum();
    }

    /** Helper method to repeat a character N times (Java 8 compatible) */
    private String repeatChar(char c, int times) {
        if (times <= 0) return "";
        StringBuilder sb = new StringBuilder(times);
        for (int i = 0; i < times; i++) {
            sb.append(c);
        }
        return sb.toString();
    }

    private void displayBill() {
        if (cartItems == null || cartItems.isEmpty()) {
            billArea.setText("\n   Cannot proceed: Your shopping cart is empty.");
            billArea.setForeground(TechTroveTheme.ERROR_COLOR);
            findButton("Confirm").setEnabled(false);
            return;
        }

        StringBuilder bill = new StringBuilder();
        int billWidth = 50; // Define width for separators
        String border = repeatChar('=', billWidth) + "\n"; // Use helper method
        bill.append(border);
        bill.append("           TECHTROVE - ORDER SUMMARY           \n"); // Adjust centering if needed
        bill.append(border).append("\n");
        bill.append(String.format(" %-28s | %3s | %11s\n", "Product", "Qty", "Subtotal"));
        String itemSeparator = repeatChar('-', billWidth) + "\n"; // Use helper method
        bill.append(itemSeparator);

        for (CartItem item : cartItems) {
            Product product = item.getProduct();
            if (product == null) {
                bill.append(String.format(" %-28s | --- | -----------\n", "(Error: Product details missing)"));
                continue;
            }
            String productName = product.getName();
            if (productName.length() > 27) productName = productName.substring(0, 25) + "..";
            int quantity = item.getQuantity();
            double subtotal = item.getSubtotal(); // Use CartItem's subtotal calculation

            bill.append(String.format(" %-28s | %3d | ₹%10.2f\n", productName, quantity, subtotal));
        }

        bill.append(itemSeparator);
        // Adjust spacing for total alignment based on billWidth
        int totalLabelPadding = billWidth - 14 - 11; // width - "TOTAL: ".length() - formatted amount width
        bill.append(String.format(" %" + totalLabelPadding + "s: ₹%11.2f\n", "TOTAL", totalAmount));
        bill.append(border);
        bill.append("\nPlease review your order and click 'Confirm & Place Order'.");

        billArea.setText(bill.toString());
        billArea.setCaretPosition(0);
        billArea.setForeground(TechTroveTheme.TEXT_COLOR);

        findButton("Confirm").setEnabled(true);
    }

    private void confirmOrder() {
        System.out.println("Confirm Order button clicked for UserID: " + userId);
        if (cartItems == null || cartItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Your cart is empty.", "Empty Cart", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (orderManager == null || cartManager == null) {
            JOptionPane.showMessageDialog(this, "Checkout service is currently unavailable.", "Service Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(this,
                "Ready to place this order?\nTotal Amount: ₹" + String.format("%.2f", totalAmount),
                "Final Order Confirmation", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

        if (confirmation != JOptionPane.YES_OPTION) {
            System.out.println("Order placement cancelled by user.");
            return;
        }

        findButton("Confirm").setEnabled(false);
        findButton("Cancel").setEnabled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        SwingWorker<String, Void> orderWorker = new SwingWorker<String, Void>() {
            private String orderId = null;
            private Exception error = null;

            @Override
            protected String doInBackground() throws Exception {
                try {
                    orderId = orderManager.placeOrder(userId, cartItems, totalAmount);
                    return orderId;
                } catch (NoQuantityLeftException | SQLException e) {
                    error = e; return null;
                } catch (Exception e) { error = e; return null; }
            }

            @Override
            protected void done() {
                findButton("Confirm").setEnabled(true);
                findButton("Cancel").setEnabled(true);
                setCursor(Cursor.getDefaultCursor());

                try {
                    String resultOrderId = get();
                    if (resultOrderId != null) {
                        orderConfirmed = true;
                        System.out.println("Order placed successfully. Order ID: " + resultOrderId);
                        JOptionPane.showMessageDialog(CheckoutWindow.this,
                            "Order placed successfully!\nYour Order ID is: " + resultOrderId + "\nThank you for shopping with TechTrove!",
                            "Order Confirmed", JOptionPane.INFORMATION_MESSAGE);
                        dispose();
                    } else {
                        orderConfirmed = false;
                        String errorMessage = "Error placing order.";
                        if (error instanceof NoQuantityLeftException) {
                            errorMessage = error.getMessage();
                            JOptionPane.showMessageDialog(CheckoutWindow.this, errorMessage, "Stock Unavailable", JOptionPane.WARNING_MESSAGE);
                        } else if (error instanceof SQLException) {
                            errorMessage = "A database error occurred. Please try again.";
                            System.err.println("Order SQLException: " + error.getMessage()); error.printStackTrace();
                            JOptionPane.showMessageDialog(CheckoutWindow.this, errorMessage + "\nDetails: " + error.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                        } else if (error != null) {
                            errorMessage = "An unexpected error occurred: " + error.getMessage();
                            System.err.println("Order Unexpected Error: " + error.getMessage()); error.printStackTrace();
                            JOptionPane.showMessageDialog(CheckoutWindow.this, errorMessage, "Order Error", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                } catch (Exception e) {
                    orderConfirmed = false;
                    System.err.println("Error processing order result: " + e.getMessage()); e.printStackTrace();
                    JOptionPane.showMessageDialog(CheckoutWindow.this, "An error occurred while finalizing the order.", "Processing Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        orderWorker.execute();
    }

    private void configureDialog() {
        setMinimumSize(new Dimension(500, 450));
        setSize(550, 550);
        setLocationRelativeTo(getParent());
        setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE); // Use custom listener
    }

    private void setupWindowListener() {
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent windowEvent) {
                if (!orderConfirmed) {
                    System.out.println("Checkout window closed by user ('X' button).");
                    dispose();
                } else { dispose(); }
            }
        });
    }

    public boolean isOrderConfirmed() { return orderConfirmed; }

    private JButton findButton(String buttonText) {
         // Assuming button panel is the second component added in BorderLayout.SOUTH
         if (getContentPane().getComponentCount() > 1 && getContentPane().getComponent(1) instanceof JPanel) {
             JPanel buttonPanel = (JPanel) getContentPane().getComponent(1);
             for (Component comp : buttonPanel.getComponents()) {
                 if (comp instanceof JButton && ((JButton) comp).getText().contains(buttonText)) {
                     return (JButton) comp;
                 }
             }
         }
         System.err.println("Warning: Could not find button with text containing: " + buttonText); // Log if not found
         return null; // Return null if not found
    }
}