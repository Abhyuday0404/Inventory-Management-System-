package gui;

import core.TechTroveTheme;
import models.Product;
import managers.ProductManager;
import exceptions.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Vector;
import java.util.regex.PatternSyntaxException;

/**
 * JPanel for managing products (Add, Edit, Delete, View, Search).
 * Intended to be used within the AdminDashboard.
 */
public class ProductManagementPanel extends JPanel {

    private ProductManager productManager;
    private JTable productTable;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> sorter;
    private JButton addButton, editButton, deleteButton, refreshButton;
    private JTextField searchField;
    private JButton searchButton;

    // --- Scroll Pane References ---
    private JScrollPane tableScrollPane;
    private JScrollPane descriptionScrollPane; // For the dialog

    // --- Fields for the Add/Edit Dialog ---
    private JTextField idField;
    private JTextField nameField;
    private JTextField brandField;
    private JTextField modelField;
    private JTextField priceField;
    private JTextField stockField;
    private JTextField mfgDateField;
    private JTextField categoryIdField;
    private JTextField imageUrlField;
    private JTextArea descriptionArea;
    // --- End Dialog Fields ---

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");


    public ProductManagementPanel() {
        try {
            productManager = new ProductManager();
        } catch (SQLException e) {
            System.err.println("FATAL: Could not initialize ProductManager: " + e.getMessage());
            setupErrorUI("Product service unavailable. Cannot manage products.");
            return;
        } catch (Exception e) {
             System.err.println("FATAL: Unexpected error initializing ProductManager: " + e.getMessage());
             e.printStackTrace();
             setupErrorUI("Unexpected error initializing product management.");
             return;
        }
        initComponents();
        setupLayout();
        applyTheme();
        setupListeners();
        refreshProductTable();
    }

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
        String[] columnNames = {"ID", "Name", "Brand", "Model", "Price", "Stock", "Mfg Date", "Category", "Image URL"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        productTable = new JTable(tableModel);
        productTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        productTable.setAutoCreateRowSorter(true);
        sorter = new TableRowSorter<>(tableModel);
        productTable.setRowSorter(sorter);

        addButton = new JButton("Add Product");
        editButton = new JButton("Edit Selected");
        deleteButton = new JButton("Delete Selected");
        refreshButton = new JButton("Refresh List");
        searchField = new JTextField(25);
        searchButton = new JButton("Filter"); // Changed label

        addButton.setToolTipText("Add a new electronic product.");
        editButton.setToolTipText("Edit the selected product.");
        deleteButton.setToolTipText("Remove the selected product.");
        refreshButton.setToolTipText("Reload product list from database.");
        searchButton.setToolTipText("Filter list by Name, Brand, or Model.");
        searchField.setToolTipText("Enter text to filter by Name/Brand/Model. Press Enter or click Filter.");
    }

    private void setupLayout() {
        setLayout(new BorderLayout(10, 10));
        setBorder(TechTroveTheme.PANEL_PADDING);

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        topPanel.add(new JLabel("Filter:"));
        topPanel.add(searchField);
        topPanel.add(searchButton);
        topPanel.add(Box.createHorizontalGlue());
        topPanel.add(refreshButton);

        tableScrollPane = new JScrollPane(productTable);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        bottomPanel.add(addButton);
        bottomPanel.add(editButton);
        bottomPanel.add(deleteButton);

        add(topPanel, BorderLayout.NORTH);
        add(tableScrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void applyTheme() {
        this.setBackground(TechTroveTheme.BACKGROUND_COLOR);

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

        tableScrollPane.setBorder(TechTroveTheme.SCROLL_PANE_BORDER);
        tableScrollPane.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);

        ((JPanel)getComponent(0)).setOpaque(false);
        ((JPanel)getComponent(2)).setOpaque(false);

        JButton[] buttons = {addButton, editButton, deleteButton, refreshButton, searchButton};
        for (JButton btn : buttons) {
            btn.setFont(TechTroveTheme.BUTTON_FONT);
            btn.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.setBorder(TechTroveTheme.BUTTON_PADDING);
            if (btn == addButton) btn.setBackground(TechTroveTheme.SUCCESS_COLOR);
            else if (btn == editButton) btn.setBackground(TechTroveTheme.PRIMARY_COLOR);
            else if (btn == deleteButton) btn.setBackground(TechTroveTheme.ERROR_COLOR);
            else btn.setBackground(TechTroveTheme.SECONDARY_COLOR);
        }

        ((JLabel)((JPanel)getComponent(0)).getComponent(0)).setFont(TechTroveTheme.BODY_FONT);
        searchField.setFont(TechTroveTheme.BODY_FONT);
        searchField.setBorder(TechTroveTheme.INPUT_BORDER);
        searchField.setCaretColor(TechTroveTheme.PRIMARY_COLOR);
    }

    private void setupListeners() {
        addButton.addActionListener(e -> showProductDialog(null));
        editButton.addActionListener(e -> editSelectedProduct());
        deleteButton.addActionListener(e -> deleteSelectedProduct());
        refreshButton.addActionListener(e -> refreshProductTable());
        searchButton.addActionListener(e -> applyTableFilter());
        searchField.addActionListener(e -> applyTableFilter());

        productTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean rowSelected = productTable.getSelectedRow() != -1;
                editButton.setEnabled(rowSelected);
                deleteButton.setEnabled(rowSelected);
            }
        });
        editButton.setEnabled(false);
        deleteButton.setEnabled(false);
    }

    private void refreshProductTable() {
         System.out.println("Refreshing product table...");
         if (productManager == null) {
             System.err.println("ProductManager is null. Cannot refresh table.");
             return;
        }

        int selectedRowView = productTable.getSelectedRow();
        String selectedProductId = null;
        if(selectedRowView >= 0) {
             int modelRow = productTable.convertRowIndexToModel(selectedRowView);
             selectedProductId = (String) tableModel.getValueAt(modelRow, 0);
        }
        final String finalSelectedProductId = selectedProductId; // Effectively final for use in worker

        SwingWorker<List<Product>, Void> worker = new SwingWorker<List<Product>, Void>() {
            @Override protected List<Product> doInBackground() throws Exception { return productManager.getAllProducts(); }
            @Override protected void done() {
                try {
                    List<Product> products = get();
                    tableModel.setRowCount(0);
                    for (Product p : products) {
                        tableModel.addRow(new Object[]{
                            p.getProductId(), p.getName(),
                            p.getBrand() != null ? p.getBrand() : "",
                            p.getModel() != null ? p.getModel() : "",
                            String.format("%.2f", p.getPrice()), p.getStock(),
                            p.getManufactureDate() != null ? p.getManufactureDate().format(DATE_FORMATTER) : "N/A",
                            p.getCategoryId() != null ? p.getCategoryId() : "",
                            p.getImageUrl() != null ? p.getImageUrl() : "" });
                    }
                    // Restore selection
                     if (finalSelectedProductId != null) {
                         for(int i=0; i<tableModel.getRowCount(); i++){
                             if(finalSelectedProductId.equals(tableModel.getValueAt(i, 0))) {
                                 int viewRow = productTable.convertRowIndexToView(i);
                                 if(viewRow >= 0){ productTable.setRowSelectionInterval(viewRow, viewRow); }
                                 break;
                             }
                         }
                     }
                    System.out.println("Product table refreshed. Rows: " + products.size());
                } catch (Exception e) {
                     System.err.println("Error refreshing product table: " + e.getMessage());
                     e.printStackTrace();
                     if (!(e instanceof java.util.concurrent.CancellationException)) {
                        JOptionPane.showMessageDialog(ProductManagementPanel.this, "Error loading products: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        };
         worker.execute();
    }

    private void applyTableFilter() {
        String searchText = searchField.getText().trim();
        try {
            if (searchText.isEmpty()) { sorter.setRowFilter(null); }
            else {
                RowFilter<DefaultTableModel, Object> rf = RowFilter.regexFilter("(?i)" + searchText, 1, 2, 3); // Name, Brand, Model
                sorter.setRowFilter(rf);
                 if (productTable.getRowCount() == 0) { JOptionPane.showMessageDialog(this, "No products match filter: '" + searchText + "'", "Filter Results", JOptionPane.INFORMATION_MESSAGE); }
            }
        } catch (PatternSyntaxException e) { JOptionPane.showMessageDialog(this, "Invalid search pattern.", "Filter Error", JOptionPane.WARNING_MESSAGE); sorter.setRowFilter(null); }
    }

    private void editSelectedProduct() {
        int selectedRowView = productTable.getSelectedRow();
        if (selectedRowView >= 0) {
            int modelRow = productTable.convertRowIndexToModel(selectedRowView);
            String productId = (String) tableModel.getValueAt(modelRow, 0);
            if (productManager == null) return;

            SwingWorker<Product, Void> worker = new SwingWorker<Product, Void>() {
                @Override protected Product doInBackground() throws Exception { return productManager.getProductById(productId); }
                @Override protected void done() {
                    try {
                        Product productToEdit = get();
                        if (productToEdit != null) { showProductDialog(productToEdit); }
                        else { JOptionPane.showMessageDialog(ProductManagementPanel.this, "Product (ID: " + productId + ") not found.", "Error", JOptionPane.ERROR_MESSAGE); refreshProductTable(); }
                    } catch (Exception e) { JOptionPane.showMessageDialog(ProductManagementPanel.this, "Error fetching product details: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE); System.err.println("Error fetching product for edit: " + e.getMessage()); e.printStackTrace(); }
                }
            };
            worker.execute();
        }
    }

    private void deleteSelectedProduct() {
        int selectedRowView = productTable.getSelectedRow();
        if (selectedRowView >= 0) {
            int modelRow = productTable.convertRowIndexToModel(selectedRowView);
            String productId = (String) tableModel.getValueAt(modelRow, 0);
            String productName = (String) tableModel.getValueAt(modelRow, 1);

            int confirm = JOptionPane.showConfirmDialog(this, "Delete Product '" + productName + "' (ID: " + productId + ")?\nThis cannot be undone.", "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirm == JOptionPane.YES_OPTION) {
                if (productManager == null) return;
                 SwingWorker<Boolean, String> worker = new SwingWorker<Boolean, String>() { // Return String for error message
                     @Override protected Boolean doInBackground() throws Exception {
                         try { productManager.deleteProduct(productId); return true; }
                         catch (InvalidProductIdException | SQLException e) {
                             System.err.println("Error deleting product (background): " + e.getMessage());
                             if (e instanceof SQLException && e.getMessage().toLowerCase().contains("foreign key constraint fails")) {
                                 throw new RuntimeException("Cannot delete: Product is referenced in carts or orders."); // Use Runtime to pass specific message
                             }
                             throw e; // Re-throw other errors
                         }
                     }
                     @Override protected void done() {
                         try {
                             boolean success = get();
                             if (success) { JOptionPane.showMessageDialog(ProductManagementPanel.this, "Product '" + productName + "' deleted.", "Success", JOptionPane.INFORMATION_MESSAGE); refreshProductTable(); }
                         } catch (Exception e) {
                             String errorMsg = "Failed to delete product.";
                              if (e.getCause() instanceof InvalidProductIdException) { errorMsg = e.getCause().getMessage(); refreshProductTable(); }
                              else if (e.getCause() instanceof RuntimeException && e.getCause().getMessage().startsWith("Cannot delete")) { errorMsg = e.getCause().getMessage();}
                              else if (e.getCause() instanceof SQLException) { errorMsg = "Database error during deletion."; System.err.println(e.getCause().getMessage());}
                              else { System.err.println("Error processing delete result: " + e.getMessage()); e.printStackTrace(); }
                              JOptionPane.showMessageDialog(ProductManagementPanel.this, errorMsg, "Deletion Failed", JOptionPane.ERROR_MESSAGE);
                         }
                     }
                 };
                 worker.execute();
            }
        }
    }

    private void showProductDialog(Product product) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Product Details", true);
        boolean isEditMode = (product != null);
        dialog.setTitle(isEditMode ? "Edit Product Details" : "Add New Product");
        initializeDialogFields(product);
        JPanel formPanel = createDialogFormPanel();
        JPanel buttonPanel = createDialogButtonPanel(dialog, isEditMode);
        applyDialogTheme(formPanel);
        applyDialogButtonTheme(buttonPanel);
        dialog.setLayout(new BorderLayout());
        dialog.add(formPanel, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.setMinimumSize(new Dimension(550, 600));
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void initializeDialogFields(Product product) {
        idField = new JTextField(20); nameField = new JTextField(20); brandField = new JTextField(20);
        modelField = new JTextField(20); priceField = new JTextField(10); stockField = new JTextField(5);
        mfgDateField = new JTextField(10); categoryIdField = new JTextField(10); imageUrlField = new JTextField(20);
        descriptionArea = new JTextArea(5, 20); descriptionArea.setLineWrap(true); descriptionArea.setWrapStyleWord(true);
        idField.setEditable(false); idField.setBackground(Color.lightGray);

        if (product != null) {
            idField.setText(product.getProductId()); nameField.setText(product.getName());
            brandField.setText(product.getBrand() != null ? product.getBrand() : "");
            modelField.setText(product.getModel() != null ? product.getModel() : "");
            priceField.setText(String.valueOf(product.getPrice())); stockField.setText(String.valueOf(product.getStock()));
            mfgDateField.setText(product.getManufactureDate() != null ? product.getManufactureDate().format(DATE_FORMATTER) : "");
            categoryIdField.setText(product.getCategoryId() != null ? product.getCategoryId() : "");
            imageUrlField.setText(product.getImageUrl() != null ? product.getImageUrl() : "");
            descriptionArea.setText(product.getDescription() != null ? product.getDescription() : "");
            mfgDateField.setForeground(TechTroveTheme.TEXT_COLOR);
        } else {
            mfgDateField.setText("YYYY-MM-DD"); mfgDateField.setForeground(Color.GRAY);
            mfgDateField.addFocusListener(new java.awt.event.FocusAdapter() {
                public void focusGained(java.awt.event.FocusEvent evt) { if ("YYYY-MM-DD".equals(mfgDateField.getText())) { mfgDateField.setText(""); mfgDateField.setForeground(TechTroveTheme.TEXT_COLOR); } }
                public void focusLost(java.awt.event.FocusEvent evt) { if (mfgDateField.getText().isEmpty()) { mfgDateField.setText("YYYY-MM-DD"); mfgDateField.setForeground(Color.GRAY); } }
            });
        }
    }

    private JPanel createDialogFormPanel() {
        JPanel formPanel = new JPanel(new GridBagLayout()); formPanel.setBorder(TechTroveTheme.PANEL_PADDING);
        GridBagConstraints gbc = new GridBagConstraints(); gbc.anchor = GridBagConstraints.WEST; gbc.insets = new Insets(5, 5, 5, 15);
        java.util.function.BiConsumer<Integer, Component[]> addRow = (row, comps) -> {
            gbc.gridx=0; gbc.gridy=row; gbc.gridwidth=1; gbc.fill=GridBagConstraints.NONE; gbc.weightx=0; formPanel.add(comps[0], gbc);
            gbc.gridx=1; gbc.gridy=row; gbc.gridwidth=GridBagConstraints.REMAINDER; gbc.fill=GridBagConstraints.HORIZONTAL; gbc.weightx=1.0; formPanel.add(comps[1], gbc);
        };
        addRow.accept(0, new Component[]{new JLabel("Product ID:"), idField});
        addRow.accept(1, new Component[]{new JLabel("Name*:"), nameField}); addRow.accept(2, new Component[]{new JLabel("Brand:"), brandField});
        addRow.accept(3, new Component[]{new JLabel("Model:"), modelField}); addRow.accept(4, new Component[]{new JLabel("Price*:"), priceField});
        addRow.accept(5, new Component[]{new JLabel("Stock*:"), stockField}); addRow.accept(6, new Component[]{new JLabel("Mfg Date ("+DATE_FORMATTER.toString()+"):"), mfgDateField});
        addRow.accept(7, new Component[]{new JLabel("Category ID:"), categoryIdField}); addRow.accept(8, new Component[]{new JLabel("Image URL:"), imageUrlField});
        gbc.gridx=0; gbc.gridy=9; gbc.gridwidth=1; gbc.fill=GridBagConstraints.NONE; gbc.anchor=GridBagConstraints.NORTHWEST; formPanel.add(new JLabel("Description:"), gbc);
        gbc.gridx=1; gbc.gridy=9; gbc.gridwidth=GridBagConstraints.REMAINDER; gbc.fill=GridBagConstraints.BOTH; gbc.weightx=1.0; gbc.weighty=1.0;
        descriptionScrollPane = new JScrollPane(descriptionArea); descriptionScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED); descriptionScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER); formPanel.add(descriptionScrollPane, gbc);
        return formPanel;
    }

    private JPanel createDialogButtonPanel(JDialog dialog, boolean isEditMode) {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton saveButton = new JButton(isEditMode ? "Save Changes" : "Add Product");
        JButton cancelButton = new JButton("Cancel");
        saveButton.addActionListener(e -> saveProductData(dialog, isEditMode));
        cancelButton.addActionListener(e -> dialog.dispose());
        buttonPanel.add(saveButton); buttonPanel.add(cancelButton);
        return buttonPanel;
    }

    private void applyDialogTheme(JPanel formPanel) {
        formPanel.setBackground(TechTroveTheme.BACKGROUND_COLOR);
        for (Component comp : formPanel.getComponents()) {
            comp.setFont(TechTroveTheme.BODY_FONT);
            if (comp instanceof JLabel) { ((JLabel) comp).setForeground(TechTroveTheme.TEXT_COLOR); }
            else if (comp instanceof JTextField) {
                ((JTextField) comp).setBorder(TechTroveTheme.INPUT_BORDER);
                ((JTextField) comp).setCaretColor(TechTroveTheme.PRIMARY_COLOR);
                 if (comp != idField) comp.setBackground(TechTroveTheme.INPUT_BACKGROUND);
            } else if (comp == descriptionScrollPane) {
                 descriptionScrollPane.setBorder(TechTroveTheme.SCROLL_PANE_BORDER);
                 descriptionScrollPane.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);
                 descriptionArea.setFont(TechTroveTheme.BODY_FONT); descriptionArea.setBackground(TechTroveTheme.INPUT_BACKGROUND);
                 descriptionArea.setForeground(TechTroveTheme.TEXT_COLOR); descriptionArea.setCaretColor(TechTroveTheme.PRIMARY_COLOR);
                 descriptionArea.setMargin(new Insets(5, 5, 5, 5));
             }
        }
    }

    private void applyDialogButtonTheme(JPanel buttonPanel) {
         buttonPanel.setBackground(TechTroveTheme.BACKGROUND_COLOR);
         for(Component comp : buttonPanel.getComponents()) {
             if (comp instanceof JButton) {
                 JButton btn = (JButton) comp; btn.setFont(TechTroveTheme.BUTTON_FONT); btn.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
                 btn.setBorder(TechTroveTheme.BUTTON_PADDING); btn.setFocusPainted(false); btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                 if (btn.getText().contains("Cancel")) btn.setBackground(TechTroveTheme.SECONDARY_COLOR); else btn.setBackground(TechTroveTheme.SUCCESS_COLOR);
             }
         }
     }

    private void saveProductData(JDialog dialog, boolean isEditMode) {
        if (productManager == null) { JOptionPane.showMessageDialog(dialog, "Product service unavailable.", "Error", JOptionPane.ERROR_MESSAGE); return; }

        // --- Final Variable Declarations for SwingWorker Access ---
        final String name = nameField.getText().trim();
        final String priceStr = priceField.getText().trim();
        final String stockStr = stockField.getText().trim();
        final String dateStr = mfgDateField.getText().trim();
        final String brand = brandField.getText().trim();
        final String model = modelField.getText().trim();
        final String categoryId = categoryIdField.getText().trim();
        final String imageUrl = imageUrlField.getText().trim();
        final String description = descriptionArea.getText().trim();
        // productId needs to be effectively final - get it *before* the worker
        final String productId = isEditMode ? idField.getText() : null;

        // --- Validation (Before Worker) ---
        if (name.isEmpty() || priceStr.isEmpty() || stockStr.isEmpty()) { JOptionPane.showMessageDialog(dialog, "* Name, Price, and Stock are required.", "Validation Error", JOptionPane.WARNING_MESSAGE); return; }

        double price; int stock; LocalDate mfgDate = null;
        try { price = Double.parseDouble(priceStr); if (price < 0) throw new InvalidPriceException("Price cannot be negative."); }
        catch (NumberFormatException | InvalidPriceException ex) { JOptionPane.showMessageDialog(dialog, "Invalid Price: " + ex.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE); priceField.requestFocus(); return; }
        final double finalPrice = price; // Final for worker

        try { stock = Integer.parseInt(stockStr); if (stock < 0) throw new InvalidQuantityException("Stock cannot be negative."); }
        catch (NumberFormatException | InvalidQuantityException ex) { JOptionPane.showMessageDialog(dialog, "Invalid Stock: " + ex.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE); stockField.requestFocus(); return; }
        final int finalStock = stock; // Final for worker

        if (!dateStr.isEmpty() && !"YYYY-MM-DD".equals(dateStr)) {
            try { mfgDate = LocalDate.parse(dateStr, DATE_FORMATTER); }
            catch (DateTimeParseException ex) { JOptionPane.showMessageDialog(dialog, "Invalid Date format. Use YYYY-MM-DD.", "Validation Error", JOptionPane.WARNING_MESSAGE); mfgDateField.requestFocus(); return; }
        }
        final LocalDate finalMfgDate = mfgDate; // Final for worker

        // --- Perform Save in Background ---
        JButton saveButton = findDialogSaveButton(dialog);
        if (saveButton != null) saveButton.setEnabled(false);
        dialog.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        SwingWorker<Boolean, Void> worker = new SwingWorker<Boolean, Void>() {
            private String errorMsg = null;
            @Override
            protected Boolean doInBackground() throws Exception {
                try {
                    if (isEditMode) {
                        // Use final variables here
                        Product updatedProduct = new Product(productId, name, brand, model, description, finalPrice, finalStock, finalMfgDate, categoryId, imageUrl);
                        productManager.editProduct(updatedProduct);
                    } else {
                         // Use final variables here
                        productManager.addProduct(name, brand, model, description, finalPrice, finalStock, finalMfgDate, categoryId, imageUrl);
                    }
                    return true; // Success
                } catch (InvalidPriceException | InvalidQuantityException | InvalidProductIdException | IllegalArgumentException | SQLException e) {
                    errorMsg = e.getMessage();
                    System.err.println("Error saving product data (background): " + e.getMessage());
                     if (e instanceof SQLException && e.getMessage().toLowerCase().contains("foreign key constraint fails") && e.getMessage().toLowerCase().contains("categoryid")){
                          errorMsg = "Invalid Category ID ('" + categoryId + "'). Category does not exist.";
                      }
                    return false; // Indicate failure
                }
            }

            @Override
            protected void done() {
                try {
                    boolean success = get();
                    if (success) {
                        JOptionPane.showMessageDialog(dialog, "Product " + (isEditMode ? "updated" : "added") + " successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                        dialog.dispose();
                        refreshProductTable();
                    } else {
                        JOptionPane.showMessageDialog(dialog, "Failed to save product.\n" + (errorMsg != null ? errorMsg : "Unknown error."), "Save Error", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception e) {
                     JOptionPane.showMessageDialog(dialog, "An unexpected error occurred during save processing.", "Error", JOptionPane.ERROR_MESSAGE);
                     System.err.println("Error processing save result: " + e.getMessage());
                     e.printStackTrace();
                } finally {
                     if (saveButton != null) saveButton.setEnabled(true);
                     dialog.setCursor(Cursor.getDefaultCursor());
                }
            }
        };
        worker.execute();
    }

     private JButton findDialogSaveButton(JDialog dialog) {
         Container contentPane = dialog.getContentPane();
         if (contentPane.getLayout() instanceof BorderLayout) {
             Component southComponent = ((BorderLayout)contentPane.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
             if (southComponent instanceof JPanel) {
                 JPanel buttonPanel = (JPanel) southComponent;
                 for (Component comp : buttonPanel.getComponents()) {
                     if (comp instanceof JButton) {
                         String text = ((JButton) comp).getText();
                         if (text.contains("Save") || text.contains("Add")) { return (JButton) comp; }
                     }
                 }
             }
         }
         return null;
     }
}