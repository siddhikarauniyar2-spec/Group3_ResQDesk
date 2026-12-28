/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controller;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.StatusPillRenderer;

public class AllocationController {

    private static final Color GREEN = new Color(0x2D5F43);
    private static final Color DARK_TEXT = new Color(0x222222);
    private static final Color DARK_ICON = new Color(0x333333);
    private static final Color HINT_GREY = new Color(0x999999);

    private static final String[] MENU_NAMES = {"dashboard", "incident", "aid requests", "inventory",
            "allocation", "shelters", "volunteers", "donations", "reports", "profile & settings"};
    private static final String[] REQUESTS = {"AR-001", "AR-002", "AR-003", "AR-004",
        "AR-005", "AR-006", "AR-007", "AR-008", "AR-009", "AR-010"};
    private static final String[] RESOURCES = {"Rice", "Medical Kits", "Water bottle", "Blankets"};
    private static final String[] AREAS = {
        // Inside Kathmandu Valley: Kathmandu
        "Valley - Baneshwor, Kathmandu", "Valley - Koteshwor, Kathmandu", "Valley - Balaju, Kathmandu",
        "Valley - Kalanki, Kathmandu", "Valley - Chabahil, Kathmandu", "Valley - Boudha, Kathmandu",
        "Valley - Swayambhu, Kathmandu", "Valley - Thamel, Kathmandu", "Valley - Maharajgunj, Kathmandu",
        "Valley - Budhanilkantha, Kathmandu", "Valley - Kirtipur", "Valley - Tokha, Kathmandu",
        // Inside Kathmandu Valley: Lalitpur
        "Valley - Patan, Lalitpur", "Valley - Kupondole, Lalitpur", "Valley - Satdobato, Lalitpur",
        "Valley - Imadol, Lalitpur", "Valley - Godawari, Lalitpur",
        // Inside Kathmandu Valley: Bhaktapur
        "Valley - Bhaktapur Durbar Area", "Valley - Suryabinayak, Bhaktapur",
        "Valley - Thimi, Bhaktapur", "Valley - Changunarayan, Bhaktapur",
        // Outside the valley
        "Outside - Dhading Besi, Dhading", "Outside - Bidur, Nuwakot", "Outside - Chautara, Sindhupalchok",
        "Outside - Dhulikhel, Kavrepalanchok", "Outside - Hetauda, Makwanpur",
        "Outside - Bharatpur, Chitwan", "Outside - Dhunche, Rasuwa"};
    private static final String[] STATUSES = {"Allocated", "Partly Distributed", "Distributed"};

    private final JFrame view;
    private final Runnable onLogout;
    private final Consumer<String> onNavigate;

    private JTable table;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField searchField, allocQty, distQty;
    private JComboBox<String> requestBox, resourceBox, allocationBox, areaBox;
    private JButton filterButton, allocateButton, recordButton, logoutButton;
    private String statusFilter = null;
    private final Map<JTextField, String> hints = new HashMap<>();
    private final Set<JTextField> showingHint = new HashSet<>();

    // left menu
    private final List<JButton> menuButtons = new ArrayList<>();
    private final Map<JButton, JLabel> iconLabels = new HashMap<>();
    private final Map<JLabel, Icon> normalIcons = new HashMap<>();
    private final Map<JLabel, Icon> whiteIcons = new HashMap<>();
    private JPanel highlight;

    public AllocationController(JFrame view, Runnable onLogout, Consumer<String> onNavigate) {
        this.view = view;
        this.onLogout = onLogout;
        this.onNavigate = onNavigate;
    }

    @SuppressWarnings("unchecked")
    public void init() {
        List<Component> all = new ArrayList<>();
        collect(view, all);
        List<JTextField> fields = new ArrayList<>();
        List<JComboBox<String>> combos = new ArrayList<>();

        for (Component c : all) {
            if (c instanceof JTable && table == null) table = (JTable) c;
            else if (c instanceof JComboBox) combos.add((JComboBox<String>) c);
            else if (c instanceof JTextField && !(c instanceof JPasswordField)) fields.add((JTextField) c);
            else if (c instanceof JButton) {
                JButton b = (JButton) c;
                String t = b.getText() == null ? "" : b.getText().trim().toLowerCase();
                if (t.equals("filters")) filterButton = b;
                else if (t.equals("allocate")) allocateButton = b;
                else if (t.equals("record distribution")) recordButton = b;
                else if (t.equals("log out")) logoutButton = b;
                for (String n : MENU_NAMES) if (n.equals(t)) menuButtons.add(b);
            }
        }

        // find the text boxes by their hint text
        List<JTextField> qtyFields = new ArrayList<>();
        for (JTextField f : fields) {
            String t = f.getText() == null ? "" : f.getText().toLowerCase();
            if (t.contains("search")) searchField = f;
            else if (t.contains("quantity")) qtyFields.add(f);
        }
        qtyFields.sort(Comparator.comparingInt(f -> pos(f).x));   // left = allocate, right = distribution
        if (qtyFields.size() >= 2) { allocQty = qtyFields.get(0); distQty = qtyFields.get(1); }
        if (searchField == null && !fields.isEmpty()) {
            fields.sort(Comparator.comparingInt(f -> pos(f).y));
            searchField = fields.get(0);
        }

        combos.sort(Comparator.comparingInt(c -> pos(c).x));
        if (combos.size() >= 4) {
            requestBox = combos.get(0);
            resourceBox = combos.get(1);
            List<JComboBox<String>> right = new ArrayList<>(combos.subList(2, 4));
            right.sort(Comparator.comparingInt(c -> pos(c).y));
            allocationBox = right.get(0);
            areaBox = right.get(1);
        }

        // main actions first, so nothing can block them
        if (filterButton != null) filterButton.addActionListener(e -> showFilterMenu(filterButton));
        if (allocateButton != null) allocateButton.addActionListener(e -> allocate());
        if (recordButton != null) recordButton.addActionListener(e -> recordDistribution());
        if (logoutButton != null) logoutButton.addActionListener(e -> { view.dispose(); onLogout.run(); });

        styleGreen(allocateButton);
        styleGreen(recordButton);
        styleFilter(filterButton);
                // hide any other icon sitting on top of or behind the Filters button
        if (filterButton != null) {
            Rectangle area = new Rectangle(pos(filterButton), filterButton.getSize());
            for (Component c : all) {
                if (c == filterButton) continue;
                boolean hasIcon = (c instanceof JLabel && ((JLabel) c).getIcon() != null)
                        || (c instanceof AbstractButton && ((AbstractButton) c).getIcon() != null);
                if (hasIcon && area.intersects(new Rectangle(pos(c), c.getSize()))) {
                    c.setVisible(false);
                }
            }
        }
        setupCombos();
        setupHints();
        setupSearchHint();
        setupTable();
        try {
            setupMenu("Allocation");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    // ---------- Left menu ----------

    private void setupMenu(String current) {
        if (menuButtons.isEmpty()) return;
        Container parent = menuButtons.get(0).getParent();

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
            b.setCursor(new Cursor(Cursor.HAND_CURSOR));

            for (Component c : b.getParent().getComponents()) {
                if (c instanceof JLabel && ((JLabel) c).getIcon() != null
                        && c.getBounds().intersects(b.getBounds())) {
                    JLabel l = (JLabel) c;
                    iconLabels.put(b, l);
                    Icon orig = l.getIcon();
                    if (isLight(orig)) {
                        normalIcons.put(l, recolor(orig, DARK_ICON));
                        whiteIcons.put(l, orig);
                        l.setIcon(normalIcons.get(l));
                    } else {
                        normalIcons.put(l, orig);
                        whiteIcons.put(l, whiten(orig));
                    }
                    break;
                }
            }
            b.addActionListener(e -> {
                select(b);
                String name = b.getText().trim();
                if (!name.equalsIgnoreCase(current)) {
                    SwingUtilities.invokeLater(() -> onNavigate.accept(name));
                }
            });
        }
        for (JButton b : menuButtons) {
            if (b.getText().trim().equalsIgnoreCase(current)) { select(b); break; }
        }
    }

    private void select(JButton selected) {
        Container p = highlight.getParent();
        p.remove(highlight);
        p.add(highlight, new org.netbeans.lib.awtextra.AbsoluteConstraints(
                selected.getX(), selected.getY(), selected.getWidth(), selected.getHeight()));
        p.setComponentZOrder(highlight, p.getComponentCount() - 1);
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

    private boolean isLight(Icon icon) {
        int w = icon.getIconWidth(), h = icon.getIconHeight();
        if (w <= 0 || h <= 0) return false;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        icon.paintIcon(null, g2, 0, 0);
        g2.dispose();
        double sum = 0; int n = 0;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int p = img.getRGB(x, y);
                if ((p >>> 24) > 128) {
                    sum += (0.299 * ((p >> 16) & 0xFF) + 0.587 * ((p >> 8) & 0xFF) + 0.114 * (p & 0xFF)) / 255.0;
                    n++;
                }
            }
        return n > 0 && (sum / n) > 0.8;
    }

    private Icon recolor(Icon icon, Color color) {
        int w = icon.getIconWidth(), h = icon.getIconHeight();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        icon.paintIcon(null, g2, 0, 0);
        g2.dispose();
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int a = img.getRGB(x, y) >>> 24;
                img.setRGB(x, y, (a << 24) | (color.getRGB() & 0xFFFFFF));
            }
        return new ImageIcon(img);
    }

    private Icon whiten(Icon icon) {
        int w = icon.getIconWidth(), h = icon.getIconHeight();
        if (w <= 0 || h <= 0) return icon;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        icon.paintIcon(null, g2, 0, 0);
        g2.dispose();
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int p = img.getRGB(x, y);
                int a = p >>> 24;
                double lum = (0.299 * ((p >> 16) & 0xFF) + 0.587 * ((p >> 8) & 0xFF) + 0.114 * (p & 0xFF)) / 255.0;
                int na = (int) Math.min(255, a * Math.min(1.0, (1.0 - lum) * 3.0 + 0.4));
                img.setRGB(x, y, (na << 24) | 0xFFFFFF);
            }
        return new ImageIcon(img);
    }

    // ---------- Table ----------

    private void setupTable() {
        if (table == null || !(table.getModel() instanceof DefaultTableModel)) return;
        tableModel = (DefaultTableModel) table.getModel();

        // delete the extra AR-005 and AR-006 rows (and any empty rows)
        for (int i = tableModel.getRowCount() - 1; i >= 0; i--) {
            String id = String.valueOf(tableModel.getValueAt(i, 0)).trim();
            if (id.equals("AR-005") || id.equals("AR-006") || id.isEmpty() || id.equals("null")) {
                tableModel.removeRow(i);
            }
        }

        // hide the scroll bar
        Container sp = table.getParent();
        if (sp instanceof JViewport && sp.getParent() instanceof JScrollPane) {
            JScrollPane scroll = (JScrollPane) sp.getParent();
            scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
            scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        }

        sorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(sorter);
        if (table.getColumnCount() > 4) {
            table.getColumnModel().getColumn(4).setCellRenderer(new StatusPillRenderer()
                    .map("Allocated", StatusPillRenderer.BLUE)
                    .map("Partly Distributed", StatusPillRenderer.YELLOW)
                    .map("Distributed", StatusPillRenderer.GREEN));
        }
        if (searchField != null) {
            searchField.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { applyFilters(); }
                public void removeUpdate(DocumentEvent e) { applyFilters(); }
                public void changedUpdate(DocumentEvent e) { applyFilters(); }
            });
        }
        refreshAllocationBox();
    }

    // ---------- Filters ----------

    private void showFilterMenu(Component anchor) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem all = new JMenuItem("Show all");
        all.addActionListener(e -> { statusFilter = null; applyFilters(); });
        menu.add(all);
        menu.addSeparator();
        for (String s : STATUSES) {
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
        if (statusFilter != null) filters.add(RowFilter.regexFilter("^" + Pattern.quote(statusFilter) + "$", 4));
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
    }

    // keeps the Filters text and icon visible and makes the icon clickable
    private void styleFilter(JButton b) {
        if (b == null) return;
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setFocusPainted(false);
        b.setBackground(Color.WHITE);
        b.setForeground(DARK_TEXT);
        b.setBorder(BorderFactory.createLineBorder(new Color(0xDDDDDD)));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
                        // draw the filter icon directly, no image file needed
        b.setText("Filters");
        b.setIcon(new Icon() {
            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 16; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(DARK_ICON);
                g2.setStroke(new BasicStroke(2f));
                g2.drawLine(x, y + 3, x + 15, y + 3);
                g2.drawLine(x, y + 8, x + 15, y + 8);
                g2.drawLine(x, y + 13, x + 15, y + 13);
                g2.fillOval(x + 9, y + 1, 5, 5);
                g2.fillOval(x + 2, y + 6, 5, 5);
                g2.fillOval(x + 9, y + 11, 5, 5);
                g2.dispose();
            }
        });
        b.setIconTextGap(10);
    }

    // ---------- Allocate / record distribution ----------

    private void allocate() {
    if (tableModel == null) return;
    if (requestBox.getSelectedIndex() <= 0 || resourceBox.getSelectedIndex() <= 0) {
        error("Please choose an aid request and a resource.");
        return;
    }
    int qty = number(value(allocQty));
    if (qty <= 0) { error("Please enter a quantity greater than 0."); return; }

    String id = (String) requestBox.getSelectedItem();
    int row = rowOf(id);
    if (row >= 0) {
        // existing request: add to its Allocated number
        int allocated = number(String.valueOf(tableModel.getValueAt(row, 2))) + qty;
        int distributed = number(String.valueOf(tableModel.getValueAt(row, 3)));
        tableModel.setValueAt(allocated, row, 2);
        tableModel.setValueAt(statusFor(allocated, distributed), row, 4);
    } else {
        String date = new SimpleDateFormat("dd MMM", Locale.ENGLISH).format(new Date());
        tableModel.addRow(new Object[]{id, resourceBox.getSelectedItem(), qty, 0, "Allocated", date});
    }
    requestBox.setSelectedIndex(0);
    resourceBox.setSelectedIndex(0);
    resetField(allocQty);
    refreshAllocationBox();
    table.repaint();
}

    private void recordDistribution() {
    if (tableModel == null) return;
    if (allocationBox.getSelectedIndex() <= 0 || areaBox.getSelectedIndex() <= 0) {
        error("Please choose an allocation and an affected area.");
        return;
    }
    int qty = number(value(distQty));
    if (qty <= 0) { error("Please enter a quantity greater than 0."); return; }

    int row = rowOf((String) allocationBox.getSelectedItem());
    if (row < 0) { error("Allocation not found."); return; }
    int allocated = number(String.valueOf(tableModel.getValueAt(row, 2)));
    int distributed = number(String.valueOf(tableModel.getValueAt(row, 3)));
    if (distributed + qty > allocated) {
        error("Only " + (allocated - distributed) + " units are left to distribute.");
        return;
    }
    distributed += qty;
    tableModel.setValueAt(distributed, row, 3);
    tableModel.setValueAt(statusFor(allocated, distributed), row, 4);
    allocationBox.setSelectedIndex(0);
    areaBox.setSelectedIndex(0);
    resetField(distQty);
    table.repaint();
}
    private String statusFor(int allocated, int distributed) {
    if (distributed >= allocated) return "Distributed";
    if (distributed > 0) return "Partly Distributed";
    return "Allocated";
}

    private int rowOf(String id) {
        for (int i = 0; i < tableModel.getRowCount(); i++)
            if (String.valueOf(tableModel.getValueAt(i, 0)).equals(id)) return i;
        return -1;
    }

    // ---------- Dropdowns, hints, button style ----------

    private void setupCombos() {
        fill(requestBox, "Select request", REQUESTS);
        fill(resourceBox, "Select Resource", RESOURCES);
        fill(areaBox, "Select Area", AREAS);
    }

    private void refreshAllocationBox() {
        if (allocationBox == null || tableModel == null) return;
        allocationBox.removeAllItems();
        allocationBox.addItem("Select allocation");
        for (int i = 0; i < tableModel.getRowCount(); i++)
            allocationBox.addItem(String.valueOf(tableModel.getValueAt(i, 0)));
    }

    private void fill(JComboBox<String> box, String first, String[] items) {
        if (box == null) return;
        box.setEnabled(true);
        box.setEditable(false);
        box.removeAllItems();
        box.addItem(first);
        for (String s : items) box.addItem(s);
    }

    private void setupHints() {
        for (JTextField f : new JTextField[]{allocQty, distQty}) {
            if (f == null) continue;
            final String hint = f.getText();
            if (hint == null || hint.trim().isEmpty()) continue;
            hints.put(f, hint);
            showHint(f);
            f.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override public void focusGained(java.awt.event.FocusEvent e) {
                    if (showingHint.remove(f)) { f.setText(""); f.setForeground(DARK_TEXT); }
                }
                @Override public void focusLost(java.awt.event.FocusEvent e) {
                    if (f.getText().trim().isEmpty()) showHint(f);
                }
            });
            f.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mousePressed(java.awt.event.MouseEvent e) { f.requestFocusInWindow(); }
            });
        }
    }
    private void setupSearchHint() {
        if (searchField == null) return;

        
        if (searchField.getText().startsWith(" ")) {
            searchField.setBorder(BorderFactory.createCompoundBorder(
                    searchField.getBorder(), BorderFactory.createEmptyBorder(0, 24, 0, 0)));
        }
        final String hint = searchField.getText().trim();
        searchField.setText(hint);

        searchField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                if (searchField.getText().equals(hint)) searchField.setText("");
            }
            @Override public void focusLost(java.awt.event.FocusEvent e) {
                if (searchField.getText().trim().isEmpty()) searchField.setText(hint);
            }
        });

        
        view.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowOpened(java.awt.event.WindowEvent e) {
                if (allocateButton != null) allocateButton.requestFocusInWindow();
            }
        });
    }
    private void showHint(JTextField f) {
        f.setText(hints.get(f));
        f.setForeground(HINT_GREY);
        showingHint.add(f);
    }

    private String value(JTextField f) {
        return showingHint.contains(f) ? "" : f.getText().trim();
    }

    private void resetField(JTextField f) {
        if (hints.containsKey(f)) showHint(f); else f.setText("");
    }

    private void styleGreen(JButton b) {
        if (b == null) return;
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBackground(GREEN);
        b.setForeground(Color.WHITE);
        b.setFont(b.getFont().deriveFont(Font.BOLD));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    // ---------- helpers ----------

    private int number(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return -1; }
    }

    private Point pos(Component c) {
        return SwingUtilities.convertPoint(c.getParent(), c.getLocation(), view.getContentPane());
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(view, msg, "Allocation", JOptionPane.ERROR_MESSAGE);
    }

    private static void collect(Container parent, List<Component> out) {
        for (Component c : parent.getComponents()) {
            out.add(c);
            if (c instanceof Container) collect((Container) c, out);
        }
    }
}