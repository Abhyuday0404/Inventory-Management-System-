package app;

// Corrected Import: MainLoginFrame is in the 'app' package
import app.MainLoginFrame;
import db.DatabaseConnection;
import db.DatabaseLoginDialog;
import core.TechTroveTheme;

import javax.swing.*;
import java.awt.EventQueue;
import java.sql.SQLException;

/**
 * Main entry point for the TechTrove application.
 * Handles Look and Feel setup, database connection prompt, and launching the login frame.
 */
public class TechTroveApp {

    public static void main(String[] args) {
        // Run GUI updates on the Event Dispatch Thread (EDT)
        EventQueue.invokeLater(() -> {
            try {
                // 1. Apply Look and Feel & Theme Defaults
                applyLookAndFeelAndTheme();

                // 2. Show Database Login Dialog
                DatabaseLoginDialog dbLoginDialog = new DatabaseLoginDialog(null);
                dbLoginDialog.setVisible(true);

                // 3. Check if connection succeeded
                if (!dbLoginDialog.isSucceeded()) {
                    JOptionPane.showMessageDialog(null,
                            "Database connection setup is required to run TechTrove.\nApplication will now exit.",
                            "Database Connection Failed",
                            JOptionPane.ERROR_MESSAGE);
                    System.err.println("Database connection cancelled or failed during startup. Exiting.");
                    System.exit(1);
                }

                // 4. Initialize Database Schema
                try {
                    System.out.println("Initializing database schema...");
                    DatabaseConnection.initializeDatabaseSchema();
                    System.out.println("Database schema initialization successful.");
                } catch (SQLException e) {
                    System.err.println("FATAL: Failed to initialize database schema: " + e.getMessage());
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(null,
                            "Failed to initialize database schema:\n" + e.getMessage() + "\nPlease check database permissions and logs.\nApplication will now exit.",
                            "Database Schema Error",
                            JOptionPane.ERROR_MESSAGE);
                    DatabaseConnection.closeConnection();
                    System.exit(1);
                }

                // 5. Launch the Main Login Frame
                System.out.println("Launching main login frame...");
                MainLoginFrame loginFrame = new MainLoginFrame(); // Uses correct import now
                loginFrame.setVisible(true);
                System.out.println("Login frame is now visible.");

            } catch (Exception e) {
                // Catch unexpected startup exceptions
                System.err.println("An unexpected error occurred during application startup:");
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "An unexpected error occurred during startup:\n" + e.getMessage(),
                        "Application Error",
                        JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }

    private static void applyLookAndFeelAndTheme() {
        try {
            boolean nimbusFound = false;
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    nimbusFound = true;
//                    System.out.println("");
                    break;
                }
            }
            if (!nimbusFound) {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                System.out.println("Applied System Look and Feel.");
            }

            // --- Set Global UI Defaults ---
            UIManager.put("Panel.background", TechTroveTheme.BACKGROUND_COLOR);
            UIManager.put("OptionPane.background", TechTroveTheme.BACKGROUND_COLOR);
            UIManager.put("OptionPane.messageForeground", TechTroveTheme.TEXT_COLOR);
            UIManager.put("Button.background", TechTroveTheme.BUTTON_COLOR);
            UIManager.put("Button.foreground", TechTroveTheme.BUTTON_TEXT_COLOR);
            UIManager.put("Button.focus", TechTroveTheme.ACCENT_COLOR.darker()); // Darker focus hint
            UIManager.put("TextField.background", TechTroveTheme.INPUT_BACKGROUND);
            UIManager.put("TextField.foreground", TechTroveTheme.TEXT_COLOR);
            UIManager.put("TextField.caretForeground", TechTroveTheme.PRIMARY_COLOR);
            UIManager.put("TextField.selectionBackground", TechTroveTheme.PRIMARY_COLOR);
            UIManager.put("TextField.selectionForeground", TechTroveTheme.TEXT_COLOR_LIGHT);
            UIManager.put("PasswordField.background", TechTroveTheme.INPUT_BACKGROUND);
            UIManager.put("PasswordField.foreground", TechTroveTheme.TEXT_COLOR);
            UIManager.put("PasswordField.caretForeground", TechTroveTheme.PRIMARY_COLOR);
            UIManager.put("PasswordField.selectionBackground", TechTroveTheme.PRIMARY_COLOR);
            UIManager.put("PasswordField.selectionForeground", TechTroveTheme.TEXT_COLOR_LIGHT);
            UIManager.put("Label.foreground", TechTroveTheme.TEXT_COLOR);
            UIManager.put("ComboBox.background", TechTroveTheme.INPUT_BACKGROUND);
            UIManager.put("ComboBox.foreground", TechTroveTheme.TEXT_COLOR);
            UIManager.put("Table.background", TechTroveTheme.INPUT_BACKGROUND); // Match input bg
            UIManager.put("Table.foreground", TechTroveTheme.TEXT_COLOR);
            UIManager.put("Table.gridColor", TechTroveTheme.BORDER_COLOR);
            UIManager.put("Table.selectionBackground", TechTroveTheme.ACCENT_COLOR);
            UIManager.put("Table.selectionForeground", TechTroveTheme.TEXT_COLOR);
            UIManager.put("TableHeader.background", TechTroveTheme.PRIMARY_COLOR);
            UIManager.put("TableHeader.foreground", TechTroveTheme.TEXT_COLOR_LIGHT);
            UIManager.put("ScrollPane.background", TechTroveTheme.BACKGROUND_COLOR);
            UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder()); // Remove borders around scrollpanes
            UIManager.put("Viewport.background", TechTroveTheme.INPUT_BACKGROUND); // Background behind component in scrollpane
            UIManager.put("TabbedPane.contentAreaColor", TechTroveTheme.BACKGROUND_COLOR);
            UIManager.put("TabbedPane.selected", TechTroveTheme.PRIMARY_COLOR);
            UIManager.put("TabbedPane.borderHightlightColor", TechTroveTheme.PRIMARY_COLOR); // May vary with L&F
            UIManager.put("TabbedPane.focus", TechTroveTheme.PRIMARY_COLOR);
            UIManager.put("ToolTip.background", TechTroveTheme.INPUT_BACKGROUND);
            UIManager.put("ToolTip.foreground", TechTroveTheme.TEXT_COLOR);
            UIManager.put("ToolTip.border", BorderFactory.createLineBorder(TechTroveTheme.BORDER_COLOR));


            System.out.println("Applied custom UI defaults.");

        } catch (Exception e) {
            System.err.println("Warning: Failed to set Look and Feel or custom UI defaults. Using default settings.");
        }
    }
}