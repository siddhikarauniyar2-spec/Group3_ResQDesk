package controller;

import dao.ReportDao;
import dao.ReportDaoImpl;
import java.awt.event.ActionEvent;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.RowFilter;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.ReportRow;
import view.Report_Nawaraj;

public class ReportController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT);

    private final ReportDao reportDao;
    private final Report_Nawaraj reportView;

    private TableRowSorter<DefaultTableModel> sorter;

    public ReportController(Report_Nawaraj reportView) {
        this.reportView = reportView;
        this.reportDao = new ReportDaoImpl();

        setupTable();
        setupListeners();

        clearReport("Choose the details and click Generate Report.");
    }

    private void setupTable() {
        DefaultTableModel model = (DefaultTableModel) reportView
                .getReportTable().getModel();

        model.setColumnIdentifiers(new String[]{
            "Aid Type", "Request", "Completed", "Pending"
        });

        model.setRowCount(0);

        sorter = new TableRowSorter<>(model);
        reportView.getReportTable().setRowSorter(sorter);
    }

    private void setupListeners() {
        reportView.getGenerateReportButton()
                .addActionListener(this::generateReport);

        reportView.getFilterButton()
                .addActionListener(this::generateReport);

        reportView.getPrintButton()
                .addActionListener(this::printReport);

        reportView.getDownloadButton()
                .addActionListener(this::downloadReport);

        reportView.getSearchField().getDocument().addDocumentListener(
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

    private void generateReport(ActionEvent event) {
        String type = reportView.getReportTypeBox()
                .getSelectedItem().toString().trim();

        if (reportView.getReportTypeBox().getSelectedIndex() <= 0) {
            JOptionPane.showMessageDialog(
                    reportView, "Please select a report type.");
            return;
        }

        if (!type.equalsIgnoreCase("Aid Requests")) {
            JOptionPane.showMessageDialog(
                    reportView,
                    "This report type is not implemented yet. "
                    + "Please select Aid Requests.");
            return;
        }

        LocalDate from = readDate(
                reportView.getFromDateField().getText());

        LocalDate to = readDate(
                reportView.getToDateField().getText());

        if (from == null || to == null) {
            JOptionPane.showMessageDialog(
                    reportView,
                    "Please enter both dates in DD/MM/YYYY format.");
            return;
        }

        if (from.isAfter(to)) {
            JOptionPane.showMessageDialog(
                    reportView,
                    "From date must not be after To date.");
            return;
        }

        String area = selectedArea();

        reportView.getGenerateReportButton().setEnabled(false);
        clearReport("Generating report...");

        SwingWorker<List<ReportRow>, Void> worker =
                new SwingWorker<List<ReportRow>, Void>() {

            @Override
            protected List<ReportRow> doInBackground() {
                return reportDao.getAidRequestReport(
                        from.toString(), to.toString(), area);
            }

            @Override
            protected void done() {
                reportView.getGenerateReportButton().setEnabled(true);

                try {
                    List<ReportRow> rows = get();

                    if (rows == null) {
                        clearReport("Report could not be generated.");
                        JOptionPane.showMessageDialog(
                                reportView,
                                "Database error. Please try again.");
                        return;
                    }

                    if (rows.isEmpty()) {
                        clearReport("No records found.");
                        JOptionPane.showMessageDialog(
                                reportView,
                                "No records found for the selected filters.");
                        return;
                    }

                    showReport(rows);

                    reportView.getPreviewLabel().setText(
                            "Aid Requests Summary: "
                            + from.format(DATE_FORMAT)
                            + " - "
                            + to.format(DATE_FORMAT));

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

    private void printReport(ActionEvent event) {
        if (!hasReport()) {
            return;
        }

        try {
            reportView.getReportTable().print(
                    javax.swing.JTable.PrintMode.FIT_WIDTH,
                    new java.text.MessageFormat(
                            reportView.getPreviewLabel().getText()),
                    null);

        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(
                    reportView, "Could not print the report.");
        }
    }

    private void downloadReport(ActionEvent event) {
        if (!hasReport()) {
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save Report");
        chooser.setSelectedFile(
                new File("aid_requests_report.csv"));

        if (chooser.showSaveDialog(reportView)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();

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

        try {
            Files.write(
                    file.toPath(),
                    reportText().getBytes(StandardCharsets.UTF_8));

            JOptionPane.showMessageDialog(
                    reportView, "Report downloaded successfully.");

        } catch (IOException ex) {
            JOptionPane.showMessageDialog(
                    reportView, "Could not download the report.");
            ex.printStackTrace();
        }
    }

    private LocalDate readDate(String value) {
        try {
            return LocalDate.parse(value.trim(), DATE_FORMAT);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private String selectedArea() {
        Object selected = reportView.getAreaBox().getSelectedItem();

        if (selected == null) {
            return "";
        }

        String area = selected.toString().trim();

        if (area.isEmpty() || area.startsWith("All area")) {
            return "";
        }

        return area.startsWith("- ")
                ? area.substring(2).trim()
                : area;
    }

    private void showReport(List<ReportRow> rows) {
        DefaultTableModel model =
                (DefaultTableModel) reportView
                        .getReportTable().getModel();

        model.setRowCount(0);

        int totalRequests = 0;
        int totalCompleted = 0;
        int totalPending = 0;

        for (ReportRow row : rows) {
            model.addRow(new Object[]{
                row.getAidType(),
                row.getRequests(),
                row.getCompleted(),
                row.getPending()
            });

            totalRequests += row.getRequests();
            totalCompleted += row.getCompleted();
            totalPending += row.getPending();
        }

        model.addRow(new Object[]{
            "Total",
            totalRequests,
            totalCompleted,
            totalPending
        });
    }

    private void clearReport(String message) {
        DefaultTableModel model =
                (DefaultTableModel) reportView
                        .getReportTable().getModel();

        model.setRowCount(0);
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

        return true;
    }

    private String reportText() {
        DefaultTableModel model =
                (DefaultTableModel) reportView
                        .getReportTable().getModel();

        StringBuilder csv = new StringBuilder();

        csv.append("Aid Type,Request,Completed,Pending\r\n");

        for (int row = 0; row < model.getRowCount(); row++) {
            for (int column = 0;
                    column < model.getColumnCount(); column++) {

                if (column > 0) {
                    csv.append(",");
                }

                String value = String.valueOf(
                        model.getValueAt(row, column));

                csv.append("\"")
                        .append(value.replace("\"", "\"\""))
                        .append("\"");
            }

            csv.append("\r\n");
        }

        return csv.toString();
    }
}
