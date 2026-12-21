/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controller;

import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.*;

public class InventoryController {

    private static final String[] CATEGORIES =
            {"Food", "Water", "Shelter", "Medicine", "Equipment", "Clothing", "Other"};

    private final JFrame view;
    private final Runnable onLogout;

    private JComboBox<String> categoryBox;
    private JButton addButton, logoutButton;
    private JTextField itemField, quantityField, minField;

    public InventoryController(JFrame view, Runnable onLogout) {
        this.view = view;
        this.onLogout = onLogout;
    }

    @SuppressWarnings("unchecked")
    public void init() {
        List<Component> all = new ArrayList<>();
        collect(view, all);

        List<JTextField> fields = new ArrayList<>();
        for (Component c : all) {
            if (c instanceof JComboBox && categoryBox == null) {
                categoryBox = (JComboBox<String>) c;
            } else if (c instanceof JTextField && !(c instanceof JPasswordField)) {
                fields.add((JTextField) c);
            } else if (c instanceof JButton) {
                String t = ((JButton) c).getText().trim().toLowerCase();
                if (t.equals("add resources")) addButton = (JButton) c;
                else if (t.equals("log out")) logoutButton = (JButton) c;
            }
        }

        // order text fields top-to-bottom: search, item name, quantity, minimum
        fields.sort(Comparator.comparingInt(f ->
                SwingUtilities.convertPoint(f.getParent(), f.getLocation(), view.getContentPane()).y));
        if (fields.size() >= 4) {
            itemField = fields.get(1);
            quantityField = fields.get(2);
            minField = fields.get(3);
        }

        // Category dropdown
        categoryBox.setEnabled(true);
        categoryBox.setEditable(false);
        categoryBox.removeAllItems();
        categoryBox.addItem("Select category");
        for (String c : CATEGORIES) categoryBox.addItem(c);

        addButton.addActionListener(e -> addResource());
        logoutButton.addActionListener(e -> { view.dispose(); onLogout.run(); });
    }

    private void addResource() {
        String name = itemField.getText().trim();
        String category = categoryBox.getSelectedIndex() <= 0 ? null : (String) categoryBox.getSelectedItem();
        int qty, min;

        if (name.isEmpty() || category == null) {
            error("Please enter an item name and choose a category.");
            return;
        }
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

        String status = qty < min ? "Low Stock" : "In Stock";
        JOptionPane.showMessageDialog(view,
                name + " (" + category + ") added.\nQuantity: " + qty + "  Status: " + status);

        itemField.setText("");
        quantityField.setText("");
        minField.setText("");
        categoryBox.setSelectedIndex(0);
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