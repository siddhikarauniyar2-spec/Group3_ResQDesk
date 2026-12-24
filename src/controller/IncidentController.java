
package controller;

import dao.IncidentDao;
import dao.IncidentDaoImpl;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JTable;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import model.Incident;

public class IncidentController {

    private static final String SEARCH_HINT = "Search...";

    private final view.Incident screen;
    private final IncidentDao incidentDao = new IncidentDaoImpl();

    private final DateTimeFormatter dateFormat =
            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT);

    private List<Incident> incidents = new ArrayList<>();

    private int selectedId = 0;
    private String severityFilter = "All";

    // Constructor
    public IncidentController(view.Incident screen) {

        this.screen = screen;

        screen.addSaveListener(new SaveListener());
        screen.addTableListener(new TableListener());

        screen.addSearchListener(new SearchListener());
        screen.addSearchFocusListener(new SearchFocusListener());
        screen.addSearchDocumentListener(new SearchDocumentListener());

        screen.addFilterListener(new FilterListener());

        screen.getSearchField().setForeground(Color.GRAY);

        loadTable();
    }

    // Open screen
    public void open() {

        screen.setVisible(true);

        screen.getIncidentTable().requestFocusInWindow();
    }

    // Close screen
    public void close() {

        screen.dispose();
    }

    // Load database records into table
    private void loadTable() {

        String keyword = screen.getSearchField()
                .getText().trim();

        if (keyword.equalsIgnoreCase(SEARCH_HINT)) {
            keyword = "";
        }

        incidents = incidentDao.searchIncidents(
                keyword, severityFilter
        );

        DefaultTableModel tableModel =
                new DefaultTableModel(
                        new String[]{
                            "ID",
                            "Incident",
                            "Area",
                            "People",
                            "Severity"
                        }, 0
                ) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (Incident incident : incidents) {

            tableModel.addRow(new Object[]{
                String.format("INC-%03d", incident.getId()),
                incident.getIncidentType(),
                incident.getWard(),
                incident.getAffectedPeople(),
                incident.getSeverity()
            });
        }

        screen.getIncidentTable().setModel(tableModel);

        styleTable();

        // Get the total number of incidents from the database
        int total = incidentDao.getAllIncidents().size();

        screen.getIncidentCountLabel().setText(
                total + (total == 1 ? " incident" : " incidents")
        );
    }

    // Style the incident table
    private void styleTable() {

        JTable table = screen.getIncidentTable();

        table.setRowHeight(40);

        table.setFont(new java.awt.Font(
                "Segoe UI",
                java.awt.Font.PLAIN,
                12
        ));

        table.setBackground(Color.WHITE);
        table.setForeground(new Color(55, 65, 60));

        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);

        table.setGridColor(new Color(235, 239, 236));

        table.setIntercellSpacing(
                new java.awt.Dimension(0, 1)
        );

        table.setFillsViewportHeight(true);

        table.setSelectionBackground(
                new Color(235, 245, 238)
        );

        table.setSelectionForeground(
                new Color(35, 75, 50)
        );

        table.setAutoResizeMode(
                JTable.AUTO_RESIZE_ALL_COLUMNS
        );

        JTableHeader header = table.getTableHeader();

        header.setFont(new java.awt.Font(
                "Segoe UI",
                java.awt.Font.BOLD,
                11
        ));

        header.setBackground(new Color(245, 248, 246));
        header.setForeground(new Color(75, 85, 80));
        header.setOpaque(true);

        header.setPreferredSize(
                new java.awt.Dimension(
                        header.getPreferredSize().width,
                        34
                )
        );

        header.setReorderingAllowed(false);

        table.getColumnModel().getColumn(0)
                .setPreferredWidth(80);

        table.getColumnModel().getColumn(1)
                .setPreferredWidth(120);

        table.getColumnModel().getColumn(2)
                .setPreferredWidth(90);

        table.getColumnModel().getColumn(3)
                .setPreferredWidth(75);

        table.getColumnModel().getColumn(4)
                .setPreferredWidth(95);

        // Severity badge renderer
        table.getColumnModel().getColumn(4)
                .setCellRenderer(new SeverityBadgeRenderer());
    }

    // Enable or disable form fields
    private void setNewIncidentFieldsEnabled(boolean enabled) {

        screen.getTypeBox().setEnabled(enabled);
        screen.getDateField().setEnabled(enabled);
        screen.getWardBox().setEnabled(enabled);

        screen.getFamiliesField().setEnabled(enabled);
        screen.getPeopleField().setEnabled(enabled);
    }

    // Clear form
    private void clearForm() {

        selectedId = 0;

        screen.getTypeBox().setSelectedIndex(0);
        screen.getDateField().setText("");

        screen.getWardBox().setSelectedIndex(0);

        screen.getFamiliesField().setText("");
        screen.getPeopleField().setText("");

        screen.getSeverityBox().setSelectedIndex(0);

        screen.getSaveButton().setText("Save Incident");

        setNewIncidentFieldsEnabled(true);

        screen.getIncidentTable().clearSelection();
    }

    // Display message
    private void showMessage(String message) {

        JOptionPane.showMessageDialog(screen, message);
    }

    // Save a new incident
    private void saveNewIncident() {

        String dateText = screen.getDateField()
                .getText().replace(" ", "");

        String familiesText = screen.getFamiliesField()
                .getText().trim();

        String peopleText = screen.getPeopleField()
                .getText().trim();

        if (screen.getTypeBox().getSelectedIndex() == 0
                || screen.getWardBox().getSelectedIndex() == 0
                || screen.getSeverityBox().getSelectedIndex() == 0
                || dateText.isEmpty()
                || familiesText.isEmpty()
                || peopleText.isEmpty()) {

            showMessage("Please fill in all the fields.");
            return;
        }

        LocalDate date;

        try {

            date = LocalDate.parse(dateText, dateFormat);

        } catch (DateTimeParseException e) {

            showMessage("Enter the date as DD/MM/YYYY.");
            return;
        }

        if (date.isAfter(LocalDate.now())) {

            showMessage("The date cannot be in the future.");
            return;
        }

        int families;
        int people;

        try {

            families = Integer.parseInt(familiesText);
            people = Integer.parseInt(peopleText);

        } catch (NumberFormatException e) {

            showMessage(
                    "Families and people must be whole numbers."
            );

            return;
        }

        if (families < 0 || people < 0) {

            showMessage(
                    "Families and people cannot be negative."
            );

            return;
        }

        Incident incident = new Incident(
                (String) screen.getTypeBox().getSelectedItem(),
                date,
                (String) screen.getWardBox().getSelectedItem(),
                families,
                people,
                (String) screen.getSeverityBox().getSelectedItem()
        );

        if (incidentDao.addIncident(incident)) {

            showMessage("Incident saved.");

            clearForm();

            loadTable();

        } else {

            showMessage("Could not save the incident.");
        }
    }

    // Update selected incident severity
    private void updateSelectedSeverity() {

        if (screen.getSeverityBox().getSelectedIndex() == 0) {

            showMessage("Please select a severity.");
            return;
        }

        String severity = (String)
                screen.getSeverityBox().getSelectedItem();

        if (incidentDao.updateSeverity(selectedId, severity)) {

            showMessage("Severity updated.");

            clearForm();

            loadTable();

        } else {

            showMessage("Could not update the severity.");
        }
    }

    // Save button listener
    private class SaveListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent e) {

            if (selectedId == 0) {

                saveNewIncident();

            } else {

                updateSelectedSeverity();
            }
        }
    }

    // Search button / Enter listener
    private class SearchListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent e) {

            loadTable();
        }
    }

    // Search field focus listener
    private class SearchFocusListener implements FocusListener {

        @Override
        public void focusGained(FocusEvent e) {

            if (screen.getSearchField()
                    .getText().equals(SEARCH_HINT)) {

                screen.getSearchField().setText("");

                screen.getSearchField()
                        .setForeground(Color.BLACK);
            }
        }

        @Override
        public void focusLost(FocusEvent e) {

            if (screen.getSearchField()
                    .getText().trim().isEmpty()) {

                screen.getSearchField()
                        .setForeground(Color.GRAY);

                screen.getSearchField()
                        .setText(SEARCH_HINT);
            }
        }
    }

    // Search automatically while typing
    private class SearchDocumentListener
            implements DocumentListener {

        private void search() {

            loadTable();
        }

        @Override
        public void insertUpdate(DocumentEvent e) {

            search();
        }

        @Override
        public void removeUpdate(DocumentEvent e) {

            search();
        }

        @Override
        public void changedUpdate(DocumentEvent e) {

            search();
        }
    }

    // Filter button listener
    private class FilterListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent e) {

            JPopupMenu menu = new JPopupMenu();

            ButtonGroup group = new ButtonGroup();

            for (String severity : new String[]{
                "All",
                "Low",
                "Medium",
                "High",
                "Critical"
            }) {

                JRadioButtonMenuItem item =
                        new JRadioButtonMenuItem(
                                severity,
                                severity.equals(severityFilter)
                        );

                item.addActionListener(
                        new SeverityListener(severity)
                );

                group.add(item);

                menu.add(item);
            }

            Component button = (Component) e.getSource();

            menu.show(
                    button,
                    0,
                    button.getHeight()
            );
        }
    }

    // Severity filter listener
    private class SeverityListener implements ActionListener {

        private final String severity;

        SeverityListener(String severity) {

            this.severity = severity;
        }

        @Override
        public void actionPerformed(ActionEvent e) {

            severityFilter = severity;

            clearForm();

            loadTable();
        }
    }

    // Table row selection listener
    private class TableListener extends MouseAdapter {

        @Override
        public void mouseReleased(MouseEvent e) {

            int row = screen.getIncidentTable()
                    .getSelectedRow();

            if (row < 0 || row >= incidents.size()) {
                return;
            }

            Incident incident = incidents.get(row);

            if (incident.getId() == selectedId) {

                clearForm();

                return;
            }

            selectedId = incident.getId();

            screen.getTypeBox().setSelectedItem(
                    incident.getIncidentType()
            );

            screen.getDateField().setText(
                    incident.getIncidentDate().format(dateFormat)
            );

            screen.getWardBox().setSelectedItem(
                    incident.getWard()
            );

            screen.getFamiliesField().setText(
                    String.valueOf(incident.getAffectedFamilies())
            );

            screen.getPeopleField().setText(
                    String.valueOf(incident.getAffectedPeople())
            );

            screen.getSeverityBox().setSelectedItem(
                    incident.getSeverity()
            );

            screen.getSaveButton().setText("Update Severity");

            setNewIncidentFieldsEnabled(false);
        }
    }

    // Custom severity badge renderer
    private static class SeverityBadgeRenderer
            extends JLabel
            implements TableCellRenderer {

        public SeverityBadgeRenderer() {

            setHorizontalAlignment(
                    JLabel.CENTER
            );

            setVerticalAlignment(
                    JLabel.CENTER
            );

            setFont(new java.awt.Font(
                    "Segoe UI",
                    java.awt.Font.BOLD,
                    11
            ));

            setOpaque(false);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {

            String severity = value == null
                    ? ""
                    : value.toString();

            setText(severity);

            switch (severity.toLowerCase(
                    java.util.Locale.ROOT)) {

                case "low":

                    setBackground(new Color(222, 243, 226));
                    setForeground(new Color(38, 120, 62));

                    break;

                case "medium":

                    setBackground(new Color(255, 243, 204));
                    setForeground(new Color(155, 115, 25));

                    break;

                case "high":

                    setBackground(new Color(255, 229, 204));
                    setForeground(new Color(190, 105, 30));

                    break;

                case "critical":

                    setBackground(new Color(255, 220, 220));
                    setForeground(new Color(190, 55, 55));

                    break;

                default:

                    setBackground(Color.LIGHT_GRAY);
                    setForeground(Color.DARK_GRAY);
            }

            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            int badgeWidth = getFontMetrics(getFont())
                    .stringWidth(getText()) + 20;

            badgeWidth = Math.min(
                    badgeWidth,
                    Math.max(0, getWidth() - 8)
            );

            int badgeHeight = Math.min(
                    23,
                    Math.max(1, getHeight() - 6)
            );

            int x = (getWidth() - badgeWidth) / 2;

            int y = (getHeight() - badgeHeight) / 2;

            g2.setColor(getBackground());

            g2.fillRoundRect(
                    x,
                    y,
                    badgeWidth,
                    badgeHeight,
                    20,
                    20
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }
}
