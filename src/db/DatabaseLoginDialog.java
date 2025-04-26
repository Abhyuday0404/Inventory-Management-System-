package db;

import core.TechTroveTheme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement; // Import Statement

/**
 * A modal dialog window to collect MySQL database connection details from the user.
 * Attempts to establish a connection and store the credentials upon success.
 */
public class DatabaseLoginDialog extends JDialog {

    private JTextField hostField;
    private JTextField dbNameField;
    private JTextField userField;
    private JPasswordField passwordField;
    private JLabel hostLabel;
    private JLabel dbNameLabel;
    private JLabel userLabel;
    private JLabel passwordLabel;
    private JButton connectButton;
    private JButton cancelButton;
    private JLabel statusLabel; // Displays connection status/errors

    private boolean succeeded = false; // Flag indicating successful connection

    public DatabaseLoginDialog(Frame parent) {
        super(parent, "Database Connection Setup", true); // Modal dialog

        initComponents();
        setupLayout();
        applyTheme();
        setupListeners();
        configureDialog();
    }

    // Initialize Swing components with default values
    private void initComponents() {
        hostLabel = new JLabel("Host (e.g., localhost:3306):");
        dbNameLabel = new JLabel("Database Name:");
        userLabel = new JLabel("Username:");
        passwordLabel = new JLabel("Password:");

        hostField = new JTextField("localhost:3306", 20); // Default host and port
        dbNameField = new JTextField("techtrove_db", 20);  // Default DB name
        userField = new JTextField("root", 20);         // Default MySQL user
        passwordField = new JPasswordField(20);

        connectButton = new JButton("Connect & Initialize"); // Clarify button action
        cancelButton = new JButton("Cancel & Exit"); // Clarify consequence

        statusLabel = new JLabel("Enter database credentials.", SwingConstants.CENTER); // Initial message
        statusLabel.setForeground(TechTroveTheme.TEXT_COLOR); // Default text color
    }

    // Arrange components using GridBagLayout
    private void setupLayout() {
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 12, 8, 12); // Padding around components
        gbc.anchor = GridBagConstraints.WEST;

        // Row 0: Host Label and Field
        gbc.gridx = 0; gbc.gridy = 0; add(hostLabel, gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0; add(hostField, gbc);

        // Row 1: Database Name Label and Field
        gbc.gridx = 0; gbc.gridy = 1; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0; add(dbNameLabel, gbc);
        gbc.gridx = 1; gbc.gridy = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0; add(dbNameField, gbc);

        // Row 2: User Label and Field
        gbc.gridx = 0; gbc.gridy = 2; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0; add(userLabel, gbc);
        gbc.gridx = 1; gbc.gridy = 2; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0; add(userField, gbc);

        // Row 3: Password Label and Field
        gbc.gridx = 0; gbc.gridy = 3; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0; add(passwordLabel, gbc);
        gbc.gridx = 1; gbc.gridy = 3; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0; add(passwordField, gbc);

        // Row 4: Status Label
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2; gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.CENTER; gbc.insets = new Insets(12, 10, 5, 10); add(statusLabel, gbc);

        // Row 5: Button Panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        buttonPanel.setBackground(TechTroveTheme.BACKGROUND_COLOR); // Apply theme to panel
        buttonPanel.add(connectButton);
        buttonPanel.add(cancelButton);

        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2; gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER; gbc.weighty = 0.1; gbc.insets = new Insets(5, 10, 10, 10); add(buttonPanel, gbc);
    }

    // Apply colors and fonts from the Theme class
    private void applyTheme() {
        // Set background for the dialog's content pane
        getContentPane().setBackground(TechTroveTheme.BACKGROUND_COLOR);

        // Apply theme to labels
        JLabel[] labels = {hostLabel, dbNameLabel, userLabel, passwordLabel};
        for (JLabel lbl : labels) {
            lbl.setFont(TechTroveTheme.BODY_FONT);
            lbl.setForeground(TechTroveTheme.TEXT_COLOR);
        }

        // Apply theme to text fields
        JTextField[] fields = {hostField, dbNameField, userField, passwordField};
        for (JTextField fld : fields) {
            fld.setFont(TechTroveTheme.BODY_FONT);
            fld.setBackground(TechTroveTheme.INPUT_BACKGROUND);
            fld.setForeground(TechTroveTheme.TEXT_COLOR);
            fld.setBorder(TechTroveTheme.INPUT_BORDER); // Use predefined border
            fld.setCaretColor(TechTroveTheme.PRIMARY_COLOR); // Cursor color
        }
         // Specific password field settings if needed (already inherits from JTextField)
         passwordField.setEchoChar('\u2022'); // Use bullet points for password

        // Apply theme to buttons
        connectButton.setFont(TechTroveTheme.BUTTON_FONT);
        connectButton.setBackground(TechTroveTheme.SUCCESS_COLOR); // Green for connect
        connectButton.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
        connectButton.setBorder(TechTroveTheme.BUTTON_PADDING);
        connectButton.setFocusPainted(false);
        connectButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));


        cancelButton.setFont(TechTroveTheme.BUTTON_FONT);
        cancelButton.setBackground(TechTroveTheme.SECONDARY_COLOR); // Gray for cancel
        cancelButton.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
        cancelButton.setBorder(TechTroveTheme.BUTTON_PADDING);
        cancelButton.setFocusPainted(false);
        cancelButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));


        // Apply theme to status label
        statusLabel.setFont(TechTroveTheme.SMALL_FONT);
        // Color is set dynamically based on status message
    }

    // Set up action listeners for buttons and potentially fields
    private void setupListeners() {
        // Connect button action
        connectButton.addActionListener(this::attemptConnection); // Use method reference

        // Cancel button action
        cancelButton.addActionListener(e -> {
            succeeded = false; // Explicitly set failed state on cancel
            dispose(); // Close the dialog
        });

        // Allow connection attempt on pressing Enter in the password field
        passwordField.addActionListener(this::attemptConnection);

        // Handle window closing event (clicking the 'X' button)
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                succeeded = false; // Treat closing as cancellation
            }
        });
    }

    /**
     * Attempts to connect to the MySQL database using the provided credentials.
     * Creates the database if it doesn't exist. Stores credentials and connection
     * in DatabaseConnection class on success.
     *
     * @param event The ActionEvent triggering the connection attempt (used for method reference).
     */
    private void attemptConnection(ActionEvent event) {
        // Disable buttons during connection attempt
        connectButton.setEnabled(false);
        cancelButton.setEnabled(false);
        setStatus("Attempting connection...", false); // Informative status

        // Get credentials from fields
        String host = hostField.getText().trim();
        String dbName = dbNameField.getText().trim();
        String user = userField.getText().trim();
        String password = new String(passwordField.getPassword());

        // Basic validation
        if (host.isEmpty() || dbName.isEmpty() || user.isEmpty()) {
            setStatus("Host, Database Name, and Username are required.", true);
            resetButtonState(); // Re-enable buttons after validation fail
            return;
        }

        // Construct JDBC URLs
        // Ensure no trailing slash or extra parameters initially for server URL
        String serverUrl = "jdbc:mysql://" + host + "?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC";
        String dbUrl = "jdbc:mysql://" + host + "/" + dbName + "?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC";

        // Perform connection logic in a separate thread to avoid freezing the GUI
        SwingWorker<Boolean, String> worker = new SwingWorker<Boolean, String>() {
            private Connection dbConn = null; // Store connection locally in worker

            @Override
            protected Boolean doInBackground() throws Exception {
                try {
                    // 1. Load Driver (Crucial first step)
                    publish("Loading MySQL Driver...");
                    Class.forName("com.mysql.cj.jdbc.Driver");

                    // 2. Connect to Server & Create Database if not exists
                    publish("Connecting to MySQL Server...");
                    try (Connection serverConn = DriverManager.getConnection(serverUrl, user, password)) {
                        publish("Connected to server. Creating database '" + dbName + "' if needed...");
                        try (Statement stmt = serverConn.createStatement()) {
                            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + dbName);
                        }
                        publish("Database check/creation complete.");
                    } // serverConn is auto-closed here

                    // 3. Connect to the specific Database
                    publish("Connecting to database '" + dbName + "'...");
                    dbConn = DriverManager.getConnection(dbUrl, user, password); // Establish final connection
                    publish("Database connection successful!");

                    // 4. Store credentials and the established connection
                    // This is done outside doInBackground in done() to ensure EDT safety if DatabaseConnection notifies listeners
                    return true; // Indicate success

                } catch (ClassNotFoundException cnfe) {
                    publish("Error: MySQL Driver not found! Add mysql-connector-j JAR to classpath.");
                    throw new RuntimeException("MySQL Driver not found!", cnfe); // Propagate as RuntimeException
                } catch (SQLException sqle) {
                    publish("Error: Connection Failed - " + sqle.getMessage());
                    throw new SQLException("Connection Failed: " + sqle.getMessage(), sqle); // Propagate SQLException
                } catch (Exception e) {
                    publish("Error: An unexpected error occurred - " + e.getMessage());
                    throw new RuntimeException("Unexpected error during connection: " + e.getMessage(), e);
                }
            }

            // Process status updates from publish() call - runs on EDT
            @Override
            protected void process(java.util.List<String> chunks) {
                for (String status : chunks) {
                    setStatus(status, false); // Display progress messages
                }
            }

            // Called on the EDT after doInBackground completes
            @Override
            protected void done() {
                try {
                    boolean success = get(); // Get result from doInBackground
                    if (success && dbConn != null) {
                        // Store credentials and connection (should be EDT safe)
                        DatabaseConnection.setCredentials(host, dbName, user, password);
                        DatabaseConnection.setConnection(dbConn); // Set the connection instance
                        succeeded = true;
                        setStatus("Connection Successful!", false);
                        dispose(); // Close the dialog on success
                    } else {
                         // This branch might be hit if get() throws an exception, handled below
                         // Or if doInBackground returns false (though currently it throws exceptions)
                         succeeded = false;
                        // Status message was likely set by publish() in case of handled exceptions
                    }
                } catch (Exception e) {
                    // Handle exceptions thrown by doInBackground or get()
                    succeeded = false;
                    String errorMessage = "Connection failed.";
                    if (e.getCause() instanceof SQLException) {
                        errorMessage = "DB Error: " + e.getCause().getMessage();
                    } else if (e.getCause() instanceof RuntimeException && e.getCause().getMessage().contains("Driver not found")){
                         errorMessage = "MySQL Driver not found!";
                    }
                    else {
                        errorMessage = "Error: " + e.getMessage();
                    }
                    setStatus(errorMessage, true); // Show final error status
                    System.err.println("Connection worker error: " + e.getMessage());
                    e.printStackTrace(); // Log the full error
                    // Optionally show error in JOptionPane as well
                    JOptionPane.showMessageDialog(DatabaseLoginDialog.this, errorMessage, "Connection Error", JOptionPane.ERROR_MESSAGE);


                     // Clean up connection if it was partially opened before error
                    if (dbConn != null) {
                        try { dbConn.close(); } catch (SQLException ignored) {}
                    }
                } finally {
                    resetButtonState(); // Always re-enable buttons after attempt
                }
            }
        };

        worker.execute(); // Start the background task
    }

     // Helper to re-enable buttons after connection attempt finishes
    private void resetButtonState() {
        connectButton.setEnabled(true);
        cancelButton.setEnabled(true);
    }

    // Updates the status label text and color
    private void setStatus(String message, boolean isError) {
        statusLabel.setText(message);
        statusLabel.setForeground(isError ? TechTroveTheme.ERROR_COLOR : TechTroveTheme.SUCCESS_COLOR);
    }

    // Set dialog properties
    private void configureDialog() {
        pack(); // Adjust size to components
        setMinimumSize(new Dimension(430, 300)); // Ensure minimum readability
        setLocationRelativeTo(getParent()); // Center relative to parent frame
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE); // Dispose only dialog on close
        getRootPane().setDefaultButton(connectButton); // Make 'Connect' default on Enter
    }

    /**
     * Checks if the database connection attempt was successful.
     * @return true if the connection was established and credentials stored, false otherwise.
     */
    public boolean isSucceeded() {
        return succeeded;
    }
}