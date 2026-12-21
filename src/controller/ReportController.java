/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controller;
import dao.ReportDao;
import dao.ReportDaoImpl;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import model.ReportRow;
import view.Report_Nawaraj;
/**
 * Connects the reports screen to the aid requests in the database.
 *
 * @author Nawaraj
 */
public class ReportController {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private final ReportDao reportDao = new ReportDaoImpl();
    private final Report_Nawaraj reportView;
    public ReportController(Report_Nawaraj reportView) {
        this.reportView = reportView;
        reportView.addGenerateListener(new GenerateListener());
        reportView.addPrintListener(new PrintListener());
        reportView.addDownloadListener(new DownloadListener());
        clearReport("Choose the details and click Generate Report.");
    }
    public void open() {
        this.reportView.setVisible(true);
    }
    public void close() {
        this.reportView.dispose();
    }
    class GenerateListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String type = reportView.getReportTypeBox().getSelectedItem().toString().trim();
            LocalDate from = readDate(reportView.getFromDateField().getText());
            LocalDate to = readDate(reportView.getToDateField().getText());
            if (reportView.getReportTypeBox().getSelectedIndex() <= 0) {
                JOptionPane.showMessageDialog(reportView, "Please select a report type.");
            }
                return;
            if (!type.equals("Aid Requests")) {
                JOptionPane.showMessageDialog(reportView, "This report is not ready yet. Please choose Aid Requests.");
                return;
            }
            if (from == null || to == null) {
                JOptionPane.showMessageDialog(reportView, "Please enter both dates as DD/MM/YYYY.");
                return;
            }
            if (from.isAfter(to)) {
                JOptionPane.showMessageDialog(reportView, "From date must be before To date.");
                return;
            }
            List<ReportRow> rows = reportDao.getAidRequestReport(from.toString(), to.toString(), selectedArea());
            if (rows == null) {
                clearReport("Report not generated.");
                JOptionPane.showMessageDialog(reportView, "Could not generate the report. Please try again.");
            } else if (rows.isEmpty()) {
                clearReport("No records found.");
                JOptionPane.showMessageDialog(reportView, "No records found for these details.");
            } else {
                showReport(rows);
                reportView.getPreviewLabel().setText("Aid Requests: " + from.format(DATE_FORMAT)
                        + " - " + to.format(DATE_FORMAT));
            }
        }
    }
    class PrintListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (!hasReport()) {
                return;
            }
            try {
                MessageFormat title = new MessageFormat(reportView.getPreviewLabel().getText());
                reportView.getReportTable().print(JTable.PrintMode.FIT_WIDTH, title, null);
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(reportView, "Could not print the report.");
            }
        }
    }
    class DownloadListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (!hasReport()) {
                return;
            }
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File("aid_requests_report.csv"));
            if (chooser.showSaveDialog(reportView) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            File file = chooser.getSelectedFile();
            if (file.exists() && JOptionPane.showConfirmDialog(reportView, "This file already exists. Replace it?",
                    "Download", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                Files.write(file.toPath(), reportText().getBytes(StandardCharsets.UTF_8));
                JOptionPane.showMessageDialog(reportView, "Report downloaded.");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(reportView, "Could not download the report.");
            }
        }
    }
    private LocalDate readDate(String text) {
        try {
            return LocalDate.parse(text.trim(), DATE_FORMAT);
        } catch (DateTimeParseException ex) {
    }
        }
            return null;
    private String selectedArea() {
        String area = reportView.getAreaBox().getSelectedItem().toString().trim();
        if (area.isEmpty() || area.startsWith("All area")) {
            return "";
        }
        return area.startsWith("- ") ? area.substring(2) : area;
    }
    private void showReport(List<ReportRow> rows) {
        DefaultTableModel model = reportModel();
        model.setRowCount(0);
        int requests = 0;
        int completed = 0;
        int pending = 0;
        for (ReportRow row : rows) {
            model.addRow(new Object[]{row.getAidType(), String.valueOf(row.getRequests()),
                String.valueOf(row.getCompleted()), String.valueOf(row.getPending())});
            requests += row.getRequests();
            completed += row.getCompleted();
            pending += row.getPending();
        }
        model.addRow(new Object[]{"Total", String.valueOf(requests),
            String.valueOf(completed), String.valueOf(pending)});
    }
    private void clearReport(String message) {
        reportModel().setRowCount(0);
        reportView.getPreviewLabel().setText(message);
    }
    private boolean hasReport() {
        if (reportModel().getRowCount() == 0) {
            JOptionPane.showMessageDialog(reportView, "Please generate a report first.");
            return false;
        }
        return true;
    }
    private String reportText() {
        DefaultTableModel model = reportModel();
        StringBuilder text = new StringBuilder("Aid Type,Requests,Completed,Pending\r\n");
        for (int row = 0; row < model.getRowCount(); row++) {
            text.append('"').append(model.getValueAt(row, 0).toString().replace("\"", "\"\"")).append('"');
            for (int column = 1; column < model.getColumnCount(); column++) {
                text.append(',').append(model.getValueAt(row, column));
            }
            text.append("\r\n");
        }
        return text.toString();
    }
    private DefaultTableModel reportModel() {
        return (DefaultTableModel) reportView.getReportTable().getModel();
    }
}
