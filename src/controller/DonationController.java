package controller;

import dao.DonationDAO;
import model.Donation;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Component;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Connects the Donation screen's existing Swing components to DonationDAO.
 * Pass the component variables created by NetBeans GUI Builder to this class.
 */
public class DonationController {
    private final DonationDAO dao;
    private final JTextField donorField;
    private final JTextField itemField;
    private final JTextField dateField;
    private final JComboBox<String> allocatedCombo;
    private final JTextField searchField;
    private final JTable donationTable;
    private final JLabel totalReceivedLabel;
    private final JLabel totalDistributedLabel;
    private final JLabel remainingLabel;
    private final JLabel donationCountLabel;
    private final Component parent;
    private String currentFilter = "ALL";

    private static final DateTimeFormatter INPUT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu");

    public DonationController(
            DonationDAO dao,
            JTextField donorField,
            JTextField itemField,
            JTextField dateField,
            JComboBox<String> allocatedCombo,
            JTextField searchField,
            JTable donationTable,
            JLabel totalReceivedLabel,
            JLabel totalDistributedLabel,
            JLabel remainingLabel,
            JLabel donationCountLabel,
            Component parent) {

        this.dao = dao;
        this.donorField = donorField;
        this.itemField = itemField;
        this.dateField = dateField;
        this.allocatedCombo = allocatedCombo;
        this.searchField = searchField;
        this.donationTable = donationTable;
        this.totalReceivedLabel = totalReceivedLabel;
        this.totalDistributedLabel = totalDistributedLabel;
        this.remainingLabel = remainingLabel;
        this.donationCountLabel = donationCountLabel;
        this.parent = parent;

        configureTable();
        configureSearch();
        refreshScreen();
    }

    private void configureTable() {
        donationTable.setModel(new DefaultTableModel(
            new Object[]{"ID", "Donor", "Item / Amount", "Date",
                         "Allocated To", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        donationTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    }

    private void configureSearch() {
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshTableOnly(); }
            public void removeUpdate(DocumentEvent e) { refreshTableOnly(); }
            public void changedUpdate(DocumentEvent e) { refreshTableOnly(); }
        });
    }

    public void saveDonation() {
        String donor = donorField.getText().trim();
        String item = itemField.getText().trim();
        String dateText = dateField.getText().trim();
        Object selected = allocatedCombo.getSelectedItem();
        String area = selected == null ? "" : selected.toString().trim();

        if (donor.isEmpty() || item.isEmpty() || dateText.isEmpty()) {
            showMessage("Please fill in donor name, item/amount and date.",
                        "Missing information", JOptionPane.WARNING_MESSAGE);
            return;
        }

        LocalDate date;
        try {
            date = LocalDate.parse(dateText, INPUT_DATE);
        } catch (DateTimeParseException ex) {
            showMessage("Enter the date as DD/MM/YYYY, for example 04/10/2026.",
                        "Invalid date", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (area.equalsIgnoreCase("Select relief area")
                || area.equalsIgnoreCase("Not Allocated")) {
            area = "";
        }

        try {
            dao.addDonation(new Donation(donor, item, date, area));
            clearForm();
            refreshScreen();
            showMessage("Donation saved successfully.", "Success",
                        JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            showDatabaseError(ex);
        }
    }

    public void refreshScreen() {
        refreshTableOnly();
        refreshStatistics();
    }

    private void refreshTableOnly() {
        try {
            List<Donation> donations =
                    dao.findDonations(searchField.getText(), currentFilter);

            DefaultTableModel model = (DefaultTableModel) donationTable.getModel();
            model.setRowCount(0);

            for (Donation d : donations) {
                model.addRow(new Object[]{
                    d.getDonationId(),
                    d.getDonorName(),
                    d.getItemAmount(),
                    d.getDonationDate().format(INPUT_DATE),
                    d.getAllocatedTo() == null ? "Not Allocated" : d.getAllocatedTo(),
                    d.getStatus()
                });
            }

            if (donationCountLabel != null) {
                donationCountLabel.setText(donations.size() + " donations");
            }
        } catch (Exception ex) {
            showDatabaseError(ex);
        }
    }

    private void refreshStatistics() {
        try {
            int received = dao.countAll();
            int distributed = dao.countByStatus("ALLOCATED");
            int remaining = dao.countByStatus("NOT ALLOCATED");

            totalReceivedLabel.setText(String.valueOf(received));
            totalDistributedLabel.setText(String.valueOf(distributed));
            remainingLabel.setText(String.valueOf(remaining));
        } catch (Exception ex) {
            showDatabaseError(ex);
        }
    }

    public void showFilterDialog() {
        String[] choices = {"All donations", "Allocated", "Not Allocated"};
        String selected = (String) JOptionPane.showInputDialog(
                parent, "Choose which donations to display:", "Filter donations",
                JOptionPane.QUESTION_MESSAGE, null, choices, choices[0]);

        if (selected == null) return;

        if ("Allocated".equals(selected)) currentFilter = "ALLOCATED";
        else if ("Not Allocated".equals(selected)) currentFilter = "NOT ALLOCATED";
        else currentFilter = "ALL";

        refreshTableOnly();
    }

    public void showNotifications() {
        try {
            int pending = dao.countByStatus("NOT ALLOCATED");
            JOptionPane.showMessageDialog(parent,
                    "Donations not yet allocated: " + pending,
                    "Donation notifications", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            showDatabaseError(ex);
        }
    }

    public void showProfile(String coordinatorName) {
        JOptionPane.showMessageDialog(parent,
                "Coordinator: " + coordinatorName,
                "Profile", JOptionPane.INFORMATION_MESSAGE);
    }

    public void logout(JFrame window) {
        int answer = JOptionPane.showConfirmDialog(parent,
                "Are you sure you want to log out?", "Confirm logout",
                JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            window.dispose();
            // Open your Login JFrame here, for example:
            // new Login().setVisible(true);
        }
    }

    public void allocateSelectedDonation() {
        int row = donationTable.getSelectedRow();
        if (row < 0) {
            showMessage("Select a donation from the table first.",
                    "No donation selected", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = donationTable.convertRowIndexToModel(row);
        int donationId = Integer.parseInt(
                donationTable.getModel().getValueAt(modelRow, 0).toString());

        String currentArea = String.valueOf(
                donationTable.getModel().getValueAt(modelRow, 4));
        String newArea = JOptionPane.showInputDialog(parent,
                "Enter the relief area / ward:", currentArea);

        if (newArea == null) return;

        try {
            dao.updateAllocation(donationId, newArea);
            refreshScreen();
            showMessage("Donation allocation updated.", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            showDatabaseError(ex);
        }
    }

    public void deleteSelectedDonation() {
        int row = donationTable.getSelectedRow();
        if (row < 0) {
            showMessage("Select a donation from the table first.",
                    "No donation selected", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = donationTable.convertRowIndexToModel(row);
        int id = Integer.parseInt(
                donationTable.getModel().getValueAt(modelRow, 0).toString());

        int answer = JOptionPane.showConfirmDialog(parent,
                "Delete the selected donation permanently?",
                "Confirm delete", JOptionPane.YES_NO_OPTION);

        if (answer == JOptionPane.YES_OPTION) {
            try {
                dao.deleteDonation(id);
                refreshScreen();
            } catch (Exception ex) {
                showDatabaseError(ex);
            }
        }
    }

    private void clearForm() {
        donorField.setText("");
        itemField.setText("");
        dateField.setText("");
        if (allocatedCombo.getItemCount() > 0) {
            allocatedCombo.setSelectedIndex(0);
        }
    }

    private void showMessage(String message, String title, int type) {
        JOptionPane.showMessageDialog(parent, message, title, type);
    }

    private void showDatabaseError(Exception ex) {
        ex.printStackTrace();
        showMessage("The operation could not be completed.\n"
                + "Check your MySQL connection and table setup.\n"
                + ex.getMessage(),
                "Database error", JOptionPane.ERROR_MESSAGE);
    }
}
