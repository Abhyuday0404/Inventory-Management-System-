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
import java.util.Collections; // Needed for repeat replacement

/**
 * JPanel for displaying all customer orders within the Admin Dashboard.
 * Shows a sortable table of orders and a details area for the selected order.
 */
public class AdminOrderView extends JPanel {

    private OrderManager orderManager;
    private JTable ordersTable;
    private JTextArea orderDetailsArea;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> sorter;
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // References to scroll panes for easier theming
    private JScrollPane tableScrollPane;
    private JScrollPane detailsScrollPane;
    private JSplitPane splitPane; // Reference to split pane

    public AdminOrderView() {
        try {
            this.orderManager = new OrderManager();
            initComponents();
            setupLayout(); // Setup layout which creates scroll panes
            applyTheme(); // Apply theme including to scroll panes
            setupListeners();
            refreshOrders();
        } catch (SQLException e) {
            System.err.println("FATAL: Could not initialize OrderManager in AdminOrderView: " + e.getMessage());
            e.printStackTrace();
            setupErrorUI("Order service unavailable. Cannot view orders.");
        } catch (Exception e) {
             System.err.println("FATAL: Unexpected error initializing AdminOrderView: " + e.getMessage());
             e.printStackTrace();
             setupErrorUI("Unexpected error initializing order view.");
        }
    }

    private void setupErrorUI(String errorMessage) {
        removeAll();
        setLayout(new BorderLayout());
        JLabel errorLabel = new JLabel(errorMessage, SwingConstants.CENTER);
        errorLabel.setFont(TechTroveTheme.SUBHEADER_FONT);
        errorLabel.setForeground(TechTroveTheme.ERROR_COLOR);
        add(errorLabel, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private void initComponents() {
        String[] columns = {"Order ID", "Customer", "User ID", "Date", "Total Amount"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        ordersTable = new JTable(tableModel);
        ordersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sorter = new TableRowSorter<>(tableModel);
        ordersTable.setRowSorter(sorter);

        orderDetailsArea = new JTextArea();
        orderDetailsArea.setEditable(false);
        orderDetailsArea.setFont(TechTroveTheme.MONOSPACED_FONT);
    }

    private void setupLayout() {
        setLayout(new BorderLayout(10, 10));
        setBorder(TechTroveTheme.PANEL_PADDING);

        // Top Panel with Refresh Button
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refreshButton = new JButton("Refresh Orders");
        refreshButton.addActionListener(e -> refreshOrders());
        refreshButton.setToolTipText("Reload the order list from the database.");
        topPanel.add(refreshButton);

        // Setup Scroll Panes *before* SplitPane
        tableScrollPane = new JScrollPane(ordersTable); // Store reference
        detailsScrollPane = new JScrollPane(orderDetailsArea); // Store reference

        // Setup SplitPane using stored Scroll Panes
        splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, // Store reference
                tableScrollPane,
                detailsScrollPane);
        splitPane.setDividerLocation(300);
        splitPane.setResizeWeight(0.4);
        splitPane.setBorder(null);

        add(topPanel, BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);
    }

    private void applyTheme() {
        this.setBackground(TechTroveTheme.BACKGROUND_COLOR);

        JPanel topPanel = (JPanel) this.getComponent(0);
        topPanel.setOpaque(false);
        JButton refreshButton = (JButton) topPanel.getComponent(0);
        refreshButton.setFont(TechTroveTheme.BUTTON_FONT);
        refreshButton.setBackground(TechTroveTheme.SECONDARY_COLOR);
        refreshButton.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
        refreshButton.setBorder(TechTroveTheme.BUTTON_PADDING);
        refreshButton.setFocusPainted(false);
        refreshButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // Style Table
        ordersTable.setBackground(TechTroveTheme.INPUT_BACKGROUND);
        ordersTable.setForeground(TechTroveTheme.TEXT_COLOR);
        ordersTable.setGridColor(TechTroveTheme.BORDER_COLOR);
        ordersTable.setFillsViewportHeight(true);
        ordersTable.setFont(TechTroveTheme.BODY_FONT);
        ordersTable.setRowHeight(28);
        ordersTable.setSelectionBackground(TechTroveTheme.ACCENT_COLOR);
        ordersTable.setSelectionForeground(TechTroveTheme.TEXT_COLOR);

        JTableHeader header = ordersTable.getTableHeader();
        header.setBackground(TechTroveTheme.PRIMARY_COLOR);
        header.setForeground(TechTroveTheme.TEXT_COLOR_LIGHT);
        header.setFont(TechTroveTheme.TABLE_HEADER_FONT);
        header.setReorderingAllowed(false);

        // Style Scroll Panes using stored references
        tableScrollPane.setBorder(TechTroveTheme.SCROLL_PANE_BORDER);
        tableScrollPane.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);
        detailsScrollPane.setBorder(TechTroveTheme.SCROLL_PANE_BORDER);
        detailsScrollPane.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);

        orderDetailsArea.setBackground(TechTroveTheme.INPUT_BACKGROUND);
        orderDetailsArea.setForeground(TechTroveTheme.TEXT_COLOR);
        orderDetailsArea.setMargin(new Insets(5, 8, 5, 8));
    }

    private void setupListeners() {
        ordersTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && ordersTable.getSelectedRow() != -1) {
                showSelectedOrderDetails();
            } else if (ordersTable.getSelectedRow() == -1) {
                orderDetailsArea.setText(" Select an order from the table above to view its details.");
            }
        });
    }

    private void refreshOrders() {
        if (orderManager == null) {
            System.err.println("OrderManager not available in AdminOrderView. Cannot refresh.");
            return;
        }
        System.out.println("Admin view: Refreshing orders...");
        // Store selection before refresh
        int selectedRowView = ordersTable.getSelectedRow();
        String selectedOrderId = null;
        if(selectedRowView >= 0){
             int modelRow = ordersTable.convertRowIndexToModel(selectedRowView);
             selectedOrderId = (String) tableModel.getValueAt(modelRow, 0);
        }

        final String finalSelectedOrderId = selectedOrderId; // Final variable for use in SwingWorker

        // Fetch data in background
        SwingWorker<List<Order>, Void> worker = new SwingWorker<List<Order>, Void>() {
            @Override
            protected List<Order> doInBackground() throws Exception {
                 return orderManager.getAllOrders();
            }

            @Override
            protected void done() {
                 try {
                    List<Order> orders = get();
                    tableModel.setRowCount(0); // Clear table

                    if (orders.isEmpty()) {
                        orderDetailsArea.setText(" No orders found in the system.");
                    } else {
                        for (Order order : orders) {
                            tableModel.addRow(new Object[]{
                                order.getOrderId(),
                                order.getCustomerName() != null ? order.getCustomerName() : "(User Not Found)",
                                order.getUserId() != null ? order.getUserId() : "N/A", // Show UserID or N/A
                                order.getOrderDate().format(dateFormatter),
                                String.format("₹%.2f", order.getTotalAmount())
                            });
                        }
                        // Restore selection if possible
                        if (finalSelectedOrderId != null) {
                            for(int i=0; i<tableModel.getRowCount(); i++){
                                if(finalSelectedOrderId.equals(tableModel.getValueAt(i, 0))) {
                                     int viewRow = ordersTable.convertRowIndexToView(i);
                                     if(viewRow >= 0){
                                         ordersTable.setRowSelectionInterval(viewRow, viewRow);
                                         // Don't auto-scroll here, let user trigger detail view on click
                                         break; // Found it
                                     }
                                }
                            }
                            // Show details only if still selected after refresh
                             if (ordersTable.getSelectedRow() != -1 && finalSelectedOrderId.equals(tableModel.getValueAt(ordersTable.convertRowIndexToModel(ordersTable.getSelectedRow()), 0))){
                                 showSelectedOrderDetails(); // Refresh details for the re-selected row
                             } else {
                                  orderDetailsArea.setText(" Select an order from the table above to view its details.");
                             }
                         } else if (ordersTable.getRowCount() > 0){
                            // Optionally select the first row if nothing was selected before
                            // ordersTable.setRowSelectionInterval(0, 0);
                             orderDetailsArea.setText(" Select an order from the table above to view its details.");
                        } else {
                            orderDetailsArea.setText(" Select an order from the table above to view its details.");
                        }
                    }
                    System.out.println("Admin view: Orders refreshed successfully. Count: " + orders.size());
                } catch (Exception e) {
                    System.err.println("Admin view: Error refreshing orders: " + e.getMessage());
                    e.printStackTrace();
                     // Handle CancellationException or InterruptedException if worker is cancelled
                     if (!(e instanceof java.util.concurrent.CancellationException)) {
                        JOptionPane.showMessageDialog(AdminOrderView.this,
                            "Error loading orders from database: " + e.getMessage(),
                            "Database Error", JOptionPane.ERROR_MESSAGE);
                         orderDetailsArea.setText(" Error loading order data.\n Please check database connection and logs.");
                    }
                 }
            }
        };
        worker.execute();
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


    private void showSelectedOrderDetails() {
        int selectedViewRow = ordersTable.getSelectedRow();
        if (selectedViewRow < 0) return; // No row selected

        int modelRow = ordersTable.convertRowIndexToModel(selectedViewRow);
        String orderId = (String) tableModel.getValueAt(modelRow, 0);

        System.out.println("Admin view: Showing details for Order ID: " + orderId);
        orderDetailsArea.setText(" Loading details for Order ID: " + orderId + "...");

        if (orderManager == null) {
            orderDetailsArea.setText(" Error: Order service is unavailable.");
            return;
        }

        SwingWorker<Order, Void> worker = new SwingWorker<Order, Void>() {
            @Override
            protected Order doInBackground() throws Exception {
                return orderManager.getOrderById(orderId); // Fetch specific order with details
            }

            @Override
            protected void done() {
                try {
                    Order order = get();
                    if (order == null) {
                        orderDetailsArea.setText(" Error: Selected order (ID: " + orderId + ") not found.");
                        return;
                    }

                    StringBuilder details = new StringBuilder();
                    String border = repeatChar('=', 50) + "\n"; // Use helper method
                    details.append(border);
                    details.append("              ORDER DETAILS               \n");
                    details.append(border).append("\n");
                    details.append(String.format(" Order ID:     %s\n", order.getOrderId()));
                    details.append(String.format(" Customer:     %s (ID: %s)\n",
                            order.getCustomerName() != null ? order.getCustomerName() : "(User N/A)",
                            order.getUserId() != null ? order.getUserId() : "N/A"));
                    details.append(String.format(" Order Date:   %s\n", order.getOrderDate().format(dateFormatter)));
                    details.append(String.format(" Total Amount: ₹%.2f\n", order.getTotalAmount()));

                    details.append("\n Items in this Order:\n");
                    String itemBorder = repeatChar('-', 50) + "\n"; // Use helper method
                    details.append(itemBorder);
                    details.append(String.format(" %-25s | %4s | %10s\n", "Product Name", "Qty", "Price Paid"));
                    details.append(itemBorder);

                    if (order.getOrderDetails() == null || order.getOrderDetails().isEmpty()) {
                        details.append(" (No item details found for this order)\n");
                    } else {
                        for (OrderDetail itemDetail : order.getOrderDetails()) {
                            String productName = itemDetail.getProductName() != null ? itemDetail.getProductName() : "(Product N/A)";
                            if (productName.length() > 25) productName = productName.substring(0, 22) + "...";

                            details.append(String.format(" %-25s | %4d | ₹%10.2f\n",
                                    productName,
                                    itemDetail.getQuantity(),
                                    itemDetail.getPrice()));
                        }
                    }
                    details.append(itemBorder);

                    orderDetailsArea.setText(details.toString());
                    orderDetailsArea.setCaretPosition(0); // Scroll to top

                } catch (Exception e) {
                    System.err.println("Admin view: Error loading details for order " + orderId + ": " + e.getMessage());
                    e.printStackTrace();
                     String errorMsg = "Error loading order details.";
                     if (e.getCause() instanceof SQLException) {
                        errorMsg += "\nDatabase Error: " + e.getCause().getMessage();
                    } else if (e instanceof java.util.concurrent.CancellationException) {
                        errorMsg = "Details loading cancelled.";
                    }
                    orderDetailsArea.setText(errorMsg);
                }
            }
        };
        worker.execute();
    }
}