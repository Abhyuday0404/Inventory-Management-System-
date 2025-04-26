package gui;

import core.TechTroveTheme;
import models.CartItem;
import models.Product;
import managers.CartManager;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
// import javax.swing.table.TableRowSorter; // Optional: if sorting needed
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import java.util.Vector;

/**
 * JPanel for displaying and managing the user's shopping cart.
 * Shows cart items, total price, and allows removing items or proceeding to checkout.
 */
public class UserCartView extends JPanel {

    private String userId;
    private CartManager cartManager;
    private JTable cartTable;
    private DefaultTableModel tableModel;
    private JLabel totalLabel;
    private JButton checkoutButton;
    private JButton removeButton;
    private JButton clearCartButton;
    private JFrame parentFrame; // Reference to the main dashboard frame

    // Reference to scroll pane for theming
    private JScrollPane tableScrollPane;

    /**
     * Creates the User Cart View panel.
     * @param userId The ID of the currently logged-in user.
     * @param parentFrame The parent JFrame, used for modal dialog positioning.
     * @throws SQLException If the CartManager cannot be initialized.
     */
    public UserCartView(String userId, JFrame parentFrame) throws SQLException {
        this.userId = userId;
        this.parentFrame = parentFrame;

        try {
            cartManager = new CartManager();
            cartManager.setCurrentUser(userId);
        } catch (SQLException e) {
            System.err.println("FATAL: Error initializing CartManager in UserCartView: " + e.getMessage());
            throw e;
        }

        initComponents();
        setupLayout(); // Setup layout which creates scroll panes
        applyTheme();  // Apply theme after components are created
        setupListeners();
        refreshCart(); // Load initial data
    }

    /** Initializes the core Swing components for the cart view. */
    private void initComponents() {
        String[] columnNames = {"Cart ID", "Product Name", "Brand", "Price", "Quantity", "Subtotal"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        cartTable = new JTable(tableModel);
        cartTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Hide Cart ID column visually
        cartTable.getColumnModel().getColumn(0).setMinWidth(0);
        cartTable.getColumnModel().getColumn(0).setMaxWidth(0);
        cartTable.getColumnModel().getColumn(0).setPreferredWidth(0);

        totalLabel = new JLabel("Total: ₹0.00");
        checkoutButton = new JButton("Proceed to Checkout");
        removeButton = new JButton("Remove Selected Item");
        clearCartButton = new JButton("Clear Entire Cart");

        removeButton.setEnabled(false); // Requires selection

        checkoutButton.setToolTipText("Review your order and proceed to payment.");
        removeButton.setToolTipText("Remove the currently selected item from your cart.");
        clearCartButton.setToolTipText("Warning: Removes all items currently in your cart.");
        totalLabel.setToolTipText("The total calculated price for all items in your cart.");
        cartTable.setToolTipText("Your current shopping cart items. Select a row to enable removal.");
    }

    /** Configures the layout of the panel using BorderLayout. */
    private void setupLayout() {
        setLayout(new BorderLayout(10, 10));
        setBorder(TechTroveTheme.PANEL_PADDING);

        // Center: Table within its ScrollPane
        tableScrollPane = new JScrollPane(cartTable); // Assign to field

        // Bottom Panel: Total and Actions
        JPanel bottomPanel = new JPanel(new BorderLayout(20, 5));

        JPanel actionButtonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actionButtonsPanel.add(removeButton);
        actionButtonsPanel.add(clearCartButton);

        JPanel totalCheckoutPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        totalCheckoutPanel.add(totalLabel);
        totalCheckoutPanel.add(checkoutButton);

        bottomPanel.add(actionButtonsPanel, BorderLayout.WEST);
        bottomPanel.add(totalCheckoutPanel, BorderLayout.EAST);

        add(tableScrollPane, BorderLayout.CENTER); // Add scroll pane containing table
        add(bottomPanel, BorderLayout.SOUTH);
    }

    /** Applies the custom theme to the cart view components. */
    private void applyTheme() {
        this.setBackground(TechTroveTheme.BACKGROUND_COLOR);

        // Theme Table & Header
        cartTable.setBackground(TechTroveTheme.INPUT_BACKGROUND);
        cartTable.setForeground(TechTroveTheme.TEXT_COLOR);
        cartTable.setGridColor(TechTroveTheme.BORDER_COLOR);
        cartTable.setFillsViewportHeight(true);
        cartTable.setFont(TechTroveTheme.BODY_FONT);
        cartTable.setRowHeight(28);
        cartTable.setSelectionBackground(TechTroveTheme.ACCENT_COLOR);
        cartTable.setSelectionForeground(TechTroveTheme.TEXT_COLOR);

        JTableHeader header = cartTable.getTableHeader();
        header.setBackground(TechTroveTheme.PRIMARY_COLOR);
        header.setForeground(TechTroveTheme.TEXT_COLOR_LIGHT);
        header.setFont(TechTroveTheme.TABLE_HEADER_FONT);
        header.setReorderingAllowed(false);

        // Theme ScrollPane using the field reference
        tableScrollPane.setBorder(TechTroveTheme.SCROLL_PANE_BORDER);
        tableScrollPane.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);

        // Theme Bottom Panels
        JPanel bottomP = (JPanel) getComponent(1);
        bottomP.setOpaque(false);
        ((JPanel)bottomP.getComponent(0)).setOpaque(false); // Action buttons panel
        ((JPanel)bottomP.getComponent(1)).setOpaque(false); // Total/checkout panel

        // Theme Labels and Buttons
        totalLabel.setFont(TechTroveTheme.SUBHEADER_FONT);
        totalLabel.setForeground(TechTroveTheme.TEXT_COLOR);

        JButton[] buttons = {checkoutButton, removeButton, clearCartButton};
        for (JButton btn : buttons) {
            btn.setFont(TechTroveTheme.BUTTON_FONT);
            btn.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.setBorder(TechTroveTheme.BUTTON_PADDING);

            if (btn == checkoutButton) btn.setBackground(TechTroveTheme.SUCCESS_COLOR);
            else if (btn == removeButton || btn == clearCartButton) btn.setBackground(TechTroveTheme.ERROR_COLOR);
            else btn.setBackground(TechTroveTheme.SECONDARY_COLOR);
        }
    }

    /** Sets up listeners for button clicks and table selection changes. */
    private void setupListeners() {
        removeButton.addActionListener(e -> removeSelectedItem());
        clearCartButton.addActionListener(e -> clearEntireCart());
        checkoutButton.addActionListener(e -> proceedToCheckout());

        cartTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                removeButton.setEnabled(cartTable.getSelectedRow() != -1);
            }
        });
    }

    /**
     * Reloads cart data and updates the table and total display.
     * Should be called when the cart tab becomes visible or after cart modifications.
     */
    public void refreshCart() {
        System.out.println("Refreshing cart view for UserID: " + userId);
        if (cartManager == null) {
            System.err.println("CartManager is null in UserCartView. Cannot refresh.");
            displayCartError("Cart service unavailable.");
            return;
        }

        // Use SwingWorker for database interaction
        SwingWorker<List<CartItem>, Void> worker = new SwingWorker<List<CartItem>, Void>() {
            @Override
            protected List<CartItem> doInBackground() throws Exception {
                return cartManager.getCartItems(); // Fetch items (includes product details)
            }

            @Override
            protected void done() {
                try {
                    List<CartItem> items = get(); // Get result from background thread
                    tableModel.setRowCount(0); // Clear table
                    double currentTotal = 0;

                    if (items.isEmpty()) {
                        tableModel.addRow(new Object[]{"", " Your cart is empty.", "", "", "", ""});
                         totalLabel.setText("Total: ₹0.00");
                         totalLabel.setForeground(TechTroveTheme.TEXT_COLOR); // Reset color
                    } else {
                        for (CartItem item : items) {
                            Product product = item.getProduct();
                            if (product == null) {
                                tableModel.addRow(new Object[]{item.getCartId(), "(Product Error)", "", "?.??", item.getQuantity(), "?.??"});
                                continue;
                            }
                            double subtotal = item.getSubtotal();
                            currentTotal += subtotal;
                            tableModel.addRow(new Object[]{
                                item.getCartId(), // Hidden ID
                                product.getName(),
                                product.getBrand() != null ? product.getBrand() : "",
                                String.format("₹%.2f", product.getPrice()),
                                item.getQuantity(),
                                String.format("₹%.2f", subtotal)
                            });
                        }
                         totalLabel.setText(String.format("Total: ₹%.2f", currentTotal));
                         totalLabel.setForeground(TechTroveTheme.TEXT_COLOR);
                    }

                    // Update button states
                    boolean hasItems = !items.isEmpty();
                    checkoutButton.setEnabled(hasItems);
                    clearCartButton.setEnabled(hasItems);
                    // Remove button state depends on selection, handled by listener
                    removeButton.setEnabled(cartTable.getSelectedRow() != -1 && hasItems);

                    System.out.println("Cart view refreshed. Items: " + items.size() + ", Total: " + currentTotal);

                } catch (Exception e) {
                     // Handle exceptions from doInBackground or get()
                     System.err.println("Error refreshing cart view: " + e.getMessage());
                     e.printStackTrace();
                      if (!(e instanceof java.util.concurrent.CancellationException)) {
                          String errorMsg = "Could not load your shopping cart.";
                          if (e.getCause() instanceof SQLException) {
                              errorMsg += "\nDatabase Error: " + e.getCause().getMessage();
                          }
                         displayCartError(errorMsg);
                         JOptionPane.showMessageDialog(UserCartView.this, errorMsg, "Cart Error", JOptionPane.ERROR_MESSAGE);
                     }
                }
            }
        };
         worker.execute();
    }

    /** Updates the UI to show an error state when loading fails. */
     private void displayCartError(String message) {
         tableModel.setRowCount(0);
         tableModel.addRow(new Object[]{"", message, "", "", "", ""});
         totalLabel.setText("Total: Error");
         totalLabel.setForeground(TechTroveTheme.ERROR_COLOR);
         checkoutButton.setEnabled(false);
         removeButton.setEnabled(false);
         clearCartButton.setEnabled(false);
     }


    private void removeSelectedItem() {
        int selectedViewRow = cartTable.getSelectedRow();
        if (selectedViewRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select an item to remove.", "No Item Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = cartTable.convertRowIndexToModel(selectedViewRow);
        String cartId = (String) tableModel.getValueAt(modelRow, 0);
        String productName = (String) tableModel.getValueAt(modelRow, 1);

        System.out.println("Attempting to remove CartID: " + cartId + " ('" + productName + "')");
        if (cartManager == null) return;

        int confirm = JOptionPane.showConfirmDialog(this,
                "Remove '" + productName + "' from your cart?",
                "Confirm Item Removal", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
             // Use SwingWorker for DB operation
             SwingWorker<Boolean, Void> worker = new SwingWorker<Boolean, Void>() {
                 private String errorMsg = null;
                 @Override
                 protected Boolean doInBackground() throws Exception {
                     try {
                         cartManager.removeFromCart(cartId);
                         return true;
                     } catch (SQLException e) {
                         errorMsg = e.getMessage();
                         System.err.println("Error removing item (CartID: " + cartId + ") background: " + e.getMessage());
                         return false;
                     }
                 }
                 @Override
                 protected void done() {
                    try {
                         boolean success = get();
                         if(success) {
                            System.out.println("Item removed successfully via button.");
                            refreshCart(); // Refresh the view
                         } else {
                             JOptionPane.showMessageDialog(UserCartView.this, "Failed to remove item: " + errorMsg, "Database Error", JOptionPane.ERROR_MESSAGE);
                         }
                    } catch (Exception e) {
                         JOptionPane.showMessageDialog(UserCartView.this, "An error occurred processing item removal.", "Error", JOptionPane.ERROR_MESSAGE);
                         System.err.println("Error processing remove result: " + e.getMessage());
                         e.printStackTrace();
                    }
                 }
             };
             worker.execute();
        }
    }

    private void clearEntireCart() {
        if (tableModel.getRowCount() == 0 || (tableModel.getRowCount() == 1 && tableModel.getValueAt(0, 1).toString().contains("empty"))) {
            JOptionPane.showMessageDialog(this, "Your cart is already empty.", "Empty Cart", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        System.out.println("Attempting to clear entire cart for UserID: " + userId);
        if (cartManager == null) return;

        int confirm = JOptionPane.showConfirmDialog(this,
                "Remove ALL items from your shopping cart?",
                "Confirm Clear Cart", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
             // Use SwingWorker for DB operation
             SwingWorker<Boolean, Void> worker = new SwingWorker<Boolean, Void>() {
                 private String errorMsg = null;
                 @Override
                 protected Boolean doInBackground() throws Exception {
                     try {
                         cartManager.clearCart();
                         return true;
                     } catch (SQLException e) {
                         errorMsg = e.getMessage();
                         System.err.println("Error clearing cart (background): " + e.getMessage());
                         return false;
                     }
                 }
                  @Override
                 protected void done() {
                      try {
                         boolean success = get();
                         if(success) {
                            System.out.println("Cart cleared successfully via button.");
                            refreshCart(); // Refresh view
                         } else {
                             JOptionPane.showMessageDialog(UserCartView.this, "Failed to clear the cart: " + errorMsg, "Database Error", JOptionPane.ERROR_MESSAGE);
                         }
                      } catch (Exception e) {
                         JOptionPane.showMessageDialog(UserCartView.this, "An error occurred processing clear cart.", "Error", JOptionPane.ERROR_MESSAGE);
                         System.err.println("Error processing clear cart result: " + e.getMessage());
                         e.printStackTrace();
                      }
                  }
             };
             worker.execute();
        }
    }

    private void proceedToCheckout() {
        System.out.println("Proceed to Checkout button clicked for UserID: " + userId);
        if (cartManager == null) {
             JOptionPane.showMessageDialog(this, "Cart service is unavailable.", "Error", JOptionPane.ERROR_MESSAGE);
             return;
        }

        // Fetch items in background thread before opening dialog
        SwingWorker<List<CartItem>, Void> worker = new SwingWorker<List<CartItem>, Void>() {
            @Override
            protected List<CartItem> doInBackground() throws Exception {
                 return cartManager.getCartItems(); // Get current items for checkout
            }

            @Override
            protected void done() {
                try {
                    List<CartItem> currentCartItems = get();
                    if (currentCartItems.isEmpty()) {
                        JOptionPane.showMessageDialog(UserCartView.this, "Your cart is empty.", "Empty Cart", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    // Open the Checkout Window (modal)
                    CheckoutWindow checkoutDialog = new CheckoutWindow(parentFrame, userId, currentCartItems);
                    checkoutDialog.setVisible(true);

                    // After checkout closes, refresh cart if order was confirmed
                    if (checkoutDialog.isOrderConfirmed()) {
                        System.out.println("Checkout successful, refreshing cart view...");
                        refreshCart();
                    } else {
                        System.out.println("Checkout cancelled or failed.");
                    }

                } catch (Exception e) {
                    System.err.println("Error fetching cart items for checkout: " + e.getMessage());
                    e.printStackTrace();
                     String errorMsg = "Error preparing for checkout.";
                     if (e.getCause() instanceof SQLException) {
                         errorMsg += "\nDatabase Error: " + e.getCause().getMessage();
                     }
                    JOptionPane.showMessageDialog(UserCartView.this, errorMsg, "Checkout Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }
}