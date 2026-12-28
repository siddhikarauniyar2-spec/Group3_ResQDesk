package controller;

import dao.AidRequestDAO;
import model.AidRequest;
import model.PillRenderer;
import model.IconColorUtil;
import view.AidRequestManagement;
import view.ShelterManagement;

import javax.swing.Timer;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AidRequestsController {

    private final AidRequestManagement view;
    private final AidRequestDAO dao;

    private List<AidRequest> allRequests;

    private String selectedPriority = "All";
    private boolean urgentFirst = false;

    private Timer refreshTimer;

    public AidRequestsController(AidRequestManagement view) {

        this.view = view;
        this.dao = new AidRequestDAO();

        setupTable();

        // Change active Aid Requests icon to white
        view.btnAidRequests.setIcon(
                IconColorUtil.makeWhite(view.btnAidRequests.getIcon())
        );

        // Highlight active sidebar button
        view.btnAidRequests.setBackground(
                java.awt.Color.decode("#185E3C")
        );
        view.btnAidRequests.setForeground(java.awt.Color.WHITE);
        view.btnAidRequests.setOpaque(true);
        view.btnAidRequests.setContentAreaFilled(true);

        addListeners();
        loadRequests();

        // Start automatic refresh
        startAutoRefresh();
    }

    // ---------------- TABLE SETUP ----------------

    private void setupTable() {

        DefaultTableModel model = new DefaultTableModel(
                new String[]{
                    "ID", "Requester", "Location",
                    "Aid Type", "Priority", "Status"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        view.tblAidRequests.setModel(model);
        view.tblAidRequests.setRowHeight(61);

        view.tblAidRequests.getColumnModel()
                .getColumn(4).setCellRenderer(new PillRenderer());

        view.tblAidRequests.getColumnModel()
                .getColumn(5).setCellRenderer(new PillRenderer());
    }

    // ---------------- LOAD REQUESTS ----------------

    private void loadRequests() {

        allRequests = dao.getAllRequests();

        if (allRequests == null) {
            allRequests = new ArrayList<>();
        }

        applyFilters();
    }

    // ---------------- AUTO REFRESH ----------------

    private void startAutoRefresh() {

        refreshTimer = new Timer(5000, e -> {

            allRequests = dao.getAllRequests();

            if (allRequests == null) {
                allRequests = new ArrayList<>();
            }

            applyFilters();
        });

        refreshTimer.start();
    }

    // ---------------- DISPLAY REQUESTS ----------------

    private void displayRequests(List<AidRequest> requests) {

        DefaultTableModel model =
                (DefaultTableModel) view.tblAidRequests.getModel();

        model.setRowCount(0);

        for (AidRequest request : requests) {

            model.addRow(new Object[]{
                String.format("AR-%03d", request.getRequestId()),
                request.getRequesterName(),
                request.getLocation(),
                request.getAidType(),
                request.getPriority(),
                request.getStatus()
            });
        }
    }

    // ---------------- BUTTON LISTENERS ----------------

    private void addListeners() {

        view.btnSubmitRequest.addActionListener(e -> submitRequest());

        view.jButton2.addActionListener(e -> filterRequests());

        view.jButton3.addActionListener(e -> sortUrgentFirst());

        view.btnShelters.addActionListener(e -> openShelters());

        view.jTextField1.getDocument().addDocumentListener(
                new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilters();
            }
        });
    }

    // ---------------- OPEN SHELTERS ----------------

    private void openShelters() {

        // Stop timer when leaving this screen
        if (refreshTimer != null) {
            refreshTimer.stop();
        }

        ShelterManagement nextView = new ShelterManagement();

        new ShelterController(nextView);

        nextView.setLocationRelativeTo(null);
        nextView.setVisible(true);

        view.dispose();
    }

    // ---------------- SUBMIT REQUEST ----------------

    private void submitRequest() {

        String name = view.txtRequesterName.getText().trim();
        String email = view.txtEmail.getText().trim();
        String location = view.txtLocation.getText().trim();

        String aidType = view.jComboBox1.getSelectedItem().toString();
        String priority = view.jComboBox2.getSelectedItem().toString();

        String description = view.jTextArea1.getText().trim();

        // Validate required fields
        if (name.isEmpty() || email.isEmpty()
                || location.isEmpty() || description.isEmpty()) {

            JOptionPane.showMessageDialog(
                    view,
                    "Please fill in all required fields."
            );

            return;
        }

        // Validate email
        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            JOptionPane.showMessageDialog(
                    view,
                    "Please enter a valid email address."
            );

            return;
        }

        // Create request
        AidRequest request = new AidRequest(
                0,
                name,
                email,
                aidType,
                priority,
                description,
                "Pending"
        );

        request.setLocation(location);

        // Save to database
        boolean success = dao.addRequest(request);

        if (success) {

            JOptionPane.showMessageDialog(
                    view,
                    "Aid request submitted successfully!"
            );

            // Clear fields
            view.txtRequesterName.setText("");
            view.txtEmail.setText("");
            view.txtLocation.setText("");
            view.jTextArea1.setText("");

            // Reset selections
            view.jComboBox1.setSelectedIndex(0);
            view.jComboBox2.setSelectedIndex(0);

            selectedPriority = "All";
            urgentFirst = false;

            view.jTextField1.setText("");

            loadRequests();

        } else {

            JOptionPane.showMessageDialog(
                    view,
                    "Unable to submit request. Check your database connection."
            );
        }
    }

    // ---------------- PRIORITY FILTER ----------------

    private void filterRequests() {

        String[] priorities = {
            "All", "Urgent", "Normal", "Low"
        };

        String choice = (String) JOptionPane.showInputDialog(
                view,
                "Select priority:",
                "Filter Aid Requests",
                JOptionPane.QUESTION_MESSAGE,
                null,
                priorities,
                selectedPriority
        );

        if (choice != null) {

            selectedPriority = choice;
            applyFilters();
        }
    }

    // ---------------- SEARCH AND FILTER ----------------

    private void applyFilters() {

        if (allRequests == null) {
            return;
        }

        String keyword = view.jTextField1.getText()
                .trim().toLowerCase();

        List<AidRequest> filtered = new ArrayList<>();

        for (AidRequest request : allRequests) {

            String name = request.getRequesterName() == null
                    ? "" : request.getRequesterName().toLowerCase();

            String location = request.getLocation() == null
                    ? "" : request.getLocation().toLowerCase();

            String aidType = request.getAidType() == null
                    ? "" : request.getAidType().toLowerCase();

            String priority = request.getPriority() == null
                    ? "" : request.getPriority().toLowerCase();

            String status = request.getStatus() == null
                    ? "" : request.getStatus().toLowerCase();

            String requestId = String.format(
                    "AR-%03d", request.getRequestId()
            ).toLowerCase();

            String numericId = String.valueOf(
                    request.getRequestId()
            );

            boolean matchesSearch =
                    name.contains(keyword)
                    || location.contains(keyword)
                    || aidType.contains(keyword)
                    || priority.contains(keyword)
                    || status.contains(keyword)
                    || requestId.contains(keyword)
                    || numericId.equals(keyword);

            boolean matchesPriority =
                    selectedPriority.equals("All")
                    || request.getPriority().equalsIgnoreCase(
                            selectedPriority
                    );

            if (matchesSearch && matchesPriority) {
                filtered.add(request);
            }
        }

        if (urgentFirst) {
            sortRequests(filtered);
        }

        displayRequests(filtered);
    }

    // ---------------- URGENT FIRST SORTING ----------------

    private void sortUrgentFirst() {

        urgentFirst = !urgentFirst;

        applyFilters();
    }

    private void sortRequests(List<AidRequest> requests) {

        requests.sort(Comparator.comparingInt(request -> {

            String priority = request.getPriority();

            if (priority.equalsIgnoreCase("Urgent")) {
                return 1;
            } else if (priority.equalsIgnoreCase("Normal")) {
                return 2;
            } else {
                return 3;
            }
        }));
    }

    // ---------------- MAIN METHOD ----------------

    public static void main(String[] args) {

        java.awt.EventQueue.invokeLater(() -> {

            AidRequestManagement view = new AidRequestManagement();

            new AidRequestsController(view);

            view.setLocationRelativeTo(null);
            view.setVisible(true);
        });
    }
}
