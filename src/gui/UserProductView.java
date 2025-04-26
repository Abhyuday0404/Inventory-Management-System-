package gui;

import core.TechTroveTheme;
import models.Product;
import managers.ProductManager;
import managers.CartManager;
import exceptions.*;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Vector;
import java.util.regex.PatternSyntaxException;

/**
 * JPanel for users to browse available products.
 * Displays products in a table, shows details for the selected product,
 * allows filtering, and adding products to the cart.
 */
public class UserProductView extends JPanel {

    private String userId;
    private ProductManager productManager;
    private CartManager cartManager;
    private JTable productTable;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextArea detailsArea;
    private JButton addToCartButton;
    private JSpinner quantitySpinner;
    private JTextField searchField;
    private JButton searchButton;
    private JButton clearSearchButton;

    // Scroll pane references for theming/access
    private JScrollPane tableScrollPane;
    private JScrollPane detailsScrollPane;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public UserProductView(String userId) throws SQLException { // Let constructor throw exception
        this.userId = userId;
        // Initialize managers; propagate SQLException if fails
        productManager = new ProductManager();
        cartManager = new CartManager();
        cartManager.setCurrentUser(userId);

        initComponents();
        setupLayout();
        applyTheme();
        setupListeners();
        refreshProductTable();
    }

    private void initComponents() {
        String[] columnNames = {"ID", "Name", "Brand", "Model", "Price", "Availability"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        productTable = new JTable(tableModel);
        productTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        productTable.setAutoCreateRowSorter(true);
        sorter = new TableRowSorter<>(tableModel);
        productTable.setRowSorter(sorter);

        detailsArea = new JTextArea(6, 30);
        detailsArea.setEditable(false);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        detailsArea.setText(" Select a product from the table to see its details.");

        addToCartButton = new JButton("Add to Cart");
        quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));
        addToCartButton.setEnabled(false);
        quantitySpinner.setEnabled(false);

        searchField = new JTextField(25);
        searchButton = new JButton("Filter");
        clearSearchButton = new JButton("Clear Filter");

        searchField.setToolTipText("Enter text to filter by Name/Brand/Model. Press Enter or click Filter.");
        searchButton.setToolTipText("Apply the filter.");
        clearSearchButton.setToolTipText("Remove filter and show all products.");
        productTable.setToolTipText("Click row for details.");
        addToCartButton.setToolTipText("Add selected product to cart.");
        quantitySpinner.setToolTipText("Select quantity (max based on stock).");
    }

    private void setupLayout() {
        setLayout(new BorderLayout(10, 10));
        setBorder(TechTroveTheme.PANEL_PADDING);

        // Top Panel: Search/Filter
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        topPanel.add(new JLabel("Filter Products:"));
        topPanel.add(searchField);
        topPanel.add(searchButton);
        topPanel.add(clearSearchButton);

        // Center Panel: Table and Details in SplitPane
        tableScrollPane = new JScrollPane(productTable); // Assign to field
        detailsScrollPane = new JScrollPane(detailsArea); // Assign to field
        detailsScrollPane.setPreferredSize(new Dimension(200, 120));

        JSplitPane centerSplitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScrollPane, detailsScrollPane);
        centerSplitPane.setResizeWeight(0.75);
        centerSplitPane.setBorder(null);

        // Bottom Panel: Add to Cart controls
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        bottomPanel.add(new JLabel("Quantity:"));
        quantitySpinner.setPreferredSize(new Dimension(70, quantitySpinner.getPreferredSize().height));
        bottomPanel.add(quantitySpinner);
        bottomPanel.add(addToCartButton);

        add(topPanel, BorderLayout.NORTH);
        add(centerSplitPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void applyTheme() {
        this.setBackground(TechTroveTheme.BACKGROUND_COLOR);

        ((JPanel)getComponent(0)).setOpaque(false); // Top panel transparent
        ((JPanel)getComponent(2)).setOpaque(false); // Bottom panel transparent
        ((JLabel)((JPanel)getComponent(0)).getComponent(0)).setFont(TechTroveTheme.BODY_FONT); // Filter label
        ((JLabel)((JPanel)getComponent(2)).getComponent(0)).setFont(TechTroveTheme.BODY_FONT); // Quantity label

        // Theme Table & Header
        productTable.setBackground(TechTroveTheme.INPUT_BACKGROUND);
        productTable.setForeground(TechTroveTheme.TEXT_COLOR);
        productTable.setGridColor(TechTroveTheme.BORDER_COLOR);
        productTable.setFillsViewportHeight(true);
        productTable.setFont(TechTroveTheme.BODY_FONT);
        productTable.setRowHeight(28);
        productTable.setSelectionBackground(TechTroveTheme.ACCENT_COLOR);
        productTable.setSelectionForeground(TechTroveTheme.TEXT_COLOR);

        JTableHeader header = productTable.getTableHeader();
        header.setBackground(TechTroveTheme.PRIMARY_COLOR);
        header.setForeground(TechTroveTheme.TEXT_COLOR_LIGHT);
        header.setFont(TechTroveTheme.TABLE_HEADER_FONT);
        header.setReorderingAllowed(false);

        // Theme Scroll Panes using field references
        tableScrollPane.setBorder(TechTroveTheme.SCROLL_PANE_BORDER);
        tableScrollPane.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);
        detailsScrollPane.setBorder(TechTroveTheme.SCROLL_PANE_BORDER);
        detailsScrollPane.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);

        // Theme Details Area
        detailsArea.setBackground(TechTroveTheme.INPUT_BACKGROUND);
        detailsArea.setForeground(TechTroveTheme.SECONDARY_COLOR);
        detailsArea.setFont(TechTroveTheme.BODY_FONT);
        detailsArea.setMargin(new Insets(5, 8, 5, 8));

        // Theme Buttons
        JButton[] buttons = {addToCartButton, searchButton, clearSearchButton};
        for (JButton btn : buttons) {
            btn.setFont(TechTroveTheme.BUTTON_FONT);
            btn.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.setBorder(TechTroveTheme.BUTTON_PADDING);

            if (btn == addToCartButton) btn.setBackground(TechTroveTheme.SUCCESS_COLOR);
            else if (btn == clearSearchButton) btn.setBackground(TechTroveTheme.ERROR_COLOR); // Use Red for Clear
            else btn.setBackground(TechTroveTheme.SECONDARY_COLOR); // Filter button
        }

        // Theme Search Field
        searchField.setFont(TechTroveTheme.BODY_FONT);
        searchField.setBorder(TechTroveTheme.INPUT_BORDER);
        searchField.setCaretColor(TechTroveTheme.PRIMARY_COLOR);

        // Theme Spinner
        quantitySpinner.setFont(TechTroveTheme.BODY_FONT);
        JComponent editor = quantitySpinner.getEditor();
        if (editor instanceof JSpinner.DefaultEditor) {
            JFormattedTextField spinnerTextField = ((JSpinner.DefaultEditor) editor).getTextField();
            spinnerTextField.setBackground(TechTroveTheme.INPUT_BACKGROUND);
            spinnerTextField.setForeground(TechTroveTheme.TEXT_COLOR);
            spinnerTextField.setBorder(BorderFactory.createEmptyBorder(2, 5, 2, 5));
        }
    }

    private void setupListeners() {
        productTable.getSelectionModel().addListSelectionListener((ListSelectionEvent e) -> {
            if (!e.getValueIsAdjusting()) { // Process selection changes only once
                 handleTableSelectionChange();
            }
        });

        addToCartButton.addActionListener(e -> addSelectedProductToCart());
        searchButton.addActionListener(e -> applyTableFilter());
        searchField.addActionListener(e -> applyTableFilter()); // Enter key in search field
        clearSearchButton.addActionListener(e -> clearTableFilter());
    }

     /** Handles actions needed when table selection changes */
     private void handleTableSelectionChange(){
         int selectedRow = productTable.getSelectedRow();
         if (selectedRow != -1) {
             showSelectedProductDetails(); // This will enable/disable buttons based on stock
         } else {
             // Clear details and disable controls if no row is selected
             detailsArea.setText(" Select a product from the table to see its details.");
             detailsArea.setForeground(TechTroveTheme.SECONDARY_COLOR);
             addToCartButton.setEnabled(false);
             quantitySpinner.setEnabled(false);
             quantitySpinner.setValue(1); // Reset spinner
             ((SpinnerNumberModel) quantitySpinner.getModel()).setMaximum(100); // Reset max
         }
     }

    public void refreshProductTable() {
        System.out.println("User view: Refreshing product table...");
        if (productManager == null) return; // Should be caught by constructor exception

        // Store selection if needed (similar to admin panel, optional here)
        int selectedRowView = productTable.getSelectedRow();
        String selectedProductId = null;
        if(selectedRowView >= 0) {
             int modelRow = productTable.convertRowIndexToModel(selectedRowView);
             selectedProductId = (String) tableModel.getValueAt(modelRow, 0);
        }
        final String finalSelectedProductId = selectedProductId;

        // Use SwingWorker
        SwingWorker<List<Product>, Void> worker = new SwingWorker<List<Product>, Void>(){
             @Override
            protected List<Product> doInBackground() throws Exception {
                 return productManager.getAllProducts();
            }

            @Override
            protected void done() {
                 try {
                    List<Product> products = get();
                    updateTableModel(products); // Update table with new data
                    handleTableSelectionChange(); // Re-evaluate selection and button states

                     // Attempt to re-select previously selected item
                     if (finalSelectedProductId != null) {
                         for(int i=0; i<tableModel.getRowCount(); i++){
                             if(finalSelectedProductId.equals(tableModel.getValueAt(i, 0))) {
                                 int viewRow = productTable.convertRowIndexToView(i);
                                 if(viewRow >= 0){
                                     productTable.setRowSelectionInterval(viewRow, viewRow);
                                 }
                                 break;
                             }
                         }
                     }
                    System.out.println("User view: Product table refreshed. Rows: " + products.size());
                } catch (Exception e) {
                     System.err.println("User view: Error refreshing product table: " + e.getMessage());
                     e.printStackTrace();
                     if (!(e instanceof java.util.concurrent.CancellationException)) {
                        JOptionPane.showMessageDialog(UserProductView.this, "Error loading products: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                        detailsArea.setText(" Error loading product data.");
                        detailsArea.setForeground(TechTroveTheme.ERROR_COLOR);
                         addToCartButton.setEnabled(false);
                         quantitySpinner.setEnabled(false);
                     }
                 }
            }
        };
        worker.execute();
    }

    private void applyTableFilter() {
        String searchText = searchField.getText().trim();
        try {
            if (searchText.isEmpty()) {
                sorter.setRowFilter(null);
            } else {
                // Filter Name(1), Brand(2), Model(3) - case-insensitive
                RowFilter<DefaultTableModel, Object> rf = RowFilter.regexFilter("(?i)" + searchText, 1, 2, 3);
                sorter.setRowFilter(rf);
                 if (productTable.getRowCount() == 0) {
                    detailsArea.setText(" No products match your filter '" + searchText + "'.");
                    detailsArea.setForeground(TechTroveTheme.SECONDARY_COLOR);
                } else {
                     // Clear selection after filtering
                     productTable.clearSelection();
                     detailsArea.setText(" Filter applied. Select a product to see details.");
                     detailsArea.setForeground(TechTroveTheme.SECONDARY_COLOR);
                 }
            }
        } catch (PatternSyntaxException e) {
            JOptionPane.showMessageDialog(this, "Invalid search pattern.", "Filter Error", JOptionPane.WARNING_MESSAGE);
            sorter.setRowFilter(null);
        }
    }

    private void clearTableFilter() {
        searchField.setText("");
        sorter.setRowFilter(null);
        productTable.clearSelection();
        detailsArea.setText(" Filter cleared. Select a product to see details.");
        detailsArea.setForeground(TechTroveTheme.SECONDARY_COLOR);
    }

    /** Populates the table model with a list of products. */
    private void updateTableModel(List<Product> products) {
        tableModel.setRowCount(0);
        if (products != null) {
            for (Product p : products) {
                Vector<Object> row = new Vector<>();
                row.add(p.getProductId());
                row.add(p.getName());
                row.add(p.getBrand() != null ? p.getBrand() : "");
                row.add(p.getModel() != null ? p.getModel() : "");
                row.add(String.format("₹%.2f", p.getPrice()));
                row.add(p.getStock() > 0 ? "In Stock" : "Out of Stock");
                tableModel.addRow(row);
            }
        }
         // Reset selection dependent controls after table update
         handleTableSelectionChange();
    }

    private void showSelectedProductDetails() {
        int selectedViewRow = productTable.getSelectedRow();
        if (selectedViewRow < 0) return; // Should be handled by listener, but safeguard

        int modelRow = productTable.convertRowIndexToModel(selectedViewRow);
        String productId = (String) tableModel.getValueAt(modelRow, 0);

        System.out.println("User view: Showing details for Product ID: " + productId);
        detailsArea.setForeground(TechTroveTheme.TEXT_COLOR);
        detailsArea.setText(" Loading details...");

        if (productManager == null) {
             detailsArea.setText(" Error: Product service unavailable.");
             detailsArea.setForeground(TechTroveTheme.ERROR_COLOR);
             addToCartButton.setEnabled(false);
             quantitySpinner.setEnabled(false);
             return;
        }

        // Fetch full details in background
        SwingWorker<Product, Void> worker = new SwingWorker<Product, Void>() {
            @Override protected Product doInBackground() throws Exception { return productManager.getProductById(productId); }

            @Override protected void done() {
                try {
                    Product product = get();
                    if (product != null) {
                        StringBuilder details = new StringBuilder();
                        details.append("Name: ").append(product.getName()).append("\n");
                        details.append("Brand: ").append(product.getBrand() != null ? product.getBrand() : "N/A").append("\n");
                        details.append("Model: ").append(product.getModel() != null ? product.getModel() : "N/A").append("\n");
                        details.append("Price: ₹").append(String.format("%.2f", product.getPrice())).append("\n");
                        details.append("Stock: ").append(product.getStock() > 0 ? product.getStock() : "Out of Stock").append("\n");
                        details.append("Manufacture Date: ").append(product.getManufactureDate() != null ? product.getManufactureDate().format(DATE_FORMATTER) : "N/A").append("\n\n");
                        details.append("Description:\n").append(product.getDescription() != null && !product.getDescription().isEmpty() ? product.getDescription() : "No description available.");

                        detailsArea.setText(details.toString());
                        detailsArea.setCaretPosition(0);

                        boolean inStock = product.getStock() > 0;
                        addToCartButton.setEnabled(inStock);
                        quantitySpinner.setEnabled(inStock);
                        if (inStock) {
                            ((SpinnerNumberModel) quantitySpinner.getModel()).setMaximum(product.getStock());
                            quantitySpinner.setValue(1); // Reset quantity to 1 on new selection
                        } else {
                            ((SpinnerNumberModel) quantitySpinner.getModel()).setMaximum(0);
                            quantitySpinner.setValue(0);
                        }
                    } else {
                        detailsArea.setText(" Details not found for selected product (ID: " + productId + ").");
                        detailsArea.setForeground(TechTroveTheme.ERROR_COLOR);
                        addToCartButton.setEnabled(false);
                        quantitySpinner.setEnabled(false);
                    }
                } catch (Exception e) {
                     System.err.println("User view: Error fetching product details in background: " + e.getMessage());
                     e.printStackTrace();
                      if (!(e instanceof java.util.concurrent.CancellationException)) {
                         detailsArea.setText(" Error loading product details.");
                         detailsArea.setForeground(TechTroveTheme.ERROR_COLOR);
                         addToCartButton.setEnabled(false);
                         quantitySpinner.setEnabled(false);
                      }
                }
            }
        };
        worker.execute();
    }

    private void addSelectedProductToCart() {
        int selectedViewRow = productTable.getSelectedRow();
        if (selectedViewRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a product first.", "No Product Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = productTable.convertRowIndexToModel(selectedViewRow);
        String productId = (String) tableModel.getValueAt(modelRow, 0);
        String productName = (String) tableModel.getValueAt(modelRow, 1);
        int quantityToAdd = (Integer) quantitySpinner.getValue();

        if (quantityToAdd <= 0) {
            JOptionPane.showMessageDialog(this, "Please select a quantity greater than zero.", "Invalid Quantity", JOptionPane.WARNING_MESSAGE);
            return;
        }

        System.out.println("User view: Adding Product ID: " + productId + ", Qty: " + quantityToAdd);
        if (cartManager == null || productManager == null) {
            JOptionPane.showMessageDialog(this, "Cart/Product service is unavailable.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        addToCartButton.setEnabled(false); // Disable during operation
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        SwingWorker<Boolean, Void> worker = new SwingWorker<Boolean, Void>() {
            private String errorMsg = null;
            private boolean stockIssue = false;

            @Override protected Boolean doInBackground() throws Exception {
                try {
                    // Re-check stock just before adding
                    Product p = productManager.getProductById(productId);
                    if (p == null) throw new InvalidProductIdException("Product '" + productName + "' no longer exists.");
                    if (p.getStock() < quantityToAdd) {
                        stockIssue = true;
                        throw new NoQuantityLeftException("Only " + p.getStock() + " of '" + p.getName() + "' left.");
                    }
                    cartManager.addToCart(productId, quantityToAdd);
                    return true; // Success
                } catch (NoQuantityLeftException | InvalidProductIdException | SQLException | IllegalArgumentException e) {
                    errorMsg = e.getMessage();
                    System.err.println("Error adding to cart (background): " + e.getMessage());
                    return false;
                }
            }

            @Override protected void done() {
                try {
                    boolean success = get();
                    if (success) {
                        JOptionPane.showMessageDialog(UserProductView.this, quantityToAdd + " x " + productName + " added to cart!", "Item Added", JOptionPane.INFORMATION_MESSAGE);
                        if (SwingUtilities.getWindowAncestor(UserProductView.this) instanceof UserDashboard) {
                            ((UserDashboard) SwingUtilities.getWindowAncestor(UserProductView.this)).switchToCartTab();
                        }
                        // Refresh details after adding (stock might have changed for this user)
                        handleTableSelectionChange();
                    } else {
                        if (stockIssue) {
                            JOptionPane.showMessageDialog(UserProductView.this, errorMsg, "Stock Issue", JOptionPane.WARNING_MESSAGE);
                            refreshProductTable(); // Refresh full table if stock was the issue
                        } else {
                            JOptionPane.showMessageDialog(UserProductView.this, "Error adding item: " + errorMsg, "Add to Cart Error", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                } catch (Exception e) {
                     JOptionPane.showMessageDialog(UserProductView.this, "Unexpected error processing add-to-cart.", "Error", JOptionPane.ERROR_MESSAGE);
                     System.err.println("Error processing add-to-cart result: " + e.getMessage()); e.printStackTrace();
                 } finally {
                    setCursor(Cursor.getDefaultCursor());
                     // Re-enable button only if product still selected and in stock
                     handleTableSelectionChange();
                 }
            }
        };
        worker.execute();
    }
}