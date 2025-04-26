package gui;

import core.TechTroveTheme;
import app.MainLoginFrame;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.SQLException;
import java.util.HashMap; // To store navigation buttons
import java.util.Map;


/**
 * The main dashboard window for regular users (customers).
 * Uses a sidebar for navigation and CardLayout for content display.
 */
public class UserDashboard extends JFrame {

    private String userId;

    // --- Layout Components ---
    private CardLayout cardLayout;
    private JPanel contentPanel; // Panel using CardLayout for main content
    private JPanel sidebarPanel; // Panel for the navigation buttons
    private JPanel topPanel;     // Panel for title and logout

    // --- View Panels (nullable for error handling) ---
    private UserProductView productViewPanel = null;
    private UserCartView cartViewPanel = null;
    private UserOrderHistoryPanel orderHistoryPanel = null;
    private UserFeedbackPanel feedbackPanel = null;

    // --- Navigation Button Mapping ---
    private HashMap<String, JButton> navButtons; // Store buttons for styling selected state
    private static final String BROWSE_CARD = "BrowseProducts";
    private static final String CART_CARD = "ShoppingCart";
    private static final String HISTORY_CARD = "OrderHistory";
    private static final String FEEDBACK_CARD = "GiveFeedback";
    private String currentCard = BROWSE_CARD; // Track currently selected card

    public UserDashboard(String userId) {
        this.userId = userId;
        this.navButtons = new HashMap<>();

        initComponents();    // Initialize content panels
        setupMainLayout(); // Setup sidebar, content area, top bar
        applyTheme();
        configureFrame();

        // Show the initial panel (e.g., Browse Products)
        cardLayout.show(contentPanel, currentCard);
        updateButtonSelection(currentCard); // Highlight the first button

        System.out.println("User Dashboard initialized for UserID: " + userId);
    }

    /** Initializes the panels that will be displayed in the content area. */
    private void initComponents() {
        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBorder(BorderFactory.createLineBorder(TechTroveTheme.BORDER_COLOR)); // Border around content

        // Initialize each panel within a try-catch, add to contentPanel
        try {
            productViewPanel = new UserProductView(userId);
            contentPanel.add(createScrollPane(productViewPanel), BROWSE_CARD); // Add with CARD_NAME
        } catch (Exception e) { handlePanelInitError("Product View", BROWSE_CARD, e); }

        try {
            cartViewPanel = new UserCartView(userId, this);
            contentPanel.add(createScrollPane(cartViewPanel), CART_CARD); // Add with CARD_NAME
        } catch (Exception e) { handlePanelInitError("Shopping Cart", CART_CARD, e); }

        try {
            orderHistoryPanel = new UserOrderHistoryPanel(userId);
            contentPanel.add(createScrollPane(orderHistoryPanel), HISTORY_CARD); // Add with CARD_NAME
        } catch (Exception e) { handlePanelInitError("Order History", HISTORY_CARD, e); }

        try {
            feedbackPanel = new UserFeedbackPanel(userId);
            contentPanel.add(createScrollPane(feedbackPanel), FEEDBACK_CARD); // Add with CARD_NAME
        } catch (Exception e) { handlePanelInitError("Feedback", FEEDBACK_CARD, e); }
    }

    /** Wraps a panel in a JScrollPane. */
     private JScrollPane createScrollPane(JPanel panel) {
         JScrollPane scrollPane = new JScrollPane(panel);
         scrollPane.setBorder(null); // No border on scrollpane itself
         return scrollPane;
     }

     /** Handles panel initialization errors by adding an error panel to the CardLayout. */
    private void handlePanelInitError(String panelName, String cardName, Exception e) {
         System.err.println("Error initializing " + panelName + " Panel: " + e.getMessage());
         e.printStackTrace();
         contentPanel.add(createErrorPanel("Error loading " + panelName + "."), cardName);
    }

    /** Sets up the main BorderLayout, sidebar, content area, and top bar. */
    private void setupMainLayout() {
        setLayout(new BorderLayout());

        // --- Top Panel (Title & Logout) ---
        topPanel = new JPanel(new BorderLayout());
        // Styling done in applyTheme

        JLabel titleLabel = new JLabel("Welcome to TechTrove!", SwingConstants.CENTER);
        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> performLogout());
        // Styling for title/logout done in applyTheme

        topPanel.add(titleLabel, BorderLayout.CENTER);
        topPanel.add(logoutButton, BorderLayout.EAST);

        // --- Sidebar Panel (Navigation) ---
        sidebarPanel = new JPanel();
        sidebarPanel.setLayout(new BoxLayout(sidebarPanel, BoxLayout.Y_AXIS)); // Stack components vertically
        sidebarPanel.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 5)); // Padding

        // Add Logo/Title to Sidebar
        JLabel sidebarTitle = new JLabel("TechTrove");
        sidebarTitle.setFont(TechTroveTheme.HEADER_FONT.deriveFont(20f)); // Slightly smaller header
        sidebarTitle.setAlignmentX(Component.CENTER_ALIGNMENT); // Center title
        sidebarPanel.add(sidebarTitle);
        sidebarPanel.add(Box.createRigidArea(new Dimension(0, 20))); // Spacer

        // Add Navigation Buttons
        addNavButton("Browse Products", BROWSE_CARD);
        addNavButton("Shopping Cart", CART_CARD);
        addNavButton("Order History", HISTORY_CARD);
        addNavButton("Give Feedback", FEEDBACK_CARD);
        sidebarPanel.add(Box.createVerticalGlue()); // Pushes buttons up

        // --- Add Components to Frame ---
        add(topPanel, BorderLayout.NORTH);
        add(sidebarPanel, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER); // Content panel takes up the rest
    }

    /** Helper to create and add a styled navigation button to the sidebar. */
    private void addNavButton(String text, final String cardName) {
        JButton button = new JButton(text);
        button.setMargin(new Insets(10, 15, 10, 15)); // Generous padding
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height + 10)); // Prevent vertical stretching, allow horizontal
        button.setAlignmentX(Component.CENTER_ALIGNMENT); // Center button horizontally
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // Action Listener to switch cards
        button.addActionListener((ActionEvent e) -> {
             cardLayout.show(contentPanel, cardName);
             currentCard = cardName; // Track current card
             updateButtonSelection(cardName); // Update button appearance

             // Refresh cart specifically when navigating to it
              if(CART_CARD.equals(cardName) && cartViewPanel != null) {
                   cartViewPanel.refreshCart();
               }
             // Refresh history specifically when navigating to it
              else if(HISTORY_CARD.equals(cardName) && orderHistoryPanel != null) {
                 // orderHistoryPanel.loadOrderHistory(); // Assuming it has a similar refresh method
                 // Let's skip auto-refresh on history/feedback for now unless explicitly requested
              }
        });

        sidebarPanel.add(button);
        sidebarPanel.add(Box.createRigidArea(new Dimension(0, 8))); // Space between buttons
        navButtons.put(cardName, button); // Store button for styling
    }

    /** Updates the appearance of navigation buttons based on the selected card. */
     private void updateButtonSelection(String selectedCardName) {
        for(Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            String cardName = entry.getKey();
            JButton button = entry.getValue();
             if(cardName.equals(selectedCardName)) {
                 // Style for selected button
                 button.setBackground(TechTroveTheme.ACCENT_COLOR); // Highlight color
                 button.setForeground(TechTroveTheme.TEXT_COLOR); // Dark text on accent
                 button.setOpaque(true); // Make background visible
                 button.setContentAreaFilled(true);
                 button.setBorder(BorderFactory.createCompoundBorder( // Add a subtle left border maybe?
                     BorderFactory.createMatteBorder(0, 4, 0, 0, TechTroveTheme.PRIMARY_COLOR),
                     BorderFactory.createEmptyBorder(8, 11, 8, 15) // T L B R (adjust left padding)
                 ));

            } else {
                 // Style for non-selected buttons (make look like labels)
                button.setBackground(sidebarPanel.getBackground()); // Match sidebar bg
                 button.setForeground(TechTroveTheme.TEXT_COLOR_LIGHT); // Light text on dark sidebar
                 button.setContentAreaFilled(false);
                 button.setOpaque(false);
                 button.setBorder(TechTroveTheme.BUTTON_PADDING); // Use standard padding border
             }
        }
     }

    /** Applies the theme colors and fonts to the main dashboard components. */
    private void applyTheme() {
        getContentPane().setBackground(TechTroveTheme.BACKGROUND_COLOR);

        // Top Panel
        topPanel.setBackground(TechTroveTheme.PRIMARY_COLOR);
        ((JLabel)topPanel.getComponent(0)).setFont(TechTroveTheme.SUBHEADER_FONT); // Title
        ((JLabel)topPanel.getComponent(0)).setForeground(TechTroveTheme.TEXT_COLOR_LIGHT);
        JButton logoutButton = (JButton)topPanel.getComponent(1); // Logout button
        logoutButton.setFont(TechTroveTheme.SMALL_FONT);
        logoutButton.setBackground(TechTroveTheme.ERROR_COLOR);
        logoutButton.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
        logoutButton.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        // Sidebar Panel
        Color sidebarBg = TechTroveTheme.TEXT_COLOR.darker(); // Dark background for sidebar
        sidebarPanel.setBackground(sidebarBg);
        ((JLabel)sidebarPanel.getComponent(0)).setForeground(TechTroveTheme.ACCENT_COLOR); // Sidebar Title

        // Style Navigation Buttons (initial non-selected state)
        for(JButton button : navButtons.values()) {
            button.setFont(TechTroveTheme.BODY_FONT_BOLD);
            button.setBackground(sidebarBg); // Transparent background effect
            button.setForeground(TechTroveTheme.TEXT_COLOR_LIGHT); // Light text
            button.setHorizontalAlignment(SwingConstants.LEFT);
             button.setContentAreaFilled(false);
             button.setOpaque(false);
            button.setBorder(TechTroveTheme.BUTTON_PADDING); // Reset border initially
        }
    }

    /** Configures the JFrame properties. */
    private void configureFrame() {
        setTitle("TechTrove - Customer Dashboard (User: " + userId + ")");
        setMinimumSize(new Dimension(900, 650)); // Increased minimum size
        setSize(1100, 750); // Adjusted default size
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    /** Handles the logout action. */
    private void performLogout() {
        // (Logout code remains the same)
        int choice = JOptionPane.showConfirmDialog(this, "Are you sure you want to logout?", "Logout Confirmation", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) { this.dispose(); SwingUtilities.invokeLater(() -> { new MainLoginFrame().setVisible(true); }); }
    }

    /** Switches the view to the Shopping Cart and refreshes it. */
    public void switchToCartTab() { // Renamed to reflect UI change, but keeps functionality
        if (cartViewPanel != null) {
             cardLayout.show(contentPanel, CART_CARD); // Show the cart card
             currentCard = CART_CARD;
             updateButtonSelection(CART_CARD);
             cartViewPanel.refreshCart(); // Refresh cart content
         } else { System.err.println("Cannot switch to cart view: panel not initialized."); }
    }

    /** Utility method to create an error panel for the CardLayout. */
    private JPanel createErrorPanel(String errorMessage) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(TechTroveTheme.BACKGROUND_COLOR);
        JLabel label = new JLabel("<html><center>" + errorMessage + "<br>Service unavailable.</center></html>", SwingConstants.CENTER);
        label.setFont(TechTroveTheme.BODY_FONT_BOLD); label.setForeground(TechTroveTheme.ERROR_COLOR);
        panel.add(label); return panel;
    }
}