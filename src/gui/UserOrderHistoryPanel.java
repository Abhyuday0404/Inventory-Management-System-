package gui;

import core.TechTroveTheme;
import models.Order;
import models.OrderDetail;
import managers.OrderManager;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * JPanel for displaying the current user's past order history.
 * Shows a list of orders and details for the selected order.
 */
public class UserOrderHistoryPanel extends JPanel {

    private String userId;
    private OrderManager orderManager;
    private JTable historyTable;
    private JTextArea orderDetailsArea;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> sorter;
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"); // Slightly shorter format

    // References to scroll panes for theming/access
    private JScrollPane tableScrollPane;
    private JScrollPane detailsScrollPane;

    public UserOrderHistoryPanel(String userId) {
        this.userId = userId;
        try {
            orderManager = new OrderManager();
            orderManager.setCurrentUser(userId); // Set context if needed by manager
        } catch (SQLException e) {
            System.err.println("Error initializing OrderManager for History Panel: " + e.getMessage());
            setupErrorUI("Order History service unavailable.");
            return;
        }

        initComponents();
        setupLayout();
        applyTheme();
        setupListeners();
        loadOrderHistory(); // Load data on initialization
    }

    /** Sets up the panel UI to display an error message when initialization fails. */
     private void setupErrorUI(String errorMessage) {
        removeAll();
        setLayout(new BorderLayout());
        JLabel errorLabel = new JLabel(errorMessage, SwingConstants.CENTER);
        errorLabel.setFont(TechTroveTheme.SUBHEADER_FONT);
        errorLabel.setForeground(TechTroveTheme.ERROR_COLOR);
        add(errorLabel, BorderLayout.CENTER);
        revalidate(); repaint();
    }

    private void initComponents() {
        // Table model: Order ID, Date, Total Amount
        String[] columnNames = {"Order ID", "Order Date", "Total Amount"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        historyTable = new JTable(tableModel);
        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sorter = new TableRowSorter<>(tableModel);
        historyTable.setRowSorter(sorter);

        // Details area
        orderDetailsArea = new JTextArea();
        orderDetailsArea.setEditable(false);
        orderDetailsArea.setFont(TechTroveTheme.MONOSPACED_FONT); // Good for alignment
        orderDetailsArea.setText(" Select an order from the table to view its details.");
    }

    private void setupLayout() {
        setLayout(new BorderLayout(10, 10));
        setBorder(TechTroveTheme.PANEL_PADDING);

        // Use a JSplitPane: Table on top, Details below
        tableScrollPane = new JScrollPane(historyTable);
        detailsScrollPane = new JScrollPane(orderDetailsArea);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScrollPane, detailsScrollPane);
        splitPane.setDividerLocation(250); // Give table reasonable initial space
        splitPane.setResizeWeight(0.4);   // Adjust resize behavior
        splitPane.setBorder(null);        // Remove default split pane border

        // Optional: Add a refresh button if needed
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refreshButton = new JButton("Refresh History");
        refreshButton.addActionListener(e -> loadOrderHistory());
        refreshButton.setToolTipText("Reload your order history.");
        topPanel.add(refreshButton);

        add(topPanel, BorderLayout.NORTH); // Add refresh button panel
        add(splitPane, BorderLayout.CENTER); // Add split pane containing table and details
    }

    private void applyTheme() {
        this.setBackground(TechTroveTheme.BACKGROUND_COLOR);

        // Theme top panel elements
        JPanel topPanel = (JPanel) getComponent(0); // Assuming top panel is first
        topPanel.setOpaque(false);
        JButton refreshButton = (JButton) topPanel.getComponent(0);
        refreshButton.setFont(TechTroveTheme.BUTTON_FONT);
        refreshButton.setBackground(TechTroveTheme.SECONDARY_COLOR);
        refreshButton.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
        refreshButton.setBorder(TechTroveTheme.BUTTON_PADDING);
        refreshButton.setFocusPainted(false);

        // Theme Table
        historyTable.setBackground(TechTroveTheme.INPUT_BACKGROUND);
        historyTable.setForeground(TechTroveTheme.TEXT_COLOR);
        historyTable.setGridColor(TechTroveTheme.BORDER_COLOR);
        historyTable.setFillsViewportHeight(true);
        historyTable.setFont(TechTroveTheme.BODY_FONT);
        historyTable.setRowHeight(28);
        historyTable.setSelectionBackground(TechTroveTheme.ACCENT_COLOR);
        historyTable.setSelectionForeground(TechTroveTheme.TEXT_COLOR);

        // Theme Table Header
        JTableHeader header = historyTable.getTableHeader();
        header.setBackground(TechTroveTheme.PRIMARY_COLOR);
        header.setForeground(TechTroveTheme.TEXT_COLOR_LIGHT);
        header.setFont(TechTroveTheme.TABLE_HEADER_FONT);
        header.setReorderingAllowed(false);

        // Theme Scroll Panes
        tableScrollPane.setBorder(TechTroveTheme.SCROLL_PANE_BORDER);
        tableScrollPane.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);
        detailsScrollPane.setBorder(TechTroveTheme.SCROLL_PANE_BORDER);
        detailsScrollPane.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);

        // Theme Details Area
        orderDetailsArea.setBackground(TechTroveTheme.INPUT_BACKGROUND);
        orderDetailsArea.setForeground(TechTroveTheme.SECONDARY_COLOR); // Initial placeholder color
        orderDetailsArea.setMargin(new Insets(5, 8, 5, 8)); // Padding
    }

    private void setupListeners() {
        // Show order details when a row is selected
        historyTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && historyTable.getSelectedRow() != -1) {
                showSelectedOrderDetails();
            } else if (historyTable.getSelectedRow() == -1) {
                 orderDetailsArea.setText(" Select an order from the table to view its details.");
                 orderDetailsArea.setForeground(TechTroveTheme.SECONDARY_COLOR);
            }
        });
    }

    /** Fetches the user's order history and populates the table */
    private void loadOrderHistory() {
        System.out.println("Loading order history for UserID: " + userId);
        if (orderManager == null) {
             System.err.println("Cannot load order history: OrderManager is null.");
             displayHistoryError("Error: Order history service unavailable.");
             return;
        }

        // Use SwingWorker for DB access
        SwingWorker<List<Order>, Void> worker = new SwingWorker<List<Order>, Void>() {
            @Override
            protected List<Order> doInBackground() throws Exception {
                // Fetch orders specifically for the current user
                return orderManager.getOrdersByUserId(userId);
            }

            @Override
            protected void done() {
                try {
                    List<Order> orders = get();
                    tableModel.setRowCount(0); // Clear table

                    if (orders.isEmpty()) {
                        tableModel.addRow(new Object[]{"", "You have no past orders.", ""});
                        orderDetailsArea.setText(" No orders found in your history.");
                         orderDetailsArea.setForeground(TechTroveTheme.SECONDARY_COLOR);
                    } else {
                        for (Order order : orders) {
                            tableModel.addRow(new Object[]{
                                order.getOrderId(),
                                order.getOrderDate().format(dateFormatter),
                                String.format("₹%.2f", order.getTotalAmount()) // Format currency
                            });
                        }
                        // Don't auto-select first row, let user click
                         orderDetailsArea.setText(" Select an order from the table to view its details.");
                         orderDetailsArea.setForeground(TechTroveTheme.SECONDARY_COLOR);
                    }
                    System.out.println("Order history loaded. Count: " + orders.size());
                } catch (Exception e) {
                     System.err.println("Error loading order history: " + e.getMessage());
                     e.printStackTrace();
                      if (!(e instanceof java.util.concurrent.CancellationException)) {
                         String errorMsg = "Could not load order history.";
                         if (e.getCause() instanceof SQLException) {
                             errorMsg += "\nDatabase Error: " + e.getCause().getMessage();
                         }
                         displayHistoryError(errorMsg);
                         JOptionPane.showMessageDialog(UserOrderHistoryPanel.this, errorMsg, "History Error", JOptionPane.ERROR_MESSAGE);
                     }
                }
            }
        };
        worker.execute();
    }

     /** Updates the UI to show an error state when loading fails. */
     private void displayHistoryError(String message) {
         tableModel.setRowCount(0);
         tableModel.addRow(new Object[]{"", message, ""});
         orderDetailsArea.setText(message);
         orderDetailsArea.setForeground(TechTroveTheme.ERROR_COLOR);
     }

    /** Helper method to repeat a character N times (Java 8 compatible) */
    private String repeatChar(char c, int times) {
        if (times <= 0) return "";
        StringBuilder sb = new StringBuilder(times);
        for (int i = 0; i < times; i++) { sb.append(c); }
        return sb.toString();
    }

    /** Fetches and displays details for the selected order */
    private void showSelectedOrderDetails() {
        int selectedViewRow = historyTable.getSelectedRow();
        if (selectedViewRow < 0) return;

        int modelRow = historyTable.convertRowIndexToModel(selectedViewRow);
        String orderId = (String) tableModel.getValueAt(modelRow, 0);

        System.out.println("Showing details for past Order ID: " + orderId);
        orderDetailsArea.setForeground(TechTroveTheme.TEXT_COLOR); // Normal text color
        orderDetailsArea.setText(" Loading details for Order ID: " + orderId + "...");

        if (orderManager == null) {
             orderDetailsArea.setText(" Error: Order service unavailable.");
             orderDetailsArea.setForeground(TechTroveTheme.ERROR_COLOR);
             return;
        }

        // Fetch details in background
        SwingWorker<Order, Void> worker = new SwingWorker<Order, Void>() {
            @Override
            protected Order doInBackground() throws Exception {
                // getOrderById fetches the order header and its details list
                return orderManager.getOrderById(orderId);
            }

            @Override
            protected void done() {
                try {
                    Order order = get();
                    if (order == null) {
                        orderDetailsArea.setText(" Error: Could not find details for Order ID: " + orderId);
                        orderDetailsArea.setForeground(TechTroveTheme.ERROR_COLOR);
                        return;
                    }

                    // Format and display details
                    StringBuilder details = new StringBuilder();
                    String border = repeatChar('=', 50) + "\n";
                    details.append("       ORDER DETAILS (" + order.getOrderId() + ")       \n");
                    details.append(border);
                    details.append(String.format(" Order Date:   %s\n", order.getOrderDate().format(dateFormatter)));
                    details.append(String.format(" Total Amount: ₹%.2f\n", order.getTotalAmount()));
                    details.append("\n Items Purchased:\n");
                    String itemBorder = repeatChar('-', 50) + "\n";
                    details.append(itemBorder);
                    details.append(String.format(" %-25s | %4s | %10s\n", "Product Name", "Qty", "Price Paid"));
                    details.append(itemBorder);

                    List<OrderDetail> items = order.getOrderDetails();
                    if (items == null || items.isEmpty()) {
                        details.append(" (No item details found for this order)\n");
                    } else {
                        for (OrderDetail itemDetail : items) {
                            String productName = itemDetail.getProductName() != null ? itemDetail.getProductName() : "(Product N/A)";
                            if (productName.length() > 25) productName = productName.substring(0, 22) + "...";
                            details.append(String.format(" %-25s | %4d | ₹%10.2f\n",
                                    productName, itemDetail.getQuantity(), itemDetail.getPrice()));
                        }
                    }
                    details.append(itemBorder);

                    orderDetailsArea.setText(details.toString());
                    orderDetailsArea.setCaretPosition(0); // Scroll to top

                } catch (Exception e) {
                    System.err.println("Error loading details for order " + orderId + ": " + e.getMessage());
                    e.printStackTrace();
                    String errorMsg = "Error loading order details.";
                    if (e.getCause() instanceof SQLException) { errorMsg += "\nDatabase Error: " + e.getCause().getMessage(); }
                    orderDetailsArea.setText(errorMsg);
                    orderDetailsArea.setForeground(TechTroveTheme.ERROR_COLOR);
                }
            }
        };
        worker.execute();
    }
}