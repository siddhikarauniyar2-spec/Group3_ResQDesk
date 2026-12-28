/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controller;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public class InventoryController {

    private static final String[] CATEGORIES =
            {"Food", "Water", "Shelter", "Medicine", "Equipment", "Clothing", "Other"};
    private static final Color GREEN = new Color(0x2D5F43);
    private static final Color DARK_TEXT = new Color(0x222222);
    private static final Color DARK_ICON = new Color(0x333333);
    private static final Color PLACEHOLDER_GREY = new Color(0x999999);

    private final JFrame view;
    private final Runnable onLogout;

    private JComboBox<String> categoryBox;
    private JTextField searchField, itemField, quantityField, minField;
    private JButton addButton, filterButton, logoutButton;
    private JTable table;
    private JLabel countLabel;
    private TableRowSorter<DefaultTableModel> sorter;
    private String categoryFilter = null, statusFilter = null;
    private final Map<JTextField, String> placeholders = new HashMap<>();

    // left menu
    private final List<JButton> menuButtons = new ArrayList<>();
    private final Map<JButton, JLabel> iconLabels = new HashMap<>();
    private final Map<JLabel, Icon> normalIcons = new HashMap<>();
    private final Map<JLabel, Icon> whiteIcons = new HashMap<>();
    private JPanel highlight;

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
            if (c instanceof JComboBox && categoryBox == null) categoryBox = (JComboBox<String>) c;
            else if (c instanceof JTable && table == null) table = (JTable) c;
            else if (c instanceof JTextField && !(c instanceof JPasswordField)) fields.add((JTextField) c);
            else if (c instanceof JLabel && ((JLabel) c).getText() != null
                    && ((JLabel) c).getText().trim().endsWith(" items")) countLabel = (JLabel) c;
            else if (c instanceof JButton) {
                JButton b = (JButton) c;
                String t = b.getText() == null ? "" : b.getText().trim().toLowerCase();
                switch (t) {
                    case "add resources": addButton = b; break;
                    case "filters": filterButton = b; break;
                    case "log out": logoutButton = b; break;
                    case "dashboard": case "incident": case "aid requests": case "inventory":
                    case "allocation": case "shelters": case "volunteers": case "donations":
                    case "reports": case "profile & settings": menuButtons.add(b); break;
                    default: break;
                }
                if (!t.isEmpty()) b.setCursor(new Cursor(Cursor.HAND_CURSOR));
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

        findFilterButton(all);
        attachFilterByPosition(all);
        setupPlaceholders();
        setupAddButton();
        setupCategories();
        setupTable();
        setupMenu();

        if (filterButton != null) filterButton.addActionListener(e -> showFilterMenu());
        if (addButton != null) addButton.addActionListener(e -> addResource());
        if (logoutButton != null) logoutButton.addActionListener(e -> { view.dispose(); onLogout.run(); });
    }

    // ---------- Filters button lookup ----------

    private void findFilterButton(List<Component> all) {
        // 1) any button whose text mentions "filter"
        if (filterButton == null) {
            for (Component c : all) {
                if (c instanceof JButton && ((JButton) c).getText() != null
                        && ((JButton) c).getText().toLowerCase().contains("filter")) {
                    filterButton = (JButton) c;
                    break;
                }
            }
        }
        // 2) otherwise the button closest to the right of the search box
        if (filterButton == null && searchField != null) {
            Point sp = SwingUtilities.convertPoint(searchField.getParent(), searchField.getLocation(), view.getContentPane());
            int best = Integer.MAX_VALUE;
            for (Component c : all) {
                if (!(c instanceof JButton)) continue;
                Point bp = SwingUtilities.convertPoint(c.getParent(), c.getLocation(), view.getContentPane());
                if (Math.abs(bp.y - sp.y) < 60 && bp.x > sp.x + searchField.getWidth() - 5 && bp.x < best) {
                    best = bp.x;
                    filterButton = (JButton) c;
                }
            }
        }
        if (filterButton != null) {
            filterButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
            return;
        }
        // 3) the Filters box is a label: make the label itself clickable
        for (Component c : all) {
            if (c instanceof JLabel && ((JLabel) c).getText() != null
                    && ((JLabel) c).getText().toLowerCase().contains("filter")) {
                final JLabel lab = (JLabel) c;
                lab.setCursor(new Cursor(Cursor.HAND_CURSOR));
                lab.addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override public void mouseClicked(java.awt.event.MouseEvent e) { showFilterMenu(lab); }
                });
                return;
            }
        }
    }
    
        // last resort: make whatever sits right of the search box clickable
    private void attachFilterByPosition(List<Component> all) {
       if (filterButton != null || searchField == null) return;
       Point sp = SwingUtilities.convertPoint(searchField.getParent(), searchField.getLocation(), view.getContentPane());
       Component best = null;
       int bestX = Integer.MAX_VALUE;
       for (Component c : all) {
           if (c == searchField || !(c instanceof JComponent) || c.getWidth() < 40 || c.getWidth() > 250) continue;
           Point p = SwingUtilities.convertPoint(c.getParent(), c.getLocation(), view.getContentPane());
           if (Math.abs(p.y - sp.y) < 60 && p.x > sp.x + searchField.getWidth() - 5 && p.x < bestX) {
               bestX = p.x;
               best = c;
            }
        }
        if (best == null) return;
        final Component target = best;
        target.setCursor(new Cursor(Cursor.HAND_CURSOR));
        target.addMouseListener(new java.awt.event.MouseAdapter() {
          @Override public void mouseClicked(java.awt.event.MouseEvent e) { showFilterMenu(target); }
        });
        // clicks on the icon or text inside the box should work too
        if (target instanceof Container) {
        for (Component child : ((Container) target).getComponents()) {
            child.setCursor(new Cursor(Cursor.HAND_CURSOR));
            child.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) { showFilterMenu(target); }
            });
        }
    }
}

    // ---------- Hint text in the Add Resources form ----------

    private void setupPlaceholders() {
        for (JTextField f : new JTextField[]{itemField, quantityField, minField}) {
            if (f == null) continue;
            final String hint = f.getText();
            if (hint == null || hint.trim().isEmpty()) continue;
            placeholders.put(f, hint);
            f.setForeground(PLACEHOLDER_GREY);
            f.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override public void focusGained(java.awt.event.FocusEvent e) {
                    if (f.getText().equals(hint) && PLACEHOLDER_GREY.equals(f.getForeground())) {
                        f.setText("");
                        f.setForeground(DARK_TEXT);
                    }
                }
                @Override public void focusLost(java.awt.event.FocusEvent e) {
                    if (f.getText().trim().isEmpty()) {
                        f.setText(hint);
                        f.setForeground(PLACEHOLDER_GREY);
                    }
                }
            });
        }
    }

    // what the user really typed (empty if only the hint is showing)
    private String value(JTextField f) {
        String h = placeholders.get(f);
        String t = f.getText().trim();
        return (h != null && t.equals(h) && PLACEHOLDER_GREY.equals(f.getForeground())) ? "" : t;
    }

    private void resetField(JTextField f) {
        String h = placeholders.get(f);
        if (h == null) { f.setText(""); return; }
        f.setText(h);
        f.setForeground(PLACEHOLDER_GREY);
    }

    // makes the green Add Resources button visible
    private void setupAddButton() {
        if (addButton == null) return;
        addButton.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        addButton.setOpaque(true);
        addButton.setContentAreaFilled(true);
        addButton.setBorderPainted(false);
        addButton.setFocusPainted(false);
        addButton.setBackground(GREEN);
        addButton.setForeground(Color.WHITE);
        addButton.setFont(addButton.getFont().deriveFont(Font.BOLD));
    }

    // ---------- Left menu ----------

    private void setupMenu() {
        if (menuButtons.isEmpty()) return;

        Container parent = menuButtons.get(0).getParent();

        // green bar that sits behind the buttons and icons
        highlight = new JPanel();
        highlight.setBackground(GREEN);
        highlight.setVisible(false);
        parent.add(highlight, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 10, 10));
        parent.setComponentZOrder(highlight, parent.getComponentCount() - 1);

        for (JButton b : menuButtons) {
            b.setOpaque(false);
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setFocusPainted(false);

            for (Component c : b.getParent().getComponents()) {
                if (c instanceof JLabel && ((JLabel) c).getIcon() != null
                        && c.getBounds().intersects(b.getBounds())) {
                    JLabel l = (JLabel) c;
                    iconLabels.put(b, l);
                    Icon orig = l.getIcon();
                    if (isLight(orig)) {                              // e.g. your WhiteBox icon
                        normalIcons.put(l, recolor(orig, DARK_ICON)); // dark when not selected
                        whiteIcons.put(l, orig);                      // your own white icon when selected
                        l.setIcon(normalIcons.get(l));
                    } else {                                          // the other, dark icons
                        normalIcons.put(l, orig);
                        whiteIcons.put(l, whiten(orig));
                    }
                    break;
                }
            }
        }

        for (JButton b : menuButtons) {
            b.addActionListener(e -> {
                select(b);
                String name = b.getText().trim();
                if (!name.equalsIgnoreCase("Inventory")) {
                    SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(view, name + " page is coming soon."));
                }
            });
        }

        // Inventory is the current page, so it starts selected
        for (JButton b : menuButtons) {
            if (b.getText().trim().equalsIgnoreCase("Inventory")) { select(b); break; }
        }
    }

    private void select(JButton selected) {
        Container p = highlight.getParent();
        p.remove(highlight);
        p.add(highlight, new org.netbeans.lib.awtextra.AbsoluteConstraints(
                selected.getX(), selected.getY(), selected.getWidth(), selected.getHeight()));
        p.setComponentZOrder(highlight, p.getComponentCount() - 1);   // behind everything
        highlight.setVisible(true);

        for (JButton b : menuButtons) {
            boolean on = (b == selected);
            b.setForeground(on ? Color.WHITE : DARK_TEXT);
            b.setFont(b.getFont().deriveFont(on ? Font.BOLD : Font.PLAIN));
            JLabel l = iconLabels.get(b);
            if (l != null) l.setIcon(on ? whiteIcons.get(l) : normalIcons.get(l));
        }
        p.revalidate();
        p.repaint();
    }

    // true if the visible part of the icon is white or very light
    private boolean isLight(Icon icon) {
        int w = icon.getIconWidth(), h = icon.getIconHeight();
        if (w <= 0 || h <= 0) return false;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        icon.paintIcon(null, g2, 0, 0);
        g2.dispose();
        double sum = 0; int n = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = img.getRGB(x, y);
                if ((p >>> 24) > 128) {
                    sum += (0.299 * ((p >> 16) & 0xFF) + 0.587 * ((p >> 8) & 0xFF) + 0.114 * (p & 0xFF)) / 255.0;
                    n++;
                }
            }
        }
        return n > 0 && (sum / n) > 0.8;
    }

    // same shape as the icon, painted in one solid color
    private Icon recolor(Icon icon, Color color) {
        int w = icon.getIconWidth(), h = icon.getIconHeight();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        icon.paintIcon(null, g2, 0, 0);
        g2.dispose();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = img.getRGB(x, y) >>> 24;
                img.setRGB(x, y, (a << 24) | (color.getRGB() & 0xFFFFFF));
            }
        }
        return new ImageIcon(img);
    }

    // turns a dark icon white, keeping its shape
    private Icon whiten(Icon icon) {
        int w = icon.getIconWidth(), h = icon.getIconHeight();
        if (w <= 0 || h <= 0) return icon;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        icon.paintIcon(null, g2, 0, 0);
        g2.dispose();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = img.getRGB(x, y);
                int a = p >>> 24;
                int r = (p >> 16) & 0xFF, gr = (p >> 8) & 0xFF, bl = p & 0xFF;
                double lum = (0.299 * r + 0.587 * gr + 0.114 * bl) / 255.0;
                int na = (int) Math.min(255, a * Math.min(1.0, (1.0 - lum) * 3.0 + 0.4));
                img.setRGB(x, y, (na << 24) | 0xFFFFFF);
            }
        }
        return new ImageIcon(img);
    }

    // ---------- Category dropdown ----------

    private void setupCategories() {
        if (categoryBox == null) return;
        categoryBox.setEnabled(true);
        categoryBox.setEditable(false);
        categoryBox.removeAllItems();
        categoryBox.addItem("Select category");
        for (String c : CATEGORIES) categoryBox.addItem(c);
    }

    // ---------- Table and search ----------

    private void setupTable() {
        if (table == null || !(table.getModel() instanceof DefaultTableModel)) return;
        sorter = new TableRowSorter<>((DefaultTableModel) table.getModel());
        table.setRowSorter(sorter);
        table.setSelectionBackground(new Color(0xE8F5E0));
        table.setSelectionForeground(DARK_TEXT);
        if (table.getColumnCount() > 4) {
        table.getColumnModel().getColumn(4).setCellRenderer(model.StatusPillRenderer.forStock());
}
        updateCount();
        if (searchField != null) {
            searchField.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { applyFilters(); }
                public void removeUpdate(DocumentEvent e) { applyFilters(); }
                public void changedUpdate(DocumentEvent e) { applyFilters(); }
            });
        }
    }

    // ---------- Filters ----------

    private void showFilterMenu() {
        showFilterMenu(filterButton);
    }

    private void showFilterMenu(Component anchor) {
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
        menu.show(anchor, 0, anchor.getHeight());
    }

    private void applyFilters() {
        if (sorter == null) return;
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

    // ---------- Add resource ----------

    private void addResource() {
        String name = value(itemField);
        boolean noCategory = categoryBox == null || categoryBox.getSelectedIndex() <= 0;
        if (name.isEmpty() || noCategory) {
            error("Please enter an item name and choose a category.");
            return;
        }
        int qty, min;
        try {
            qty = Integer.parseInt(value(quantityField));
            min = Integer.parseInt(value(minField));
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
        if (qty < min) {
            JOptionPane.showMessageDialog(view,
                    name + " is below the minimum stock level.\nQuantity: " + qty + ", Minimum: " + min,
                    "Low Stock Alert", JOptionPane.WARNING_MESSAGE);
        }
        }
        resetField(itemField);
        resetField(quantityField);
        resetField(minField);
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