package uasams.reports;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

// the main window. reads the filter fields, asks ReportEngine for the report
// and puts the results in the table
public class ReportGUI extends JFrame {

    private static final String DATA_FILE = "data/test.csv";
    private static final String[] STATUS_CHOICES = {"All", "Pending", "Awarded", "Rejected"};
    private static final String[] COLUMN_NAMES = {"App ID", "Last Name", "First Name", "Scholarship ID", "Submitted Date", "Status"};

    private ReportEngine engine;
    private ArrayList<Application> lastReport; // what's on screen right now (export writes this). null until first Generate

    private JComboBox<String> statusCombo;
    private JTextField startDateField;
    private JTextField endDateField;
    private JTextField scholarshipIdField;
    private JLabel errorLabel;
    private JLabel recordCountLabel;
    private JLabel noRecordsLabel;
    private JLabel timestampLabel;
    private DefaultTableModel tableModel;

    // builds the window and loads the csv
    public ReportGUI() {
        setTitle("UASAMS Report Engine");
        setSize(900, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        add(buildNorthPanel(), BorderLayout.NORTH);
        add(buildTablePanel(), BorderLayout.CENTER);

        // REQ 8.5.7 - Report Timestamp
        timestampLabel = new JLabel("Generated: ");
        add(timestampLabel, BorderLayout.SOUTH);

        loadData();
    }

    // if the csv is missing we show a popup and keep going with no records
    private void loadData() {
        File dataFile = new File(DATA_FILE);
        if (!dataFile.exists()) {
            JOptionPane.showMessageDialog(this, "Could not find the data file: " + DATA_FILE
                    + "\nThe app will run with no records.", "File Not Found", JOptionPane.ERROR_MESSAGE);
            engine = new ReportEngine(new ArrayList<Application>());
        } else {
            engine = new ReportEngine(CsvDataLoader.loadApplications(DATA_FILE));
        }
    }

    // top area: filters, buttons, then the error/count/no-records labels
    private JPanel buildNorthPanel() {
        JPanel northPanel = new JPanel(new GridLayout(0, 1));
        northPanel.add(buildFilterPanel());
        northPanel.add(buildButtonPanel());

        // REQ 8.6.2 - Usability Attribute: Error Messaging
        errorLabel = new JLabel("");
        errorLabel.setForeground(Color.RED);
        northPanel.add(errorLabel);

        // REQ 8.5.4 - Record Count
        recordCountLabel = new JLabel("Total Records: 0");
        northPanel.add(recordCountLabel);

        // REQ 8.5.6 - Empty Result Alert (shows when 0 rows in a report)
        noRecordsLabel = new JLabel("No records found");
        noRecordsLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        noRecordsLabel.setVisible(false);
        northPanel.add(noRecordsLabel);

        return northPanel;
    }

    // status dropdown and the three text fields
    private JPanel buildFilterPanel() {
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

        // REQ 8.5.3 - Status Filter
        statusCombo = new JComboBox<String>(STATUS_CHOICES);
        statusCombo.setSelectedItem("All");
        filterPanel.add(new JLabel("Status:"));
        filterPanel.add(statusCombo);

        // REQ 8.5.2 - Date Filter
        startDateField = new JTextField(10);
        endDateField = new JTextField(10);
        filterPanel.add(new JLabel("Start Date (MM/dd/yyyy):"));
        filterPanel.add(startDateField);
        filterPanel.add(new JLabel("End Date (MM/dd/yyyy):"));
        filterPanel.add(endDateField);

        // REQ 8.5.10 - Scholarship ID Search
        scholarshipIdField = new JTextField(8);
        filterPanel.add(new JLabel("Scholarship ID:"));
        filterPanel.add(scholarshipIdField);

        return filterPanel;
    }

    // generate / clear / export buttons
    private JPanel buildButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton generateButton = new JButton("Generate Report");
        JButton clearButton = new JButton("Clear");
        JButton exportButton = new JButton("Export to CSV");

        generateButton.addActionListener(e -> generateReport());
        clearButton.addActionListener(e -> clearFilters());
        exportButton.addActionListener(e -> exportReport());

        buttonPanel.add(generateButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(exportButton);
        return buttonPanel;
    }

    // REQ 8.5.9 - Tabular On-Screen View
    // SRS says HTML table, we filed a change request to use a JTable instead
    private JScrollPane buildTablePanel() {
        tableModel = new DefaultTableModel(COLUMN_NAMES, 0);
        JTable table = new JTable(tableModel);
        table.setDefaultEditor(Object.class, null);   // don't let people edit cells
        return new JScrollPane(table);
    }

    // runs on Generate Report. a bad date shows the red error and stops here
    public void generateReport() {
        String status = (String) statusCombo.getSelectedItem();
        String startDate = startDateField.getText().trim();
        String endDate = endDateField.getText().trim();
        String scholarshipId = scholarshipIdField.getText().trim();

        // REQ 8.5.2, REQ 8.6.2 - bad date or start after end means no report
        String dateError = engine.getDateError(startDate, endDate);
        if (!dateError.isEmpty()) {
            showError(dateError);
            return;
        }

        errorLabel.setText("");
        lastReport = engine.generateReport(status, startDate, endDate, scholarshipId);
        updateTable(lastReport);

        // REQ 8.5.7 - Report Timestamp
        timestampLabel.setText(engine.getTimestamp());
    }

    // REQ 8.5.8
    // back to defaults. leaves the table alone
    public void clearFilters() {
        statusCombo.setSelectedItem("All");
        startDateField.setText("");
        endDateField.setText("");
        scholarshipIdField.setText("");
        errorLabel.setText("");
    }

    // REQ 8.5.1
    // saves lastReport instead of re-running the filters, in case someone
    // changed a field after clicking Generate
    public void exportReport() {
        if (lastReport == null) {
            JOptionPane.showMessageDialog(this, "Generate a report first.");
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File("report.csv"));
        int choice = fileChooser.showSaveDialog(this);
        if (choice != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = fileChooser.getSelectedFile();
        try {
            engine.exportToCsv(lastReport, file);
            JOptionPane.showMessageDialog(this, "Exported " + lastReport.size()
                    + " records to " + file.getAbsolutePath());
        } catch (IOException e) {
            showError("Could not save the file: " + e.getMessage());
        }
    }

    // red label under the buttons
    public void showError(String message) {
        errorLabel.setText(message);
    }

    // refill the table, then update the count and the no records message
    public void updateTable(ArrayList<Application> list) {
        tableModel.setRowCount(0);
        for (int i = 0; i < list.size(); i++) {
            Application application = list.get(i);
            Object[] row = {application.getAppId(), application.getLastName(), application.getFirstName(),
                    application.getScholarshipId(), application.getSubmittedDate(), application.getStatus()};
            tableModel.addRow(row);
        }

        // REQ 8.5.4 - Record Count
        recordCountLabel.setText("Total Records: " + tableModel.getRowCount());

        // REQ 8.5.6 - Empty Result Alert
        noRecordsLabel.setVisible(tableModel.getRowCount() == 0);
    }
}
