/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controller;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import model.Citizen;
import model.CitizenAidRequest;
import view.MyRequest;

public class MyRequestController {

    private static final Color GREEN = new Color(0x2D5F43);
    private static final Color DARK_TEXT = new Color(0x222222);
    private static final Color DARK_ICON = new Color(0x333333);
    private static final Color HINT_GREY = new Color(0x999999);
    private static final String[] MENU_NAMES = {"home", "request aid", "my requests",
            "notifications", "profile & settings"};
    private static final String[] PRIORITIES = {"Urgent", "Normal", "Low"};
    private static final Color LIGHT_GREEN = new Color(212, 220, 210);
    private static final Color GREY_TEXT = new Color(100, 112, 105);
    private static final Font LABEL_FONT = new Font("SansSerif", Font.PLAIN, 12);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd MMM");
    private static final String[] STATUSES = {"PENDING", "APPROVED", "IN_PROGRESS", "COMPLETED"};
    private static final String[] STATUS_NAMES = {"Pending", "Approved", "In Progress", "Completed"};
    private static final int CARD_HEIGHT = 140;
    private static final int CARD_GAP = 20;

    private final JFrame view;
    private final Runnable onLogout;
    private final Consumer<String> onNavigate;

    private JTextField searchField;
    private String searchHint;
    private boolean showingHint = false;
    private JButton filterButton, logoutButton;
    private String priorityFilter = null;

    private final List<JComponent> cards = new ArrayList<>();
    private final List<Integer> slotY = new ArrayList<>();

    private final List<JButton> menuButtons = new ArrayList<>();
    private final Map<JButton, JLabel> iconLabels = new HashMap<>();
    private final Map<JLabel, Icon> normalIcons = new HashMap<>();
    private final Map<JLabel, Icon> whiteIcons = new HashMap<>();
    private JPanel highlight;

    // These are null when My Requests is opened alone with the sample cards.
    private JPanel cardList;
    private JLabel emptyMessage;

    public MyRequestController(JFrame view, Runnable onLogout, Consumer<String> onNavigate) {
        this.view = view;
        this.onLogout = onLogout;
        this.onNavigate = onNavigate;
    }

    // Opened from Citizen Home: shows the real requests of this citizen.
    public MyRequestController(MyRequest view, Citizen citizen, List<CitizenAidRequest> requests,
                               Runnable onLogout, Consumer<String> onNavigate) {
        this(view, onLogout, onNavigate);
        showCitizen(view, citizen);
        showRequests(view.getRequestsPanel(), requests);
        view.addNotificationListener(e -> onNavigate.accept("Notifications"));
    }

    private void showCitizen(MyRequest page, Citizen citizen) {
        String name = citizen.fullName().trim();
        String[] parts = name.split("\\s+");
        String initials = parts[0].substring(0, 1);
        if (parts.length > 1) initials += parts[parts.length - 1].substring(0, 1);

        page.getUserNameLabel().setText(name);
        page.getAvatarLabel().setText(initials.toUpperCase());
        page.getRoleLabel().setText(citizen.demo() ? "Citizen (Demo)" : "Citizen");
        page.getNotificationBadge().setVisible(false);
        page.getNotificationBadgeIcon().setVisible(false);
    }

    private void showRequests(JPanel page, List<CitizenAidRequest> requests) {
        for (Component c : page.getComponents()) {
            if (c instanceof JPanel) page.remove(c);   // the sample cards
        }

        cardList = new JPanel(null);
        cardList.setBackground(LIGHT_GREEN);
        emptyMessage = label("No aid request yet. Use Request Aid to create one.", GREY_TEXT);
        emptyMessage.setBounds(0, 10, 600, 25);
        cardList.add(emptyMessage);

        int y = 0;
        for (CitizenAidRequest request : requests) {
            JPanel card = createCard(request);
            card.setBounds(0, y, 880, CARD_HEIGHT);
            cardList.add(card);
            cards.add(card);
            slotY.add(y);
            y += CARD_HEIGHT + CARD_GAP;
        }

        JScrollPane scroll = new JScrollPane(cardList,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(LIGHT_GREEN);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        page.add(scroll, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 100, 905, 620));
        updateList(requests.size());
    }

    private JPanel createCard(CitizenAidRequest request) {
        JPanel card = new JPanel(null);
        card.setBackground(Color.WHITE);

        JLabel icon = new JLabel(image(iconFor(request.requestType())));
        icon.setBounds(40, 20, 50, 50);
        JLabel circle = new JLabel(image("Circle.png"));
        circle.setBounds(40, 20, 50, 50);
        card.add(icon);
        card.add(circle);

        JLabel title = label(request.requestType() + " . "
                + CitizenHomeDialogs.reference(request.requestId()), DARK_TEXT);
        title.setFont(new Font("SansSerif", Font.BOLD, 15));
        title.setBounds(110, 20, 600, 20);
        card.add(title);

        JLabel details = label("Submitted " + request.submittedAt().format(SHORT_DATE)
                + " . Ward " + request.wardNo() + " . " + request.peopleCount()
                + (request.peopleCount() == 1 ? " person" : " people"), GREY_TEXT);
        details.setBounds(110, 42, 600, 18);
        card.add(details);

        boolean urgent = "URGENT".equals(request.urgency());
        JLabel priority = label(urgent ? "Urgent" : "Normal",
                urgent ? new Color(175, 40, 30) : new Color(150, 95, 5));
        priority.setHorizontalAlignment(SwingConstants.CENTER);
        priority.setBounds(770, 15, 89, 26);
        JLabel pill = new JLabel(image(urgent ? "PinkCylinder.png" : "YellowCylinder.png"));
        pill.setBounds(770, 15, 89, 26);
        card.add(priority);
        card.add(pill);

        int reached = java.util.Arrays.asList(STATUSES).indexOf(request.status());
        for (int i = 0; i < STATUSES.length; i++) {
            JPanel bar = new JPanel();
            bar.setBackground(i <= reached ? GREEN : LIGHT_GREEN);
            bar.setBounds(120 + i * 160, 85, 150, 10);
            card.add(bar);

            JLabel status = label(STATUS_NAMES[i], i <= reached ? GREEN : GREY_TEXT);
            status.setHorizontalAlignment(SwingConstants.CENTER);
            status.setBounds(120 + i * 160, 100, 150, 18);
            card.add(status);
        }
        return card;
    }

    private JLabel label(String text, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(LABEL_FONT);
        label.setForeground(color);
        return label;
    }

    private Icon image(String name) {
        return new ImageIcon(getClass().getResource("/images/" + name));
    }

    private String iconFor(String requestType) {
        String type = requestType.toLowerCase();
        if (type.contains("medic")) return "Medicine.png";
        if (type.contains("shelter")) return "Tent.png";
        if (type.contains("food") || type.contains("water")) return "Drinks.png";
        return "HandLove.png";
    }

    private void updateList(int shown) {
        emptyMessage.setVisible(shown == 0);
        if (!cards.isEmpty()) emptyMessage.setText("No matching requests found.");
        int height = shown == 0 ? 40 : shown * (CARD_HEIGHT + CARD_GAP);
        cardList.setPreferredSize(new Dimension(880, height));
        cardList.revalidate();
        cardList.repaint();
    }

    public void init() {
        List<Component> all = new ArrayList<>();
        collect(view, all);
        List<JLabel> idLabels = new ArrayList<>();

        for (Component c : all) {
            if (c instanceof JTextField && !(c instanceof JPasswordField) && searchField == null) {
                searchField = (JTextField) c;
            } else if (c instanceof JLabel && ((JLabel) c).getText() != null
                    && ((JLabel) c).getText().matches(".*AR-\\d+.*")) {
                idLabels.add((JLabel) c);
            } else if (c instanceof JButton) {
                JButton b = (JButton) c;
                String t = b.getText() == null ? "" : b.getText().trim().toLowerCase();
                if (t.contains("filter")) filterButton = b;
                else if (t.equals("log out")) logoutButton = b;
                for (String n : MENU_NAMES) if (n.equals(t)) menuButtons.add(b);
            }
        }
        
        if (filterButton != null) filterButton.addActionListener(e -> showFilterMenu(filterButton));
        if (logoutButton != null) logoutButton.addActionListener(e -> {
            if (cardList == null) view.dispose();
            onLogout.run();
        });

        styleFilter(filterButton);
        setupSearch();
        if (cardList == null) findCards(idLabels);
        try {
            setupMenu("My Requests");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    
    private void setupSearch() {
        if (searchField == null) return;
        searchHint = searchField.getText();
        if (searchHint == null || searchHint.trim().isEmpty()) searchHint = "Search...";
        showHint();
        searchField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                if (showingHint) { showingHint = false; searchField.setText(""); searchField.setForeground(DARK_TEXT); }
            }
            @Override public void focusLost(java.awt.event.FocusEvent e) {
                if (searchField.getText().trim().isEmpty()) showHint();
            }
        });
        searchField.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e) { searchField.requestFocusInWindow(); }
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilters(); }
            public void removeUpdate(DocumentEvent e) { applyFilters(); }
            public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });
    }

    private void showHint() {
        showingHint = true;
        searchField.setText(searchHint);
        searchField.setForeground(HINT_GREY);
    }

    private String query() {
        return (searchField == null || showingHint) ? "" : searchField.getText().trim().toLowerCase();
    }
    

    private void findCards(List<JLabel> idLabels) {
        if (idLabels.size() < 2) return;
        Container common = idLabels.get(0).getParent();
        while (common != null) {
            boolean ok = true;
            for (JLabel l : idLabels) if (!SwingUtilities.isDescendingFrom(l, common)) { ok = false; break; }
            if (ok) break;
            common = common.getParent();
        }
        if (common == null) return;
        Set<JComponent> found = new LinkedHashSet<>();
        for (JLabel l : idLabels) {
            Component c = l;
            while (c.getParent() != common && c.getParent() != null) c = c.getParent();
            if (c instanceof JComponent && c.getParent() == common) found.add((JComponent) c);
        }
        cards.addAll(found);
        cards.sort(Comparator.comparingInt(Component::getY));
        for (JComponent c : cards) slotY.add(c.getY());
    }

    private void showFilterMenu(Component anchor) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem all = new JMenuItem("Show all");
        all.addActionListener(e -> { priorityFilter = null; applyFilters(); });
        menu.add(all);
        menu.addSeparator();
        for (String p : PRIORITIES) {
            if (cardList != null && p.equals("Low")) continue;   // requests are only Urgent or Normal
            JMenuItem mi = new JMenuItem("Priority: " + p);
            mi.addActionListener(e -> { priorityFilter = p; applyFilters(); });
            menu.add(mi);
        }
        menu.show(anchor, 0, anchor.getHeight());
    }

    private void applyFilters() {
        if (cards.isEmpty()) return;
        String q = query();
        int slot = 0;
        for (JComponent card : cards) {
            String text = textOf(card).toLowerCase();
            boolean match = (q.isEmpty() || text.contains(q))
                    && (priorityFilter == null || text.contains(priorityFilter.toLowerCase()));
            card.setVisible(match);
            if (match) {   
                card.setBounds(card.getX(), slotY.get(slot++), card.getWidth(), card.getHeight());
            }
        }
        Container p = cards.get(0).getParent();
        if (cardList != null) updateList(slot);
        p.repaint();
    }

    private String textOf(Container c) {
        StringBuilder sb = new StringBuilder();
        for (Component k : c.getComponents()) {
            if (k instanceof JLabel && ((JLabel) k).getText() != null) sb.append(((JLabel) k).getText()).append(' ');
            if (k instanceof Container) sb.append(textOf((Container) k));
        }
        return sb.toString();
    }
    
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
        for (Component c : b.getParent().getComponents()) {
            if (c instanceof JLabel && c.getBounds().intersects(b.getBounds())) {
                c.setCursor(new Cursor(Cursor.HAND_CURSOR));
                c.addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override public void mouseClicked(java.awt.event.MouseEvent e) { showFilterMenu(b); }
                });
            }
        }
    }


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
                    SwingUtilities.invokeLater(() -> {
                        onNavigate.accept(name);
                        if (cardList != null) selectPage(current);
                    });
                }
            });
        }
        selectPage(current);
    }

    private void selectPage(String current) {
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

    private static void collect(Container parent, List<Component> out) {
        for (Component c : parent.getComponents()) {
            out.add(c);
            if (c instanceof Container) collect((Container) c, out);
        }
    }
}