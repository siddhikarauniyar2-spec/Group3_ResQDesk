
package controller;

import dao.ShelterDAO;
import model.Shelter;
import model.PillRenderer;
import model.IconColorUtil;
import view.ShelterManagement;
import view.AidRequestManagement;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.util.ArrayList;
import java.util.List;

public class ShelterController {

    private final ShelterManagement view;
    private final ShelterDAO dao;

    private List<Shelter> shelterList = new ArrayList<>();
    private String selectedFilter = "All";

    public ShelterController(ShelterManagement view) {
    this.view = view;
    this.dao = new ShelterDAO();

    setupTable();
    
    // Change active Shelters icon to white
view.btnShelters.setIcon(
        IconColorUtil.makeWhite(view.btnShelters.getIcon())
);

    // Highlight the active sidebar button
    // Active Shelters button
view.btnShelters.setBackground(
        java.awt.Color.decode("#185E3C"));
view.btnShelters.setForeground(java.awt.Color.WHITE);
view.btnShelters.setOpaque(true);
view.btnShelters.setContentAreaFilled(true);

    addListeners();
    loadShelters();
}

    private void setupTable() {

        DefaultTableModel model = new DefaultTableModel(
                new String[]{
                    "Shelter", "Area", "Occupied",
                    "Space Left", "Status"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        view.tblShelterList.setModel(model);
        view.tblShelterList.setRowHeight(59);

        view.tblShelterList.getColumnModel()
                .getColumn(4).setCellRenderer(new PillRenderer());
    }

    private void addListeners() {

        view.btnSaveShelter.addActionListener(e -> saveShelter());

        view.btnFilter.addActionListener(e -> filterShelters());

        view.btnAidRequest.addActionListener(e -> openAidRequests());

        view.txtSearch.getDocument().addDocumentListener(
                new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                displayShelters();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                displayShelters();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                displayShelters();
            }
        });
    }

    private void openAidRequests() {

        AidRequestManagement nextView = new AidRequestManagement();

        new AidRequestsController(nextView);

        nextView.setLocationRelativeTo(null);
        nextView.setVisible(true);

        view.dispose();
    }

    private void loadShelters() {

        shelterList = dao.getAll();
        displayShelters();
    }

    private void saveShelter() {

        String name = view.txtShelterName1.getText().trim();
        String area = view.cmbAreaWard.getSelectedItem().toString();
        String capacityText = view.txtMaximumCapacity.getText().trim();
        String occupancyText = view.txtCurrentOccupancy.getText().trim();
        String status = view.cmbStatus.getSelectedItem().toString();

        if (name.isEmpty() || capacityText.isEmpty()
                || occupancyText.isEmpty()
                || view.cmbAreaWard.getSelectedIndex() == 0) {

            JOptionPane.showMessageDialog(
                    view,
                    "Please fill in all required fields.",
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        int capacity;
        int occupancy;

        try {
            capacity = Integer.parseInt(capacityText);
            occupancy = Integer.parseInt(occupancyText);

        } catch (NumberFormatException e) {

            JOptionPane.showMessageDialog(
                    view,
                    "Capacity and occupancy must be valid numbers.",
                    "Invalid Input",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        if (capacity <= 0 || occupancy < 0) {

            JOptionPane.showMessageDialog(
                    view,
                    "Capacity must be greater than zero and occupancy cannot be negative.",
                    "Invalid Input",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        if (occupancy > capacity) {

            JOptionPane.showMessageDialog(
                    view,
                    "Current occupancy cannot exceed maximum capacity.",
                    "Invalid Occupancy",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        Shelter shelter = new Shelter(
                name, area, capacity, occupancy, status
        );

        boolean success = dao.insert(shelter);

        if (success) {

            JOptionPane.showMessageDialog(
                    view,
                    "Shelter saved successfully!",
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE
            );

            clearFields();
            loadShelters();

        } else {

            JOptionPane.showMessageDialog(
                    view,
                    "Could not save shelter. Please check your database connection.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void clearFields() {

        view.txtShelterName1.setText("");
        view.txtMaximumCapacity.setText("");
        view.txtCurrentOccupancy.setText("");

        view.cmbAreaWard.setSelectedIndex(0);
        view.cmbStatus.setSelectedIndex(0);
    }

    private void displayShelters() {

        DefaultTableModel model =
                (DefaultTableModel) view.tblShelterList.getModel();

        model.setRowCount(0);

        String keyword = view.txtSearch.getText()
                .trim().toLowerCase();

        int count = 0;

        for (Shelter shelter : shelterList) {

            String displayStatus = shelter.getDisplayStatus();

            boolean matchesSearch =
                    shelter.getName().toLowerCase().contains(keyword)
                    || shelter.getArea().toLowerCase().contains(keyword)
                    || displayStatus.toLowerCase().contains(keyword);

            boolean matchesFilter =
                    selectedFilter.equals("All")
                    || displayStatus.equalsIgnoreCase(selectedFilter);

            if (matchesSearch && matchesFilter) {

                model.addRow(new Object[]{
                    shelter.getName(),
                    shelter.getArea(),
                    shelter.getOccupancy() + " / " + shelter.getCapacity(),
                    shelter.getSpaceLeft(),
                    displayStatus
                });

                count++;
            }
        }

        view.jLabel7.setText(count + " shelters");
    }

    private void filterShelters() {

        String[] options = {
            "All", "Available", "Nearly Full", "Full", "Inactive"
        };

        String choice = (String) JOptionPane.showInputDialog(
                view,
                "Select shelter status:",
                "Filter Shelters",
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                selectedFilter
        );

        if (choice != null) {
            selectedFilter = choice;
            displayShelters();
        }
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            ShelterManagement view = new ShelterManagement();

            new ShelterController(view);

            view.setLocationRelativeTo(null);
            view.setVisible(true);
        });
    }
}
