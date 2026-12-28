package controller;

import dao.AidRequestDAO;
import model.AidRequest;
import model.PillRenderer;
import model.IconColorUtil;
import view.AidRequestManagement;
import view.ShelterManagement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class AidRequestsController {

    private final AidRequestManagement view;
    private final AidRequestDAO dao;

    private List<AidRequest> allRequests;

    private String selectedPriority = "All";
    private boolean urgentFirst = false;

    public AidRequestsController(AidRequestManagement view) {
    this.view = view;
    this.dao = new AidRequestDAO();

    setupTable();
    
    // Change active Aid Requests icon to white
view.btnAidRequests.setIcon(
        IconColorUtil.makeWhite(view.btnAidRequests.getIcon())
);

    // Highlight the active sidebar button
    // Active Aid Requests button
view.btnAidRequests.setBackground(
        java.awt.Color.decode("#185E3C"));
view.btnAidRequests.setForeground(java.awt.Color.WHITE);
view.btnAidRequests.setOpaque(true);
view.btnAidRequests.setContentAreaFilled(true);

    addListeners();
    loadRequests();
}

    private void setupTable() {

        DefaultTableModel model = new DefaultTableModel(
                new String[]{
                    "ID", "Requester", "Aid Type",
                    "Priority", "Status"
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
                .getColumn(3).setCellRenderer(new PillRenderer());

        view.tblAidRequests.getColumnModel()
                .getColumn(4).setCellRenderer(new PillRenderer());
    }

    private void loadRequests() {

        allRequests = dao.getAllRequests();

        displayRequests(allRequests);
    }

    private void displayRequests(List<AidRequest> requests) {

        DefaultTableModel model =
                (DefaultTableModel) view.tblAidRequests.getModel();

        model.setRowCount(0);

        for (AidRequest request : requests) {

            model.addRow(new Object[]{
                String.format("AR-%03d", request.getRequestId()),
                request.getRequesterName(),
                request.getAidType(),
                request.getPriority(),
                request.getStatus()
            });
        }
    }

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

    private void openShelters() {

        ShelterManagement nextView = new ShelterManagement();

        new ShelterController(nextView);

        nextView.setLocationRelativeTo(null);
        nextView.setVisible(true);

        view.dispose();
    }

    private void submitRequest() {

        String name = view.txtRequesterName.getText().trim();
        String email = view.txtEmail.getText().trim();
        String aidType = view.jComboBox1.getSelectedItem().toString();
        String priority = view.jComboBox2.getSelectedItem().toString();
        String description = view.jTextArea1.getText().trim();

        if (name.isEmpty() || email.isEmpty() || description.isEmpty()) {

            JOptionPane.showMessageDialog(
                    view,
                    "Please fill in all required fields."
            );

            return;
        }

        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            JOptionPane.showMessageDialog(
                    view,
                    "Please enter a valid email address."
            );

            return;
        }

        AidRequest request = new AidRequest(
                0,
                name,
                email,
                aidType,
                priority,
                description,
                "Pending"
        );

        boolean success = dao.addRequest(request);

        if (success) {

            JOptionPane.showMessageDialog(
                    view,
                    "Aid request submitted successfully!"
            );

            view.txtRequesterName.setText("");
            view.txtEmail.setText("");
            view.jTextArea1.setText("");

            view.jComboBox1.setSelectedIndex(0);
            view.jComboBox2.setSelectedIndex(0);

            loadRequests();

            selectedPriority = "All";
            urgentFirst = false;

            view.jTextField1.setText("");

        } else {

            JOptionPane.showMessageDialog(
                    view,
                    "Unable to submit request. Check your database connection."
            );
        }
    }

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

    private void applyFilters() {

        String keyword = view.jTextField1.getText()
                .trim().toLowerCase();

        List<AidRequest> filtered = new ArrayList<>();

        for (AidRequest request : allRequests) {

            boolean matchesName = request.getRequesterName()
                    .toLowerCase().contains(keyword);

            String requestId = String.format(
                    "AR-%03d", request.getRequestId()
            ).toLowerCase();

            String numericId = String.valueOf(
                    request.getRequestId()
            );

            boolean matchesId = requestId.contains(keyword)
                    || numericId.equals(keyword);

            boolean matchesPriority =
                    selectedPriority.equals("All")
                    || request.getPriority().equalsIgnoreCase(
                            selectedPriority);

            if ((matchesName || matchesId) && matchesPriority) {
                filtered.add(request);
            }
        }

        if (urgentFirst) {
            sortRequests(filtered);
        }

        displayRequests(filtered);
    }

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

    public static void main(String[] args) {

        java.awt.EventQueue.invokeLater(() -> {

            AidRequestManagement view = new AidRequestManagement();

            new AidRequestsController(view);

            view.setLocationRelativeTo(null);
            view.setVisible(true);
        });
    }
}
