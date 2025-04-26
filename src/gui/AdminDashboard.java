package gui;

import core.TechTroveTheme;
import app.MainLoginFrame;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.SQLException; // Keep for potential init errors
import java.util.HashMap;
import java.util.Map;

/**
 * The main dashboard window for administrators.
 * Uses a sidebar for navigation and CardLayout for content display.
 */
public class AdminDashboard extends JFrame {

    private String adminUserId;

    // --- Layout Components ---
    private CardLayout cardLayout;
    private JPanel contentPanel;
    private JPanel sidebarPanel;
    private JPanel topPanel;

    // --- View Panels ---
    private ProductManagementPanel productManagementPanel = null;
    private AdminOrderView adminOrderViewPanel = null;
    private AdminFeedbackView adminFeedbackViewPanel = null;

    // --- Navigation ---
    private HashMap<String, JButton> navButtons;
    private static final String PRODUCTS_CARD = "ManageProducts";
    private static final String ORDERS_CARD = "ViewOrders";
    private static final String FEEDBACK_CARD = "ViewFeedback";
    private String currentCard = PRODUCTS_CARD; // Default view

    public AdminDashboard(String userId) {
        this.adminUserId = userId;
        this.navButtons = new HashMap<>();

        initComponents();    // Init content panels
        setupMainLayout(); // Setup overall layout
        applyTheme();
        configureFrame();

        cardLayout.show(contentPanel, currentCard); // Show default panel
        updateButtonSelection(currentCard); // Highlight default button

        System.out.println("Admin Dashboard initialized for UserID: " + userId);
    }

    /** Initializes the panels to be shown in the content area. */
    private void initComponents() {
        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBorder(BorderFactory.createLineBorder(TechTroveTheme.BORDER_COLOR));

        // Init Product Panel
        try {
            productManagementPanel = new ProductManagementPanel();
            contentPanel.add(createScrollPane(productManagementPanel), PRODUCTS_CARD);
        } catch (Exception e) { handlePanelInitError("Product Management", PRODUCTS_CARD, e); }

        // Init Order Panel
        try {
            adminOrderViewPanel = new AdminOrderView();
            contentPanel.add(createScrollPane(adminOrderViewPanel), ORDERS_CARD);
        } catch (Exception e) { handlePanelInitError("Order View", ORDERS_CARD, e); }

        // Init Feedback Panel
        try {
            adminFeedbackViewPanel = new AdminFeedbackView();
            contentPanel.add(createScrollPane(adminFeedbackViewPanel), FEEDBACK_CARD);
        } catch (Exception e) { handlePanelInitError("Feedback View", FEEDBACK_CARD, e); }
    }

    /** Wraps a panel in a JScrollPane. */
    private JScrollPane createScrollPane(JPanel panel) {
        JScrollPane scrollPane = new JScrollPane(panel);
        scrollPane.setBorder(null);
        return scrollPane;
    }

    /** Adds an error panel to CardLayout if panel init fails. */
    private void handlePanelInitError(String panelName, String cardName, Exception e) {
        System.err.println("Error initializing " + panelName + " Panel: " + e.getMessage());
        e.printStackTrace();
        contentPanel.add(createErrorPanel("Error loading " + panelName + "."), cardName);
    }

    /** Sets up BorderLayout, Sidebar, Content Area, Top Bar. */
    private void setupMainLayout() {
        setLayout(new BorderLayout());

        // --- Top Panel (Title & Logout) ---
        topPanel = new JPanel(new BorderLayout());
        JLabel titleLabel = new JLabel("TechTrove Admin Dashboard", SwingConstants.CENTER);
        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> performLogout());
        topPanel.add(titleLabel, BorderLayout.CENTER);
        topPanel.add(logoutButton, BorderLayout.EAST);

        // --- Sidebar Panel (Navigation) ---
        sidebarPanel = new JPanel();
        sidebarPanel.setLayout(new BoxLayout(sidebarPanel, BoxLayout.Y_AXIS));
        sidebarPanel.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 5));

        JLabel sidebarTitle = new JLabel("Admin Tools");
        sidebarTitle.setFont(TechTroveTheme.HEADER_FONT.deriveFont(20f));
        sidebarTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        sidebarPanel.add(sidebarTitle);
        sidebarPanel.add(Box.createRigidArea(new Dimension(0, 20)));

        // Add Navigation Buttons
        addNavButton("Manage Products", PRODUCTS_CARD);
        addNavButton("View Orders", ORDERS_CARD);
        addNavButton("View Feedback", FEEDBACK_CARD);
        sidebarPanel.add(Box.createVerticalGlue());

        // --- Add to Frame ---
        add(topPanel, BorderLayout.NORTH);
        add(sidebarPanel, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);
    }

    /** Creates and adds a navigation button to the sidebar. */
    private void addNavButton(String text, final String cardName) {
        JButton button = new JButton(text);
        button.setMargin(new Insets(10, 15, 10, 15));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height + 10));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        button.addActionListener((ActionEvent e) -> {
            cardLayout.show(contentPanel, cardName);
            currentCard = cardName;
            updateButtonSelection(cardName);
        });

        sidebarPanel.add(button);
        sidebarPanel.add(Box.createRigidArea(new Dimension(0, 8)));
        navButtons.put(cardName, button);
    }

    /** Updates button styles based on selection. */
    private void updateButtonSelection(String selectedCardName) {
       for(Map.Entry<String, JButton> entry : navButtons.entrySet()) {
           JButton button = entry.getValue();
           boolean isSelected = entry.getKey().equals(selectedCardName);

           button.setContentAreaFilled(isSelected);
           button.setOpaque(isSelected);
           button.setBackground(isSelected ? TechTroveTheme.ACCENT_COLOR : sidebarPanel.getBackground());
           button.setForeground(isSelected ? TechTroveTheme.TEXT_COLOR : TechTroveTheme.TEXT_COLOR_LIGHT);
           button.setBorder(isSelected ?
               BorderFactory.createCompoundBorder(
                   BorderFactory.createMatteBorder(0, 4, 0, 0, TechTroveTheme.PRIMARY_COLOR),
                   BorderFactory.createEmptyBorder(8, 11, 8, 15) // T L B R
               ) : TechTroveTheme.BUTTON_PADDING);
       }
    }

    /** Applies theme to dashboard components. */
    private void applyTheme() {
        getContentPane().setBackground(TechTroveTheme.BACKGROUND_COLOR);

        // Top Panel
        topPanel.setBackground(TechTroveTheme.PRIMARY_COLOR);
        ((JLabel)topPanel.getComponent(0)).setFont(TechTroveTheme.SUBHEADER_FONT);
        ((JLabel)topPanel.getComponent(0)).setForeground(TechTroveTheme.TEXT_COLOR_LIGHT);
        JButton logoutButton = (JButton)topPanel.getComponent(1);
        logoutButton.setFont(TechTroveTheme.SMALL_FONT);
        logoutButton.setBackground(TechTroveTheme.ERROR_COLOR);
        logoutButton.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
        logoutButton.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        // Sidebar
        Color sidebarBg = TechTroveTheme.TEXT_COLOR.darker();
        sidebarPanel.setBackground(sidebarBg);
        ((JLabel)sidebarPanel.getComponent(0)).setForeground(TechTroveTheme.ACCENT_COLOR);

        // Style Navigation Buttons (initial state)
        for(JButton button : navButtons.values()) {
            button.setFont(TechTroveTheme.BODY_FONT_BOLD);
            button.setHorizontalAlignment(SwingConstants.LEFT);
            // Initial non-selected state is set by updateButtonSelection
        }
         // Apply initial selection style
        updateButtonSelection(currentCard);
    }

    /** Configures frame properties. */
    private void configureFrame() {
        setTitle("TechTrove - Admin Dashboard (User: " + adminUserId + ")");
        setMinimumSize(new Dimension(900, 650));
        setSize(1100, 750);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    /** Handles logout. */
    private void performLogout() {
        int choice = JOptionPane.showConfirmDialog(this, "Logout?", "Confirm Logout", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) { this.dispose(); SwingUtilities.invokeLater(() -> new MainLoginFrame().setVisible(true)); }
    }

    /** Creates an error panel. */
    private JPanel createErrorPanel(String errorMessage) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(TechTroveTheme.BACKGROUND_COLOR);
        JLabel label = new JLabel("<html><center>" + errorMessage + "<br>Service unavailable.</center></html>", SwingConstants.CENTER);
        label.setFont(TechTroveTheme.BODY_FONT_BOLD); label.setForeground(TechTroveTheme.ERROR_COLOR);
        panel.add(label); return panel;
    }
}