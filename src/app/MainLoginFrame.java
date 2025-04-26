package app;

import core.TechTroveTheme;
import gui.AdminDashboard;
import gui.UserDashboard;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

/**
 * The main login window for the TechTrove application.
 * Allows users to select their role (User or Admin) and log in directly
 * using predefined default user/admin IDs. **No password required.**
 * WARNING: This provides NO security.
 */
public class MainLoginFrame extends JFrame {

    private JComboBox<String> roleComboBox;
    private JButton loginButton;
    private JLabel titleLabel;
    private JLabel statusLabel;

    // Default IDs (match those created in DatabaseConnection)
    // These MUST exist in the database for the dashboards to potentially work correctly.
    private final String DEFAULT_USER_ID = "USR_USER_DEF";
    private final String DEFAULT_ADMIN_ID = "USR_ADMIN_DEF"; // This is the *User ID* linked to the Admin role

    public MainLoginFrame() { // Correct constructor name
        initComponents();
        setupLayout();
        applyTheme();
        setupListeners();
        configureFrame();
    }

    /** Initializes the core Swing components. */
    private void initComponents() {
        titleLabel = new JLabel("TechTrove Access", SwingConstants.CENTER);
        roleComboBox = new JComboBox<>(new String[]{"Login as User", "Login as Admin"});
        loginButton = new JButton("Login");
        statusLabel = new JLabel("Select role and click Login.", SwingConstants.CENTER);
    }

    /** Configures the layout using GridBagLayout. */
    private void setupLayout() {
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(15, 30, 15, 30); // Adjusted padding
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridwidth = 1;

        // --- Row 0: Title ---
        gbc.gridx = 0; gbc.gridy = 0; gbc.weighty = 0.3;
        gbc.anchor = GridBagConstraints.PAGE_END;
        add(titleLabel, gbc);

        // --- Row 1: Role ComboBox ---
        gbc.gridy = 1; gbc.weighty = 0.1;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(10, 30, 10, 30);
        add(roleComboBox, gbc);

        // --- Row 2: Login Button ---
        gbc.gridy = 2; gbc.weighty = 0.1;
        gbc.insets = new Insets(25, 30, 15, 30); // More top padding
        add(loginButton, gbc);

        // --- Row 3: Status Label ---
        gbc.gridy = 3; gbc.weighty = 0.2;
        gbc.insets = new Insets(5, 30, 25, 30); // Bottom padding
        add(statusLabel, gbc);
    }

    /** Applies the custom theme to the components. */
    private void applyTheme() {
        getContentPane().setBackground(TechTroveTheme.BACKGROUND_COLOR);

        titleLabel.setFont(TechTroveTheme.HEADER_FONT);
        titleLabel.setForeground(TechTroveTheme.TEXT_COLOR);

        roleComboBox.setFont(TechTroveTheme.BODY_FONT);
        roleComboBox.setBackground(TechTroveTheme.INPUT_BACKGROUND);
        roleComboBox.setForeground(TechTroveTheme.TEXT_COLOR);

        loginButton.setFont(TechTroveTheme.BUTTON_FONT);
        loginButton.setBackground(TechTroveTheme.BUTTON_COLOR); // Use default button color
        loginButton.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
        loginButton.setFocusPainted(false);
        loginButton.setBorder(TechTroveTheme.BUTTON_PADDING);
        loginButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        statusLabel.setFont(TechTroveTheme.SMALL_FONT);
        statusLabel.setForeground(TechTroveTheme.SECONDARY_COLOR); // Default status color
    }

    /** Sets up listeners for component interactions. */
    private void setupListeners() {
        loginButton.addActionListener(e -> performLogin());
        // Make button default for Enter key
        getRootPane().setDefaultButton(loginButton);
    }

    /** Opens the selected dashboard without authentication using default IDs. */
    private void performLogin() {
        String selectedOption = (String) roleComboBox.getSelectedItem();

        setStatus("Loading dashboard...", false);
        loginButton.setEnabled(false);
        roleComboBox.setEnabled(false);

        SwingUtilities.invokeLater(() -> {
            try {
                if ("Login as Admin".equals(selectedOption)) {
                    System.out.println("Admin login selected. Launching dashboard for default admin: " + DEFAULT_ADMIN_ID);
                    openAdminDashboard(DEFAULT_ADMIN_ID);
                } else { // Default to User
                    System.out.println("User login selected. Launching dashboard for default user: " + DEFAULT_USER_ID);
                    openUserDashboard(DEFAULT_USER_ID);
                }
                this.dispose(); // Close login window
            } catch (Exception ex) {
                 setStatus("Error loading dashboard.", true);
                 loginButton.setEnabled(true); // Re-enable on error
                 roleComboBox.setEnabled(true);
                 System.err.println("Error opening dashboard: " + ex.getMessage());
                 ex.printStackTrace();
                 JOptionPane.showMessageDialog(this,
                    "Could not open the selected dashboard.\nError: " + ex.getMessage(),
                    "Dashboard Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /** Opens the Admin Dashboard window. */
    private void openAdminDashboard(String userId) {
        AdminDashboard adminDashboard = new AdminDashboard(userId);
        adminDashboard.setVisible(true);
    }

    /** Opens the User Dashboard window. */
    private void openUserDashboard(String userId) {
        UserDashboard userDashboard = new UserDashboard(userId);
        userDashboard.setVisible(true);
    }

    /** Updates the status label text and color. */
    private void setStatus(String message, boolean isError) {
        statusLabel.setText(message);
        statusLabel.setForeground(isError ? TechTroveTheme.ERROR_COLOR : TechTroveTheme.SUCCESS_COLOR);
    }

    /** Configures the main properties of the JFrame. */
    private void configureFrame() {
        setTitle("TechTrove - Access");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 300); // Adjusted size for fewer components
        setMinimumSize(new Dimension(350, 250));
        setLocationRelativeTo(null);
        setResizable(false);
    }
}