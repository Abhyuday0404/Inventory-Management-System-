package core;

import java.awt.Color;
import java.awt.Font;
import javax.swing.border.Border;
import javax.swing.BorderFactory;

/**
 * Defines the color palette and fonts for the TechTrove application UI.
 * Provides static constants for consistent theming.
 */
public class TechTroveTheme {

    // --- Color Palette ---
    // Primary color for headers, accents, buttons
    public static final Color PRIMARY_COLOR = new Color(0, 123, 255);     // Bright Blue
    // Secondary color for borders, disabled elements, subtle backgrounds
    public static final Color SECONDARY_COLOR = new Color(108, 117, 125);  // Muted Gray
    // Main background color for frames and panels
    public static final Color BACKGROUND_COLOR = new Color(248, 249, 250); // Very Light Gray (almost white)
    // Background color for input fields, text areas, tables
    public static final Color INPUT_BACKGROUND = Color.WHITE;
    // Default text color
    public static final Color TEXT_COLOR = new Color(33, 37, 41);       // Dark Gray / Near Black
    // Text color for use on dark/primary backgrounds (like buttons, headers)
    public static final Color TEXT_COLOR_LIGHT = Color.WHITE;
    // Accent color for highlights, selections, focus indicators
    public static final Color ACCENT_COLOR = new Color(255, 193, 7);      // Amber/Yellow
    // Color for success messages and confirmation buttons
    public static final Color SUCCESS_COLOR = new Color(40, 167, 69);     // Green
    // Color for error messages and destructive action buttons (delete, clear)
    public static final Color ERROR_COLOR = new Color(220, 53, 69);      // Red
    // Default button background (can be overridden for specific buttons)
    public static final Color BUTTON_COLOR = PRIMARY_COLOR;
    // Default button text color
    public static final Color BUTTON_TEXT_COLOR = TEXT_COLOR_LIGHT;
    // Color for borders around components like tables, text fields
    public static final Color BORDER_COLOR = new Color(206, 212, 218);    // Light Gray Border


    // --- Fonts ---
    // Using Segoe UI as a base, common on Windows. Font rendering depends on the OS.
    // Consider using logical fonts like "SansSerif" for broader compatibility if needed.
    private static final String FONT_FAMILY = "Segoe UI"; // Or "SansSerif";

    public static final Font HEADER_FONT = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font SUBHEADER_FONT = new Font(FONT_FAMILY, Font.BOLD, 18);
    public static final Font BODY_FONT = new Font(FONT_FAMILY, Font.PLAIN, 14);
    public static final Font BODY_FONT_BOLD = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font SMALL_FONT = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font BUTTON_FONT = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font TABLE_HEADER_FONT = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font MONOSPACED_FONT = new Font("Monospaced", Font.PLAIN, 13); // For text areas needing alignment


    // --- Borders ---
    // Standard border for input fields
    public static final Border INPUT_BORDER = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1),
            BorderFactory.createEmptyBorder(5, 8, 5, 8) // Internal padding (top, left, bottom, right)
    );
    // Border for scroll panes wrapping tables/text areas
    public static final Border SCROLL_PANE_BORDER = BorderFactory.createLineBorder(BORDER_COLOR, 1);
    // Padding border for panels
    public static final Border PANEL_PADDING = BorderFactory.createEmptyBorder(10, 10, 10, 10);
    // Padding for buttons
    public static final Border BUTTON_PADDING = BorderFactory.createEmptyBorder(8, 15, 8, 15);


    // Prevent instantiation of this utility class
    private TechTroveTheme() {}
}