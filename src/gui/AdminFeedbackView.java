package gui;

import core.TechTroveTheme;
import models.Feedback;
import managers.FeedbackManager;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * JPanel for administrators to view all customer feedback submitted.
 */
public class AdminFeedbackView extends JPanel {

    private FeedbackManager feedbackManager;
    private JTable feedbackTable;
    private JTextArea feedbackDetailArea; // To show full comment if selected
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> sorter;
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // References to scroll panes
    private JScrollPane tableScrollPane;
    private JScrollPane detailScrollPane;

    public AdminFeedbackView() {
        try {
            feedbackManager = new FeedbackManager();
        } catch (SQLException e) {
            System.err.println("Error initializing FeedbackManager: " + e.getMessage());
            setupErrorUI("Feedback service unavailable.");
            return;
        }

        initComponents();
        setupLayout();
        applyTheme();
        setupListeners();
        loadFeedback();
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
        // Table: Include essential info, truncate message
        String[] columnNames = {"Feedback ID", "User Name", "User ID", "Product Name", "Product ID", "Rating", "Comment Snippet", "Date"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        feedbackTable = new JTable(tableModel);
        feedbackTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sorter = new TableRowSorter<>(tableModel);
        feedbackTable.setRowSorter(sorter);

        // Detail area for full comment
        feedbackDetailArea = new JTextArea(5, 30); // Rows, columns hint
        feedbackDetailArea.setEditable(false);
        feedbackDetailArea.setLineWrap(true);
        feedbackDetailArea.setWrapStyleWord(true);
        feedbackDetailArea.setText(" Select a feedback entry to view the full comment.");
    }

    private void setupLayout() {
        setLayout(new BorderLayout(10, 10));
        setBorder(TechTroveTheme.PANEL_PADDING);

        // Top: Refresh Button
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refreshButton = new JButton("Refresh Feedback");
        refreshButton.addActionListener(e -> loadFeedback());
        refreshButton.setToolTipText("Reload all feedback from the database.");
        topPanel.add(refreshButton);

        // Center: SplitPane (Table | Detail Area)
        tableScrollPane = new JScrollPane(feedbackTable);
        detailScrollPane = new JScrollPane(feedbackDetailArea);
        detailScrollPane.setPreferredSize(new Dimension(200, 100)); // Initial size hint

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScrollPane, detailScrollPane);
        splitPane.setDividerLocation(350); // Give more space to table initially
        splitPane.setResizeWeight(0.7);
        splitPane.setBorder(null);

        add(topPanel, BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);
    }

    private void applyTheme() {
        this.setBackground(TechTroveTheme.BACKGROUND_COLOR);

        // Top Panel & Refresh Button
        JPanel topPanel = (JPanel) getComponent(0);
        topPanel.setOpaque(false);
        JButton refreshButton = (JButton) topPanel.getComponent(0);
        refreshButton.setFont(TechTroveTheme.BUTTON_FONT);
        refreshButton.setBackground(TechTroveTheme.SECONDARY_COLOR);
        refreshButton.setForeground(TechTroveTheme.BUTTON_TEXT_COLOR);
        refreshButton.setBorder(TechTroveTheme.BUTTON_PADDING);
        refreshButton.setFocusPainted(false);

        // Table
        feedbackTable.setBackground(TechTroveTheme.INPUT_BACKGROUND);
        feedbackTable.setForeground(TechTroveTheme.TEXT_COLOR);
        feedbackTable.setGridColor(TechTroveTheme.BORDER_COLOR);
        feedbackTable.setFillsViewportHeight(true);
        feedbackTable.setFont(TechTroveTheme.BODY_FONT);
        feedbackTable.setRowHeight(28);
        feedbackTable.setSelectionBackground(TechTroveTheme.ACCENT_COLOR);
        feedbackTable.setSelectionForeground(TechTroveTheme.TEXT_COLOR);

        JTableHeader header = feedbackTable.getTableHeader();
        header.setBackground(TechTroveTheme.PRIMARY_COLOR);
        header.setForeground(TechTroveTheme.TEXT_COLOR_LIGHT);
        header.setFont(TechTroveTheme.TABLE_HEADER_FONT);
        header.setReorderingAllowed(false);

        // Scroll Panes
        tableScrollPane.setBorder(TechTroveTheme.SCROLL_PANE_BORDER);
        tableScrollPane.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);
        detailScrollPane.setBorder(TechTroveTheme.SCROLL_PANE_BORDER);
        detailScrollPane.getViewport().setBackground(TechTroveTheme.INPUT_BACKGROUND);

        // Detail Area
        feedbackDetailArea.setBackground(TechTroveTheme.INPUT_BACKGROUND);
        feedbackDetailArea.setForeground(TechTroveTheme.SECONDARY_COLOR); // Placeholder color
        feedbackDetailArea.setFont(TechTroveTheme.BODY_FONT);
        feedbackDetailArea.setMargin(new Insets(5, 8, 5, 8));
    }

    private void setupListeners() {
        // Show full comment when a row is selected
        feedbackTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && feedbackTable.getSelectedRow() != -1) {
                showSelectedFeedbackComment();
            } else if (feedbackTable.getSelectedRow() == -1) {
                 feedbackDetailArea.setText(" Select a feedback entry to view the full comment.");
                 feedbackDetailArea.setForeground(TechTroveTheme.SECONDARY_COLOR);
            }
        });
    }

    /** Fetches all feedback and populates the table */
    private void loadFeedback() {
        System.out.println("Admin view: Loading all feedback...");
        if (feedbackManager == null) {
             System.err.println("Cannot load feedback: FeedbackManager is null.");
             displayFeedbackError("Error: Feedback service unavailable.");
             return;
        }

        // Use SwingWorker
        SwingWorker<List<Feedback>, Void> worker = new SwingWorker<List<Feedback>, Void>() {
            @Override
            protected List<Feedback> doInBackground() throws Exception {
                return feedbackManager.getAllFeedback(); // Fetches feedback with names joined
            }

            @Override
            protected void done() {
                try {
                    List<Feedback> feedbackList = get();
                    tableModel.setRowCount(0); // Clear table

                    if (feedbackList.isEmpty()) {
                        tableModel.addRow(new Object[]{"", "No feedback submitted yet.", "", "", "", "", "", ""});
                        feedbackDetailArea.setText(" No feedback found.");
                         feedbackDetailArea.setForeground(TechTroveTheme.SECONDARY_COLOR);
                    } else {
                        for (Feedback f : feedbackList) {
                            String userDisplay = f.getUserName() != null ? f.getUserName() : "(User N/A)";
                            String productDisplay = f.getProductName() != null ? f.getProductName() : "(Product N/A)";
                            String comment = f.getMessage() != null ? f.getMessage() : "";
                            String snippet = comment.length() > 30 ? comment.substring(0, 27) + "..." : comment;

                            tableModel.addRow(new Object[]{
                                f.getFeedbackId(),
                                userDisplay,
                                f.getUserId() != null ? f.getUserId() : "N/A",
                                productDisplay,
                                f.getProductId() != null ? f.getProductId() : "N/A",
                                f.getRating() + " / 5", // Display rating clearly
                                snippet,
                                f.getTimestamp() != null ? f.getTimestamp().format(dateFormatter) : "N/A"
                            });
                        }
                         feedbackDetailArea.setText(" Select a feedback entry to view the full comment.");
                         feedbackDetailArea.setForeground(TechTroveTheme.SECONDARY_COLOR);
                    }
                    System.out.println("Feedback loaded. Count: " + feedbackList.size());
                } catch (Exception e) {
                    System.err.println("Error loading feedback: " + e.getMessage());
                    e.printStackTrace();
                     if (!(e instanceof java.util.concurrent.CancellationException)) {
                         String errorMsg = "Could not load feedback.";
                         if (e.getCause() instanceof SQLException) errorMsg += "\nDatabase Error: " + e.getCause().getMessage();
                         displayFeedbackError(errorMsg);
                         JOptionPane.showMessageDialog(AdminFeedbackView.this, errorMsg, "Feedback Error", JOptionPane.ERROR_MESSAGE);
                     }
                }
            }
        };
        worker.execute();
    }

    /** Updates the UI to show an error state when loading fails. */
     private void displayFeedbackError(String message) {
         tableModel.setRowCount(0);
         tableModel.addRow(new Object[]{"", message, "", "", "", "", "", ""});
         feedbackDetailArea.setText(message);
         feedbackDetailArea.setForeground(TechTroveTheme.ERROR_COLOR);
     }

    /** Displays the full comment of the selected feedback entry */
    private void showSelectedFeedbackComment() {
        int selectedViewRow = feedbackTable.getSelectedRow();
        if (selectedViewRow < 0) return;

        int modelRow = feedbackTable.convertRowIndexToModel(selectedViewRow);
        String feedbackId = (String) tableModel.getValueAt(modelRow, 0); // Get ID from hidden or visible column

        System.out.println("Displaying full comment for Feedback ID: " + feedbackId);
        feedbackDetailArea.setForeground(TechTroveTheme.TEXT_COLOR); // Normal text color
        feedbackDetailArea.setText(" Loading comment...");

         if (feedbackManager == null) {
             feedbackDetailArea.setText(" Error: Feedback service unavailable.");
             feedbackDetailArea.setForeground(TechTroveTheme.ERROR_COLOR);
             return;
         }

        // Fetch the full feedback details in background thread (though we might already have it)
        // Re-fetching ensures consistency if needed, or could optimize by storing full Feedback objects
         SwingWorker<Feedback, Void> worker = new SwingWorker<Feedback, Void>() {
             @Override
             protected Feedback doInBackground() throws Exception {
                  // Inefficient if getAllFeedback already returns full objects.
                  // Optimize by storing full objects from loadFeedback if performance is key.
                  // For now, re-fetch by ID as an example.
                  // Find the feedback object from the already loaded list if possible (more efficient)
                   List<Feedback> currentFeedbackList = feedbackManager.getAllFeedback(); // Re-fetch (could cache this)
                   for(Feedback f : currentFeedbackList) {
                       if(f.getFeedbackId().equals(feedbackId)) {
                           return f;
                       }
                   }
                   return null; // Not found (shouldn't happen if table selection is valid)
             }

             @Override
             protected void done() {
                 try {
                     Feedback selectedFeedback = get();
                     if (selectedFeedback != null && selectedFeedback.getMessage() != null) {
                         feedbackDetailArea.setText(selectedFeedback.getMessage());
                     } else if (selectedFeedback != null) {
                         feedbackDetailArea.setText("(No comment submitted for this feedback)");
                     } else {
                         feedbackDetailArea.setText("Could not retrieve full comment for Feedback ID: " + feedbackId);
                          feedbackDetailArea.setForeground(TechTroveTheme.ERROR_COLOR);
                     }
                      feedbackDetailArea.setCaretPosition(0); // Scroll to top
                 } catch (Exception e) {
                      System.err.println("Error retrieving full feedback comment: " + e.getMessage());
                      e.printStackTrace();
                      feedbackDetailArea.setText("Error loading full comment.");
                      feedbackDetailArea.setForeground(TechTroveTheme.ERROR_COLOR);
                 }
             }
         };
         worker.execute();
    }
}