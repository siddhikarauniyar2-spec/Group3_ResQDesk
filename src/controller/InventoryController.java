/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controller;

import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public class InventoryController {

    private static final String[] CATEGORIES =
            {"Food", "Water", "Shelter", "Medicine", "Equipment", "Clothing", "Other"};

    private final JFrame view;
    private final Runnable onLogout;

    private JComboBox<String> categoryBox;
    private JTextField searchField, itemField, quantityField, minField;
    private JButton addButton, filterButton, logoutButton;
    private JTable table;
    private JLabel countLabel;
    private TableRowSorter<DefaultTableModel> sorter;
    private String categoryFilter = null, statusFilter = null;

    public InventoryController(JFrame view, Runnable onLogout) {
        this.view = view;
        this.onLogout = onLogout;
    }

    @SuppressWarnings("unchecked")
    public void init() {
        List<Component> all = new ArrayList<>();
        collect(view, all);
        List<JTextField> fields = new ArrayList<>();
        List<JButton> menuButtons = new ArrayList<>();

        for (Component c : all) {
            if (c instanceof JComboBox && categoryBox == null) categoryBox = (JComboBox<String>) c;
            else if (c instanceof JTable && table == null) table = (JTable) c;
            else if (c instanceof JTextField && !(c instanceof JPasswordField)) fields.add((JTextField) c);
            else if (c instanceof JLabel && ((JLabel) c).getText() != null
                    && ((JLabel) c).getText().trim().endsWith(" items")) countLabel = (JLabel) c;
            else if (c instanceof JButton) {
                String t = ((JButton) c).getText() == null ? "" : ((JButton) c).getText().trim();
                switch (t.toLowerCase()) {
                    case "add resources": addButton = (JButton) c; break;
                    case "filters": filterButton = (JButton) c; break;
                    case "log out": logoutButton = (JButton) c; break;
                    case "dashboard": case "incident": case "aid requests": case "allocation":
                    case "shelters": case "volunteers": case "donations": case "reports":
                    case "profile & settings": menuButtons.add((JButton) c); break;
                    default: break;
                }
            }
        }

        fields.sort(Comparator.comparingInt(f ->
                SwingUtilities.convertPoint(f.getParent(), f.getLocation(), view.getContentPane()).y));
        if (fields.size() >= 4) {
            searchField = fields.get(0);
            itemField = fields.get(1);
            quantityField = fields.get(2);
            minField = fields.get(3);
        }

        setupCategories();
        setupTable();
        if (filterButton != null) filterButton.addActionListener(e -> showFilterMenu());
        if (addButton != null) addButton.addActionListener(e -> addResource());
        if (logoutButton != null) logoutButton.addActionListener(e -> { view.dispose(); onLogout.run(); });
        for (JButton b : menuButtons) {
            b.addActionListener(e -> JOptionPane.showMessageDialog(view, b.getText().trim() + " page is coming soon."));
        }
        for (AbstractButton b : new AbstractButton[]{filterButton, addButton, logoutButton}) {
            if (b != null) b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        }
    }

    private void setupCategories() {
        if (categoryBox == null) return;
        categoryBox.setEnabled(true);
        categoryBox.setEditable(false);
        categoryBox.removeAllItems();
        categoryBox.addItem("Select category");
        for (String c : CATEGORIES) categoryBox.addItem(c);
    }

    private void setupTable() {
        if (table == null || !(table.getModel() instanceof DefaultTableModel)) return;
        sorter = new TableRowSorter<>((DefaultTableModel) table.getModel());
        table.setRowSorter(sorter);
        updateCount();
        if (searchField != null) {
            searchField.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { applyFilters(); }
                public void removeUpdate(DocumentEvent e) { applyFilters(); }
                public void changedUpdate(DocumentEvent e) { applyFilters(); }
            });
        }
    }

    private void showFilterMenu() {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem all = new JMenuItem("Show all");
        all.addActionListener(e -> { categoryFilter = null; statusFilter = null; applyFilters(); });
        menu.add(all);
        menu.addSeparator();
        for (String c : CATEGORIES) {
            JMenuItem mi = new JMenuItem("Category: " + c);
            mi.addActionListener(e -> { categoryFilter = c; applyFilters(); });
            menu.add(mi);
        }
        menu.addSeparator();
        for (String s : new String[]{"Low Stock", "In Stock"}) {
            JMenuItem mi = new JMenuItem("Status: " + s);
            mi.addActionListener(e -> { statusFilter = s; applyFilters(); });
            menu.add(mi);
        }
        menu.show(filterButton, 0, filterButton.getHeight());
    }

    private void applyFilters() {
        if (sorter == null) {
            JOptionPane.showMessageDialog(view, "The resource list is not a table, so it cannot be filtered.");
            return;
        }
        List<RowFilter<DefaultTableModel, Integer>> filters = new ArrayList<>();
        String q = searchField == null ? "" : searchField.getText().trim();
        if (!q.isEmpty() && !q.equalsIgnoreCase("Search...")) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(q)));
        }
        if (categoryFilter != null) filters.add(RowFilter.regexFilter("^" + Pattern.quote(categoryFilter) + "$", 1));
        if (statusFilter != null) filters.add(RowFilter.regexFilter("^" + Pattern.quote(statusFilter) + "$", 4));
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        updateCount();
    }

    private void addResource() {
        String name = itemField.getText().trim();
        boolean noCategory = categoryBox == null || categoryBox.getSelectedIndex() <= 0;
        if (name.isEmpty() || noCategory) {
            error("Please enter an item name and choose a category.");
            return;
        }
        int qty, min;
        try {
            qty = Integer.parseInt(quantityField.getText().trim());
            min = Integer.parseInt(minField.getText().trim());
        } catch (NumberFormatException ex) {
            error("Quantity and minimum stock level must be whole numbers.");
            return;
        }
        if (qty < 0 || min < 0) {
            error("Numbers cannot be negative.");
            return;
        }

        String category = (String) categoryBox.getSelectedItem();
        String status = qty < min ? "Low Stock" : "In Stock";

        if (table != null && table.getModel() instanceof DefaultTableModel) {
            ((DefaultTableModel) table.getModel()).addRow(new Object[]{name, category, qty, min, status});
            updateCount();
        } else {
            JOptionPane.showMessageDialog(view, name + " (" + category + ") added. Status: " + status);
        }

        itemField.setText("");
        quantityField.setText("");
        minField.setText("");
        categoryBox.setSelectedIndex(0);
    }

    private void updateCount() {
        if (countLabel != null && table != null) countLabel.setText(table.getRowCount() + " items");
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(view, msg, "Add Resources", JOptionPane.ERROR_MESSAGE);
    }

    private static void collect(Container parent, List<Component> out) {
        for (Component c : parent.getComponents()) {
            out.add(c);
            if (c instanceof Container) collect((Container) c, out);
        }
    }
}