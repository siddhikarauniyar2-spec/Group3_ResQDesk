package controller;

import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.time.format.DateTimeFormatter;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.function.Consumer;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.*;

final class CitizenHomeDialogs {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    static final String[] TYPES = {"Food Aid", "Water", "Shelter", "Medical Aid", "Clothing", "Other"};
    record RequestInput(String type, int wardNo, int peopleCount, String description, String urgency) {}
    record ProfileInput(String fullName, String contactNumber, String email, Integer wardNo) {}
    record Filters(String status, String urgency, String type) {
        static Filters all() { return new Filters("All", "All", "All"); }
    }

    private final Component parent;
    CitizenHomeDialogs(Component parent) { this.parent = parent; }

    void info(String text) { JOptionPane.showMessageDialog(parent, text, "ResQDesk", JOptionPane.INFORMATION_MESSAGE); }
    void error(String text) { JOptionPane.showMessageDialog(parent, text, "Citizen Homepage", JOptionPane.ERROR_MESSAGE); }

    private JPanel form() { return new JPanel(new GridLayout(0, 2, 8, 8)); }
    private void row(JPanel panel, String label, Component field) {
        panel.add(new JLabel(label)); panel.add(field);
    }
    private JComboBox<Integer> wards(Integer selected) {
        JComboBox<Integer> box = new JComboBox<>();
        for (int ward = 1; ward <= 13; ward++) box.addItem(ward);
        box.setSelectedItem(selected == null ? 1 : selected);
        return box;
    }

    RequestInput request(Citizen citizen) {
        JComboBox<String> type = new JComboBox<>(TYPES);
        JComboBox<Integer> ward = wards(citizen.wardNo());
        JSpinner people = new JSpinner(new SpinnerNumberModel(1, 1, 1000000, 1));
        JComboBox<String> urgency = new JComboBox<>(new String[]{"Normal", "Urgent"});
        JTextArea description = new JTextArea(4, 24);
        description.setLineWrap(true); description.setWrapStyleWord(true);
        JPanel fields = form();
        row(fields, "Aid type", type); row(fields, "Ward", ward);
        row(fields, "People affected", people); row(fields, "Urgency", urgency);
        row(fields, "Description (optional)", new JScrollPane(description));
        JPanel body = new JPanel(new BorderLayout(0, 8)); body.add(fields, BorderLayout.CENTER);
        body.add(new JLabel(citizen.demo() ? "Demo mode: this is a classroom test only."
                : "Your request will be saved for review."), BorderLayout.NORTH);
        while (JOptionPane.showConfirmDialog(parent, body, "Request Aid",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try { people.commitEdit(); } catch (java.text.ParseException e) { error("Enter a valid whole number of people."); continue; }
            String notes = description.getText().trim();
            int count = ((Number) people.getValue()).intValue();
            if (count < 1 || count > 1000000) { error("People affected must be between 1 and 1,000,000."); continue; }
            if (notes.length() > 500) { error("Description must be at most 500 characters."); continue; }
            return new RequestInput((String) type.getSelectedItem(), (Integer) ward.getSelectedItem(), count,
                    notes.isEmpty() ? null : notes, urgency.getSelectedIndex() == 1 ? "URGENT" : "NORMAL");
        }
        return null;
    }

    ProfileInput profile(Citizen citizen) {
        JTextField name = new JTextField(citizen.fullName(), 25);
        JTextField phone = new JTextField(citizen.contactNumber() == null ? "" : citizen.contactNumber(), 25);
        JTextField email = new JTextField(citizen.email() == null ? "" : citizen.email(), 25);
        JComboBox<String> ward = new JComboBox<>();
        ward.addItem("Not set");
        for (int n = 1; n <= 13; n++) ward.addItem("Ward " + n);
        ward.setSelectedIndex(citizen.wardNo() == null ? 0 : citizen.wardNo());
        JPanel fields = form();
        row(fields, "Full name", name); row(fields, "Mobile (optional)", phone);
        row(fields, "Email (optional)", email); row(fields, "Ward", ward);
        while (JOptionPane.showConfirmDialog(parent, fields, "Profile & Settings",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String n = name.getText().trim(), p = phone.getText().trim(), e = email.getText().trim();
            if (n.isBlank() || n.length() > 150) { error("Enter a valid name (1 to 150 characters)."); continue; }
            if (!p.isBlank() && !p.matches("(97|98)[0-9]{8}")) {
                error("Mobile number must be 10 digits and begin with 97 or 98."); continue;
            }
            if (!e.isBlank() && (e.length() > 150 || !e.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))) {
                error("Enter a valid email address."); continue;
            }
            return new ProfileInput(n, p.isBlank() ? null : p, e.isBlank() ? null : e,
                    ward.getSelectedIndex() == 0 ? null : ward.getSelectedIndex());
        }
        return null;
    }

    Filters filters(Filters current) {
        JComboBox<String> status = new JComboBox<>(new String[]{"All", "PENDING", "APPROVED", "IN_PROGRESS", "COMPLETED"});
        JComboBox<String> urgency = new JComboBox<>(new String[]{"All", "NORMAL", "URGENT"});
        JComboBox<String> type = new JComboBox<>(); type.addItem("All"); for (String value : TYPES) type.addItem(value);
        status.setSelectedItem(current.status()); urgency.setSelectedItem(current.urgency()); type.setSelectedItem(current.type());
        JPanel fields = form(); row(fields, "Status", status); row(fields, "Urgency", urgency); row(fields, "Aid type", type);
        int choice = JOptionPane.showConfirmDialog(parent, fields, "Filter My Requests", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return choice == JOptionPane.OK_OPTION ? new Filters((String) status.getSelectedItem(),
                (String) urgency.getSelectedItem(), (String) type.getSelectedItem()) : null;
    }

    private JTable table(String[] columns, Object[][] rows) {
        JTable table = new JTable(new DefaultTableModel(rows, columns) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        });
        table.setRowHeight(25); table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        if (rows.length > 0) table.setRowSelectionInterval(0, 0);
        return table;
    }
    private JScrollPane scroll(JTable table, int w, int h) {
        JScrollPane pane = new JScrollPane(table); pane.setPreferredSize(new Dimension(w, h)); return pane;
    }
    private JScrollPane detailArea(String content) {
        JTextArea area = new JTextArea(content, 10, 45); area.setEditable(false);
        area.setLineWrap(true); area.setWrapStyleWord(true); area.setCaretPosition(0);
        return new JScrollPane(area);
    }

    boolean requestDetails(AidRequest r, List<AidRequestHistory> history) {
        String details = "Request: " + reference(r.requestId()) + "\nAid type: " + r.requestType()
                + "\nStatus: " + status(r.status()) + "\nUrgency: " + status(r.urgency())
                + "\nWard: " + r.wardNo() + "\nPeople affected: " + r.peopleCount()
                + "\nSubmitted: " + r.submittedAt().format(DATE_TIME) + "\n\nDescription:\n"
                + (r.description() == null ? "No description provided." : r.description());
        Object[][] rows = history.stream().map(h -> new Object[]{h.eventAt().format(DATE_TIME),
            historyEvent(h.eventType()), h.status() == null ? "Not recorded" : status(h.status()),
            h.remark() == null ? "-" : h.remark()}).toArray(Object[][]::new);
        JTable timeline = table(new String[]{"Recorded date & time", "Event", "Status", "Remark"}, rows);
        timeline.getColumnModel().getColumn(0).setPreferredWidth(170);
        timeline.getColumnModel().getColumn(1).setPreferredWidth(190);
        timeline.getColumnModel().getColumn(2).setPreferredWidth(110);
        timeline.getColumnModel().getColumn(3).setPreferredWidth(300);
        JTextArea remark = new JTextArea(3, 48);
        remark.setEditable(false); remark.setLineWrap(true); remark.setWrapStyleWord(true);
        Runnable showRemark = () -> {
            int index = timeline.getSelectedRow();
            remark.setText(index < 0 ? "Select a timeline event to read its full remark."
                    : history.get(index).remark() == null ? "No remark recorded." : history.get(index).remark());
            remark.setCaretPosition(0);
        };
        timeline.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showRemark.run(); });
        showRemark.run();
        JPanel historyPanel = new JPanel(new BorderLayout(0, 8));
        historyPanel.add(scroll(timeline, 800, 230), BorderLayout.CENTER);
        historyPanel.add(new JScrollPane(remark), BorderLayout.SOUTH);
        JTabbedPane tabs = new JTabbedPane();
        JScrollPane overview = detailArea(details);
        overview.setPreferredSize(new Dimension(800, 300));
        tabs.addTab("Request Overview", overview);
        tabs.addTab("Status Timeline (" + history.size() + ")", historyPanel);
        tabs.setSelectedIndex(1);
        int choice = JOptionPane.showOptionDialog(parent, tabs, "Aid Request Details",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null,
                new Object[]{"Download PDF Receipt", "Close"}, "Close");
        return choice == 0;
    }

    private String historyEvent(String event) {
        return switch (event) {
            case "SUBMITTED" -> "Submitted";
            case "STATUS_CHANGED" -> "Status changed";
            case "REMARK_UPDATED" -> "Remark updated";
            case "STATUS_SNAPSHOT" -> "Current status recorded (snapshot)";
            default -> event;
        };
    }

    record ReceiptTarget(Path file, boolean overwrite) {}

    ReceiptTarget chooseReceipt(int requestId) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Download Aid Request Receipt");
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("PDF document (*.pdf)", "pdf"));
        chooser.setAcceptAllFileFilterUsed(false);
        java.io.File downloads = new java.io.File(System.getProperty("user.home"), "Downloads");
        if (downloads.isDirectory()) chooser.setCurrentDirectory(downloads);
        chooser.setSelectedFile(new java.io.File("ResQDesk_" + reference(requestId) + "_receipt.pdf"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return null;
        Path destination = chooser.getSelectedFile().toPath().toAbsolutePath().normalize();
        if (!destination.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
            destination = destination.resolveSibling(destination.getFileName() + ".pdf");
        }
        boolean exists = Files.exists(destination);
        if (exists && JOptionPane.showConfirmDialog(parent, "A file already exists. Replace it?",
                "Replace PDF", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return null;
        return new ReceiptTarget(destination, exists);
    }

    private JTable requestsTable(List<AidRequest> requests) {
        Object[][] rows = requests.stream().map(r -> new Object[]{reference(r.requestId()), r.requestType(),
            "Ward " + r.wardNo(), r.peopleCount(), status(r.status()), status(r.urgency()),
            r.submittedAt().format(DATE_TIME)}).toArray(Object[][]::new);
        return table(new String[]{"Reference", "Aid type", "Ward", "People", "Status", "Urgency", "Submitted"}, rows);
    }

    void requests(List<AidRequest> requests, Consumer<AidRequest> openDetails) {
        if (requests.isEmpty()) { info("No matching requests."); return; }
        JTable table = requestsTable(requests);
        int choice = JOptionPane.showOptionDialog(parent, scroll(table, 800, 280), "My Requests",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, new Object[]{"View selected", "Close"}, "View selected");
        if (choice == 0 && table.getSelectedRow() >= 0) openDetails.accept(requests.get(table.getSelectedRow()));
    }

    private JTable alertsTable(List<CitizenAlert> alerts) {
        Object[][] rows = alerts.stream().map(a -> new Object[]{a.title(), status(a.alertType()),
            status(a.severity()), coverage(a), a.createdAt().format(DATE_TIME)}).toArray(Object[][]::new);
        JTable t = table(new String[]{"Alert", "Type", "Severity", "Coverage", "Time"}, rows);
        t.getColumnModel().getColumn(0).setPreferredWidth(330);
        return t;
    }

    private String coverage(CitizenAlert alert) {
        if (alert.wardNo() != null) return "Ward " + alert.wardNo();
        return alert.citizenId() == null ? "All wards" : "Personal";
    }

    void alertDetails(CitizenAlert a) {
        JOptionPane.showMessageDialog(parent, detailArea(a.title() + "\nCoverage: " + coverage(a)
                + "\nSeverity: " + status(a.severity()) + "\n\n"
                + (a.message() == null ? "No additional details." : a.message())
                + "\n\nPublished: " + a.createdAt().format(DATE_TIME)
                + "\nExpires: " + (a.expiresAt() == null ? "Not specified" : a.expiresAt().format(DATE_TIME))),
                "Alert Details", JOptionPane.PLAIN_MESSAGE);
    }

    void alerts(List<CitizenAlert> alerts) {
        if (alerts.isEmpty()) { info("No alerts available."); return; }
        JTable table = alertsTable(alerts);
        int choice = JOptionPane.showOptionDialog(parent, scroll(table, 720, 260), "Alerts",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, new Object[]{"View selected", "Close"}, "View selected");
        if (choice == 0 && table.getSelectedRow() >= 0) alertDetails(alerts.get(table.getSelectedRow()));
    }

    boolean notifications(List<CitizenNotification> notifications) {
        if (notifications.isEmpty()) { info("No notifications."); return false; }
        Object[][] rows = notifications.stream().map(n -> new Object[]{n.readAt() == null ? "Unread" : "Read",
            n.alert().title(), n.createdAt().format(DATE_TIME)}).toArray(Object[][]::new);
        JTable table = table(new String[]{"Status", "Notification", "Time"}, rows);
        table.getColumnModel().getColumn(1).setPreferredWidth(340);
        int choice = JOptionPane.showOptionDialog(parent, scroll(table, 720, 260), "Notifications",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null,
                new Object[]{"View selected", "Mark all as read", "Close"}, "View selected");
        if (choice == 0 && table.getSelectedRow() >= 0) alertDetails(notifications.get(table.getSelectedRow()).alert());
        return choice == 1;
    }

    void search(List<AidRequest> requests, List<CitizenAlert> alerts, Consumer<AidRequest> openDetails) {
        if (requests.isEmpty() && alerts.isEmpty()) { info("No matching requests or alerts."); return; }
        JTable r = requestsTable(requests), a = alertsTable(alerts);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Aid Requests (" + requests.size() + ")", scroll(r, 800, 250));
        tabs.addTab("Alerts (" + alerts.size() + ")", scroll(a, 800, 250));
        int choice = JOptionPane.showOptionDialog(parent, tabs, "Search Results",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, new Object[]{"View selected", "Close"}, "View selected");
        if (choice == 0) {
            if (tabs.getSelectedIndex() == 0 && r.getSelectedRow() >= 0) openDetails.accept(requests.get(r.getSelectedRow()));
            if (tabs.getSelectedIndex() == 1 && a.getSelectedRow() >= 0) alertDetails(alerts.get(a.getSelectedRow()));
        }
    }

    void emergencyContacts(List<EmergencyContact> contacts) {
        if (contacts.isEmpty()) {
            info("No verified emergency contacts are configured for this ward.");
            return;
        }
        Object[][] rows = new Object[contacts.size()][5];
        for (int i = 0; i < contacts.size(); i++) {
            EmergencyContact c = contacts.get(i);
            rows[i] = new Object[]{i + 1, c.serviceName(), c.phoneNumber(), c.category(),
                    c.wardNo() == null ? "National" : "Ward " + c.wardNo()};
        }
        JTable table = table(new String[]{"SN", "Emergency Service", "Contact Number", "Category", "Coverage"}, rows);
        table.setRowHeight(26);
        table.getColumnModel().getColumn(0).setPreferredWidth(42);
        table.getColumnModel().getColumn(1).setPreferredWidth(310);
        table.getColumnModel().getColumn(2).setPreferredWidth(125);
        table.getColumnModel().getColumn(3).setPreferredWidth(160);
        table.getColumnModel().getColumn(4).setPreferredWidth(105);
        table.getColumnModel().getColumn(2).setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                    boolean focus, int row, int column) {
                Component component = super.getTableCellRendererComponent(t, value, selected, focus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                component.setFont(t.getFont().deriveFont(Font.BOLD, 15f));
                return component;
            }
        });
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.add(scroll(table, 865, 390), BorderLayout.CENTER);
        content.add(new JLabel("The old disaster hotline 1149 has been replaced by 1234. Select a service for its source and availability."), BorderLayout.SOUTH);
        while (true) {
            int choice = JOptionPane.showOptionDialog(parent, content, "Emergency Contacts",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null,
                    new Object[]{"Copy number", "View details", "Close"}, "Close");
            if (choice < 0 || choice == 2) return;
            if (table.getSelectedRow() < 0) continue;
            EmergencyContact selected = contacts.get(table.getSelectedRow());
            if (choice == 0) {
                try {
                    Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                            new StringSelection(selected.phoneNumber()), null);
                    info("Phone number copied: " + selected.phoneNumber());
                } catch (IllegalStateException e) { error("Clipboard is busy. Please try again."); }
            } else if (choice == 1) {
                String details = selected.serviceName() + "\nPhone: " + selected.phoneNumber()
                        + "\nCategory: " + selected.category()
                        + "\n\n" + (selected.serviceNote() == null ? "Contact the service for availability." : selected.serviceNote())
                        + "\n\nSource checked: " + selected.verifiedAt().format(DATE_TIME)
                        + "\nSource: " + (selected.sourceUrl() == null ? "Not specified." : selected.sourceUrl());
                JOptionPane.showMessageDialog(parent, detailArea(details), "Emergency Contact Details", JOptionPane.PLAIN_MESSAGE);
            }
        }
    }

    boolean confirmLogout() {
        return JOptionPane.showConfirmDialog(parent, "Log out of Citizen Homepage?", "Log Out",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    static String reference(int id) { return String.format("AR-%03d", id); }
    static String status(String value) {
        if (value == null || value.isBlank()) return "";
        String text = value.toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
