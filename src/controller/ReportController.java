package controller;

import dao.ReportDao;
import dao.ReportDaoImpl;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.print.PrinterJob;
import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.print.attribute.standard.JobName;
import javax.print.attribute.standard.MediaPrintableArea;
import javax.print.attribute.standard.MediaSizeName;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.ReportRow;
import view.Report_Nawaraj;

public class ReportController {

    // Accepts both 1/12/2026 and 01/12/2026.
    private static final DateTimeFormatter INPUT_FORMAT =
            DateTimeFormatter.ofPattern("d/M/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT);

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT);

    private static final String DATE_HINT = "DD/MM/YYYY";

    private static final String START_MESSAGE =
            "Choose the details and click Generate Report.";

    // These are the names in the Report Type list.
    private static final String AID = "Aid Requests";
    private static final String INCIDENTS = "Disaster Incidents";
    private static final String INVENTORY = "Resource Inventory & Low Stock";
    private static final String ALLOCATION =
            "Resource Allocation & Distribution";
    private static final String SHELTERS = "Shelter Occupancy";
    private static final String VOLUNTEERS = "Volunteer Assignments";
    private static final String DONATIONS = "Donations Summary";

    private final ReportDao reportDao;
    private final Report_Nawaraj reportView;

    private TableRowSorter<DefaultTableModel> sorter;

    // The formatted page of the report on screen, or null.
    private ReportPage reportPage;

    public ReportController(Report_Nawaraj reportView) {
        this.reportView = reportView;
        this.reportDao = new ReportDaoImpl();

        setupTopBar();
        setupTable();
        setupListeners();

        clearReport(START_MESSAGE);
    }

    public void open() {
        reportView.setVisible(true);
    }

    public void close() {
        reportView.dispose();
    }

    // The login page will give the real name after the team merges.
    private void setupTopBar() {
        reportView.getUsernameLabel().setText("Coordinator");
        reportView.getRoleLabel().setText("Not logged in");
        reportView.getAvatarLabel().setText("CO");
        reportView.getNotificationBadge().setVisible(false);
    }

    // The other pages belong to teammates.
    private void showPage(String page) {
        JOptionPane.showMessageDialog(
                reportView,
                page.trim() + " will open here after the team's "
                + "screens are merged.");
    }

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(
                reportView,
                "Do you want to log out?",
                "Log Out",
                JOptionPane.YES_NO_OPTION);

        if (choice == JOptionPane.YES_OPTION) {
            close();
        }
    }

    private void setupTable() {
        DefaultTableModel model = (DefaultTableModel) reportView
                .getReportTable().getModel();

        model.setRowCount(0);

        Font nepali = new Font(ReportPage.FONT, Font.PLAIN, 13);
        reportView.getReportTable().setFont(nepali);
        reportView.getSearchField().setFont(nepali);

        sorter = new TableRowSorter<>(model);
        reportView.getReportTable().setRowSorter(sorter);

        setColumns(AID);
    }

    private void setColumns(String type) {
        DefaultTableModel model = (DefaultTableModel) reportView
                .getReportTable().getModel();

        model.setColumnIdentifiers(columnsFor(type));

        // The sorter is only for searching. Sorting would move the Total row.
        for (int column = 0; column < model.getColumnCount(); column++) {
            sorter.setSortable(column, false);
        }
    }

    private String[] columnsFor(String type) {
        switch (type) {
            case INCIDENTS:
                return new String[]{"Incident Type", "Incidents",
                    "Families Affected", "People Affected"};
            case INVENTORY:
                return new String[]{"Item", "Received",
                    "Allocated", "In Stock"};
            case ALLOCATION:
                return new String[]{"Item", "Allocated",
                    "Distributed", "Not Distributed"};
            case SHELTERS:
                return new String[]{"Shelter", "Capacity",
                    "Occupied", "Free Spaces"};
            case VOLUNTEERS:
                return new String[]{"Location", "Volunteers"};
            case DONATIONS:
                return new String[]{"Donation", "Donations",
                    "Total Received", "Last Donation"};
            default:
                return new String[]{"Aid Type", "Request",
                    "Completed", "Pending"};
        }
    }

    // Column names of the full record list on the printed page.
    private String[] detailColumnsFor(String type) {
        switch (type) {
            case INCIDENTS:
                return new String[]{"ID", "Date", "Incident", "Ward",
                    "Families", "People", "Severity"};
            case INVENTORY:
                return new String[]{"ID", "Date", "Donor", "Item",
                    "Received", "Allocated", "In Stock"};
            case ALLOCATION:
                return new String[]{"ID", "Date", "Item", "Allocated To",
                    "Amount", "Status", "Distributed On"};
            case SHELTERS:
                return new String[]{"ID", "Shelter", "Area", "Capacity",
                    "Occupied", "Free", "Status"};
            case VOLUNTEERS:
                return new String[]{"ID", "Location"};
            case DONATIONS:
                return new String[]{"ID", "Date", "Donor", "Donation",
                    "Amount", "Notes"};
            default:
                return new String[]{"ID", "Date", "Aid Type", "Ward",
                    "People", "Urgency", "Status"};
        }
    }

    private void setupListeners() {
        reportView.addGenerateListener(this::generateReport);
        reportView.addFilterListener(this::generateReport);
        reportView.addPrintListener(this::printReport);
        reportView.addDownloadListener(this::downloadReport);

        reportView.addPageListener(
                e -> showPage(e.getActionCommand()));
        reportView.addBellListener(e -> showPage("Notifications"));
        reportView.addLogoutListener(e -> logout());

        // An old report must not stay under new choices.
        reportView.addReportTypeListener(e -> changeType());
        reportView.addAreaListener(e -> clearReport(START_MESSAGE));

        // The hint goes away for typing and comes back if left empty.
        reportView.addDateFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                JTextField field = (JTextField) e.getSource();
                if (DATE_HINT.equals(field.getText().trim())) {
                    field.setText("");
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                JTextField field = (JTextField) e.getSource();
                if (field.getText().trim().isEmpty()) {
                    field.setText(DATE_HINT);
                }
            }
        });

        reportView.addSearchListener(
                new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                searchTable();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                searchTable();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                searchTable();
            }
        });
    }

    private void changeType() {
        String type = selectedType();

        clearReport(START_MESSAGE);
        setColumns(type);

        // Only the boxes that this report uses can be changed.
        reportView.getFromDateField().setEnabled(usesFromDate(type));
        reportView.getToDateField().setEnabled(usesToDate(type));
        reportView.getAreaBox().setEnabled(usesWard(type));
    }

    // Stock is counted up to the To date, so it has no From date.
    private boolean usesFromDate(String type) {
        return usesToDate(type) && !type.equals(INVENTORY);
    }

    // Shelters and volunteers have no date in the database.
    private boolean usesToDate(String type) {
        return !type.equals(SHELTERS) && !type.equals(VOLUNTEERS);
    }

    // Donations and stock do not belong to one ward.
    private boolean usesWard(String type) {
        return !type.equals(INVENTORY) && !type.equals(DONATIONS);
    }

    private void generateReport(ActionEvent event) {
        if (reportView.getReportTypeBox().getSelectedIndex() <= 0) {
            JOptionPane.showMessageDialog(
                    reportView, "Please select a report type.");
            return;
        }

        String type = selectedType();

        LocalDate from = readDate(
                reportView.getFromDateField().getText());

        LocalDate to = readDate(
                reportView.getToDateField().getText());

        if ((usesFromDate(type) && from == null)
                || (usesToDate(type) && to == null)) {
            JOptionPane.showMessageDialog(
                    reportView,
                    usesFromDate(type)
                            ? "Please enter both dates in DD/MM/YYYY format."
                            : "Please enter the To date in "
                            + "DD/MM/YYYY format.");
            return;
        }

        if (usesFromDate(type) && from.isAfter(to)) {
            JOptionPane.showMessageDialog(
                    reportView,
                    "From date must not be after To date.");
            return;
        }

        int wardNo = usesWard(type) ? selectedWard() : 0;
        String heading = reportHeading(type, from, to, wardNo);

        // Old search text would hide the new report.
        reportView.getSearchField().setText("");

        lockForm(true);
        clearReport("Generating report...");

        SwingWorker<List<ReportRow>, Void> worker =
                new SwingWorker<List<ReportRow>, Void>() {

            private String emptyMessage;
            private List<ReportRow> details;

            @Override
            protected List<ReportRow> doInBackground() {
                List<ReportRow> rows = loadReport(type, from, to, wardNo);

                if (rows != null && rows.isEmpty()) {
                    emptyMessage = "No records found for " + heading + ".\n"
                            + emptyReason(type, wardNo);
                } else if (rows != null) {
                    details = loadDetails(type, from, to, wardNo);
                }

                return rows;
            }

            @Override
            protected void done() {
                lockForm(false);

                try {
                    List<ReportRow> rows = get();

                    if (rows == null
                            || (!rows.isEmpty() && details == null)) {
                        clearReport("Report could not be generated.");
                        JOptionPane.showMessageDialog(
                                reportView,
                                "Database error. Please try again.");
                        return;
                    }

                    if (rows.isEmpty()) {
                        clearReport("No records found.");
                        JOptionPane.showMessageDialog(
                                reportView, emptyMessage);
                        return;
                    }

                    showReport(type, rows);
                    reportView.getPreviewLabel().setText(heading);
                    reportPage = makePage(type, from, to, wardNo, details);

                } catch (Exception ex) {
                    clearReport("Report could not be generated.");
                    JOptionPane.showMessageDialog(
                            reportView,
                            "An error occurred while generating the report.");
                    ex.printStackTrace();
                }
            }
        };

        worker.execute();
    }

    // The choices must not change while the report is loading.
    private void lockForm(boolean locked) {
        String type = selectedType();

        reportView.getGenerateReportButton().setEnabled(!locked);
        reportView.getFilterButton().setEnabled(!locked);
        reportView.getReportTypeBox().setEnabled(!locked);
        reportView.getAreaBox().setEnabled(!locked && usesWard(type));
    }

    private List<ReportRow> loadReport(
            String type, LocalDate from, LocalDate to, int wardNo) {

        String fromDate = String.valueOf(from);
        String toDate = String.valueOf(to);

        switch (type) {
            case INCIDENTS:
                return reportDao.getIncidentReport(fromDate, toDate, wardNo);
            case INVENTORY:
                return reportDao.getInventoryReport(toDate);
            case ALLOCATION:
                return reportDao.getAllocationReport(
                        fromDate, toDate, wardNo);
            case SHELTERS:
                return reportDao.getShelterReport(wardNo);
            case VOLUNTEERS:
                return reportDao.getVolunteerReport(wardNo);
            case DONATIONS:
                return reportDao.getDonationReport(fromDate, toDate);
            default:
                return reportDao.getAidRequestReport(
                        fromDate, toDate, wardNo);
        }
    }

    private List<ReportRow> loadDetails(
            String type, LocalDate from, LocalDate to, int wardNo) {

        String fromDate = String.valueOf(from);
        String toDate = String.valueOf(to);

        switch (type) {
            case INCIDENTS:
                return reportDao.getIncidentDetails(fromDate, toDate, wardNo);
            case INVENTORY:
                return reportDao.getInventoryDetails(toDate);
            case ALLOCATION:
                return reportDao.getAllocationDetails(
                        fromDate, toDate, wardNo);
            case SHELTERS:
                return reportDao.getShelterDetails(wardNo);
            case VOLUNTEERS:
                return reportDao.getVolunteerDetails(wardNo);
            case DONATIONS:
                return reportDao.getDonationDetails(fromDate, toDate);
            default:
                return reportDao.getAidRequestDetails(
                        fromDate, toDate, wardNo);
        }
    }

    // Tells the user which dates do have records.
    private String emptyReason(String type, int wardNo) {
        LocalDate[] dates = new LocalDate[0];

        switch (type) {
            case AID:
                dates = reportDao.getAidRequestDates(wardNo);
                break;
            case INCIDENTS:
                dates = reportDao.getIncidentDates(wardNo);
                break;
            case ALLOCATION:
                dates = reportDao.getAllocationDates(wardNo);
                break;
            case INVENTORY:
            case DONATIONS:
                dates = reportDao.getDonationDates();
                break;
            default:
                break;
        }

        if (dates != null && dates.length == 2) {
            return "Saved records are from " + dates[0].format(DATE_FORMAT)
                    + " to " + dates[1].format(DATE_FORMAT)
                    + ". Please check your dates.";
        }

        return wardNo > 0
                ? "Ward " + wardNo + " has no records. Try All wards."
                : "Nothing has been saved for this report yet.";
    }

    private String reportHeading(
            String type, LocalDate from, LocalDate to, int wardNo) {

        String heading = type;

        if (usesFromDate(type)) {
            heading += ": " + from.format(DATE_FORMAT)
                    + " - " + to.format(DATE_FORMAT);
        } else if (usesToDate(type)) {
            heading += ": up to " + to.format(DATE_FORMAT);
        }

        if (usesWard(type)) {
            heading += wardNo == 0 ? ", All wards" : ", Ward " + wardNo;
        }

        return heading;
    }

    private String selectedType() {
        return reportView.getReportTypeBox()
                .getSelectedItem().toString().trim();
    }

    private void searchTable() {
        String search = reportView.getSearchField().getText().trim();

        if (search.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(
                    RowFilter.regexFilter(
                            "(?i)" + Pattern.quote(search)));
        }
    }

    private ReportPage makePage(String type, LocalDate from,
            LocalDate to, int wardNo, List<ReportRow> details) {

        String period = "Current records";

        if (usesFromDate(type)) {
            period = from.format(DATE_FORMAT)
                    + " to " + to.format(DATE_FORMAT);
        } else if (usesToDate(type)) {
            period = "Up to " + to.format(DATE_FORMAT);
        }

        String[][] info = {
            {"Report period", period},
            {"Area", wardNo == 0 ? "All wards" : "Ward " + wardNo},
            {"Generated on", LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("dd/MM/uuuu, HH:mm"))}
        };

        // The summary on paper is the same as the table on screen.
        DefaultTableModel model = (DefaultTableModel) reportView
                .getReportTable().getModel();

        List<String[]> summary = new ArrayList<>();

        for (int row = 0; row < model.getRowCount(); row++) {
            String[] cells = new String[model.getColumnCount()];

            for (int i = 0; i < cells.length; i++) {
                cells[i] = String.valueOf(model.getValueAt(row, i));
            }

            summary.add(cells);
        }

        List<String[]> records = new ArrayList<>();

        for (ReportRow detail : details) {
            Object[] values = detail.getValues();
            String[] cells = new String[values.length];

            for (int i = 0; i < cells.length; i++) {
                cells[i] = cellText(values[i]);
            }

            records.add(cells);
        }

        return new ReportPage(type, info, columnsFor(type), summary,
                detailColumnsFor(type), records);
    }

    private PrintRequestAttributeSet pageSettings() {
        PrintRequestAttributeSet settings =
                new HashPrintRequestAttributeSet();

        settings.add(MediaSizeName.ISO_A4);
        settings.add(new MediaPrintableArea(
                15, 15, 180, 267, MediaPrintableArea.MM));
        settings.add(new JobName("ResQDesk report", null));

        return settings;
    }

    private void printReport(ActionEvent event) {
        if (!hasReport()) {
            return;
        }

        PrinterJob job = PrinterJob.getPrinterJob();
        PrintRequestAttributeSet settings = pageSettings();
        job.setPrintable(reportPage);

        if (job.printDialog(settings)) {
            runTask(() -> job.print(settings),
                    "Report sent to the printer.",
                    "Could not print the report.");
        }
    }

    private interface Task {

        void run() throws Exception;
    }

    // Runs in the background so the window does not freeze.
    private void runTask(Task task, String success, String failure) {
        reportView.getPrintButton().setEnabled(false);
        reportView.getDownloadButton().setEnabled(false);

        new SwingWorker<Void, Void>() {

            @Override
            protected Void doInBackground() throws Exception {
                task.run();
                return null;
            }

            @Override
            protected void done() {
                reportView.getPrintButton().setEnabled(true);
                reportView.getDownloadButton().setEnabled(true);

                try {
                    get();
                    JOptionPane.showMessageDialog(reportView, success);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(reportView, failure);
                    ex.printStackTrace();
                }
            }
        }.execute();
    }

    private void downloadReport(ActionEvent event) {
        if (!hasReport()) {
            return;
        }

        FileNameExtensionFilter pdf =
                new FileNameExtensionFilter("PDF report (*.pdf)", "pdf");
        FileNameExtensionFilter csv =
                new FileNameExtensionFilter("Excel table (*.csv)", "csv");

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save Report");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.addChoosableFileFilter(pdf);
        chooser.addChoosableFileFilter(csv);
        chooser.setFileFilter(pdf);
        chooser.setSelectedFile(
                new File(selectedType().toLowerCase()
                        .replaceAll("[^a-z]+", "_") + "_report.pdf"));

        if (chooser.showSaveDialog(reportView)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        String name = file.getName();

        boolean asCsv = chooser.getFileFilter() == csv
                || name.toLowerCase().endsWith(".csv");

        // Always end with the right file type.
        file = new File(file.getParentFile(),
                name.replaceAll("(?i)\\.(pdf|csv)$", "")
                + (asCsv ? ".csv" : ".pdf"));

        if (file.exists()) {
            int choice = JOptionPane.showConfirmDialog(
                    reportView,
                    "This file already exists. Replace it?",
                    "Confirm Download",
                    JOptionPane.YES_NO_OPTION);

            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }

        Path path = file.toPath();
        ReportPage page = reportPage;
        String table = asCsv ? reportText() : "";

        runTask(() -> {
            if (asCsv) {
                Files.write(path, table.getBytes(StandardCharsets.UTF_8));
            } else {
                PdfFile.save(page, path.toFile());
            }
        },
                "Report downloaded successfully.\n" + path,
                "Could not download the report. "
                + "If the file is open, close it and try again.");
    }

    private LocalDate readDate(String value) {
        try {
            return LocalDate.parse(value.trim(), INPUT_FORMAT);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    // The list is All wards, Ward 1, Ward 2 ... Ward 13,
    // so the position is the ward number and 0 means all wards.
    private int selectedWard() {
        return Math.max(reportView.getAreaBox().getSelectedIndex(), 0);
    }

    private void showReport(String type, List<ReportRow> rows) {
        DefaultTableModel model =
                (DefaultTableModel) reportView
                        .getReportTable().getModel();

        model.setRowCount(0);

        long[] totals = new long[model.getColumnCount()];

        for (ReportRow row : rows) {
            Object[] values = row.getValues();
            Object[] cells = new Object[values.length];

            for (int i = 0; i < values.length; i++) {
                cells[i] = cellText(values[i]);

                if (i > 0 && hasTotal(type)) {
                    totals[i] += ((Number) values[i]).longValue();
                }
            }

            model.addRow(cells);
        }

        if (hasTotal(type)) {
            Object[] cells = new Object[totals.length];
            cells[0] = "Total";

            for (int i = 1; i < totals.length; i++) {
                cells[i] = String.valueOf(totals[i]);
            }

            model.addRow(cells);
        }
    }

    // Kilograms, litres and rupees cannot be added together.
    private boolean hasTotal(String type) {
        return !type.equals(INVENTORY)
                && !type.equals(ALLOCATION)
                && !type.equals(DONATIONS);
    }

    // Shows 400 instead of 400.000, and dates as DD/MM/YYYY.
    private String cellText(Object value) {
        if (value == null || value.toString().trim().isEmpty()) {
            return "-";
        }

        if (value instanceof BigDecimal) {
            return ((BigDecimal) value).stripTrailingZeros().toPlainString();
        }

        if (value instanceof java.sql.Date) {
            return ((java.sql.Date) value).toLocalDate().format(DATE_FORMAT);
        }

        return String.valueOf(value);
    }

    private void clearReport(String message) {
        DefaultTableModel model =
                (DefaultTableModel) reportView
                        .getReportTable().getModel();

        model.setRowCount(0);
        reportPage = null;
        reportView.getPreviewLabel().setText(message);
    }

    private boolean hasReport() {
        DefaultTableModel model =
                (DefaultTableModel) reportView
                        .getReportTable().getModel();

        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(
                    reportView,
                    "Please generate a report first.");
            return false;
        }

        if (reportView.getReportTable().getRowCount() == 0) {
            JOptionPane.showMessageDialog(
                    reportView,
                    "No rows match your search. Clear the search first.");
            return false;
        }

        return true;
    }

    private String reportText() {
        // Read the table on screen, so the file matches what the user sees.
        JTable table = reportView.getReportTable();

        // This hidden mark tells Excel that the file has Nepali letters.
        StringBuilder csv = new StringBuilder("\uFEFF");

        for (int column = 0; column < table.getColumnCount(); column++) {
            csv.append(column == 0 ? "" : ",")
                    .append(table.getColumnName(column));
        }

        csv.append("\r\n");

        for (int row = 0; row < table.getRowCount(); row++) {
            for (int column = 0;
                    column < table.getColumnCount(); column++) {

                if (column > 0) {
                    csv.append(",");
                }

                String value = String.valueOf(
                        table.getValueAt(row, column));

                csv.append("\"")
                        .append(value.replace("\"", "\"\""))
                        .append("\"");
            }

            csv.append("\r\n");
        }

        return csv.toString();
    }
}
