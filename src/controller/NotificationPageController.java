package controller;

import dao.NotificationSource;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import model.NotificationItem;
import org.netbeans.lib.awtextra.AbsoluteConstraints;
import view.NotificationPage;

/** Shows the notifications of the signed-in citizen or volunteer. */
public class NotificationPageController {

    private static final Logger LOGGER
            = Logger.getLogger(NotificationPageController.class.getName());
    private static final String SEARCH_HINT = "Search...";

    private final JFrame window;
    private final NotificationPage view;
    private final NotificationSource source;
    private final JLabel badge = new JLabel();
    private final JPanel rows = new JPanel();
    private List<NotificationItem> items = List.of();
    private String message = "Loading...";
    private String filter = "All";
    private int request;

    /** T is one of the two Notifications screens. */
    public <T extends JFrame & NotificationPage> NotificationPageController(
            T view, String userName, NotificationSource source) {
        this.window = view;
        this.view = view;
        this.source = source;
        styleView(userName);
        addListeners();
        showItems();
    }

    public void open() {
        window.setLocationRelativeTo(null);
        window.setVisible(true);
        window.getRootPane().setFocusable(true);
        window.getRootPane().requestFocusInWindow();
        load();
    }

    /** Closes the window. An answer that is still on its way is ignored. */
    public void close() {
        request++;
        window.dispose();
    }

    private void addListeners() {
        view.getMarkAllButton().addActionListener(e -> change(source::markAllRead));
        view.getFiltersButton().addActionListener(e -> showFilters());
        view.getBellButton().addActionListener(e -> load());
        view.getNotificationsButton().addActionListener(e -> {
            selectMenu();
            load();
        });
        view.getSearchField().getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                showItems();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                showItems();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                showItems();
            }
        });
        view.getSearchField().addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (SEARCH_HINT.equals(view.getSearchField().getText())) {
                    view.getSearchField().setText("");
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (view.getSearchField().getText().isBlank()) {
                    view.getSearchField().setText(SEARCH_HINT);
                }
            }
        });
    }

    // ----- Database work in the background -----

    private interface Change {
        void run() throws SQLException;
    }

    private void load() {
        change(null);
    }

    /** Saves a change, if there is one, and then reads the newest notifications. */
    private void change(Change change) {
        int thisRequest = ++request;

        new SwingWorker<List<NotificationItem>, Void>() {
            @Override
            protected List<NotificationItem> doInBackground() throws SQLException {
                if (change != null) {
                    change.run();
                }
                return source.findAll();
            }

            @Override
            protected void done() {
                try {
                    List<NotificationItem> newest = get();
                    if (thisRequest == request) {
                        items = newest;
                        message = "You have no notifications.";
                        showItems();
                    }
                } catch (InterruptedException | ExecutionException e) {
                    LOGGER.log(Level.SEVERE, "Could not load the notifications.", e);
                    if (thisRequest == request) {
                        items = List.of();
                        message = "Your notifications could not be loaded. "
                                + "Check that MySQL is running, then click Notifications.";
                        showItems();
                    }
                }
            }
        }.execute();
    }

    // ----- List -----

    private void showItems() {
        long unread = items.stream().filter(item -> !item.read()).count();
        badge.setText(unread > 99 ? "99+" : String.valueOf(unread));
        badge.setVisible(unread > 0);
        view.getBellButton().setToolTipText(unread + " unread notifications");
        view.getMarkAllButton().setEnabled(unread > 0);

        rows.removeAll();
        for (NotificationItem item : items) {
            if (matches(item)) {
                rows.add(createRow(item));
            }
        }
        if (rows.getComponentCount() == 0) {
            JLabel label = ScreenStyle.label(items.isEmpty()
                    ? message : "No matching notifications.", Font.PLAIN, 14, ScreenStyle.GREY);
            label.setToolTipText(null);
            label.setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));
            rows.add(label);
        }
        rows.revalidate();
        rows.repaint();
    }

    private boolean matches(NotificationItem item) {
        if ("Unread".equals(filter) && item.read() || "Read".equals(filter) && !item.read()) {
            return false;
        }
        String search = view.getSearchField().getText().trim().toLowerCase(Locale.ROOT);
        if (search.isEmpty() || search.equals(SEARCH_HINT.toLowerCase(Locale.ROOT))) {
            return true;
        }
        String text = item.title() + " " + textOf(item);
        return text.toLowerCase(Locale.ROOT).contains(search);
    }

    private String textOf(NotificationItem item) {
        return item.message() == null ? "" : item.message();
    }

    private JPanel createRow(NotificationItem item) {
        JPanel row = new JPanel(null);
        Dimension size = new Dimension(970, 72);
        row.setPreferredSize(size);
        row.setMinimumSize(size);
        row.setMaximumSize(size);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBackground(item.read() ? Color.WHITE : new Color(0xF3F9F1));
        row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ScreenStyle.CARD_LINE));
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel icon = new JLabel(new ImageIcon(getClass().getResource(iconOf(item.type()))));
        ScreenStyle.pill(icon, item.read() ? new Color(0xEEF1EE) : ScreenStyle.LIGHT_GREEN,
                ScreenStyle.GREEN);
        add(row, icon, 12, 15, 42, 42);
        add(row, ScreenStyle.label(item.title(), item.read() ? Font.PLAIN : Font.BOLD, 14,
                ScreenStyle.TEXT), 70, 13, 700, 22);
        add(row, ScreenStyle.label(DisplayText.shorten(textOf(item), 110), Font.PLAIN, 12,
                ScreenStyle.GREY), 70, 38, 700, 20);
        add(row, ScreenStyle.label(ScreenStyle.timeAgo(item.time()), Font.PLAIN, 12,
                ScreenStyle.GREY), 785, 25, 95, 20);
        if (!item.read()) {
            JLabel status = ScreenStyle.label("New", Font.BOLD, 11, ScreenStyle.GREEN);
            ScreenStyle.pill(status, ScreenStyle.LIGHT_GREEN, ScreenStyle.GREEN);
            add(row, status, 890, 24, 56, 22);
        }

        MouseAdapter click = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showDetails(item);
            }
        };
        row.addMouseListener(click);
        for (Component component : row.getComponents()) {
            // A label with a tooltip does not pass the click to the row.
            component.addMouseListener(click);
        }
        return row;
    }

    private void add(JPanel row, Component component, int x, int y, int width, int height) {
        component.setBounds(x, y, width, height);
        row.add(component);
    }

    private String iconOf(String type) {
        switch (type == null ? "" : type.toUpperCase(Locale.ROOT)) {
            case "REQUEST":
            case "VOLUNTEER":
                return "/images/Aid Requests.png";
            case "SHELTER":
                return "/images/Shelters.png";
            case "WEATHER":
                return "/images/Incident.png";
            default:
                return "/images/notifications.png";
        }
    }

    /** Shows the full text. A notification that was opened counts as read. */
    private void showDetails(NotificationItem item) {
        String text = textOf(item).isBlank() ? item.title() : textOf(item);
        JLabel label = new JLabel(DisplayText.wrapped(text, 360));
        JOptionPane.showMessageDialog(window, label,
                item.title(), JOptionPane.INFORMATION_MESSAGE);
        if (!item.read() && window.isDisplayable()) {
            change(() -> source.markRead(item.id()));
        }
    }

    private void showFilters() {
        JPopupMenu menu = new JPopupMenu();
        ButtonGroup group = new ButtonGroup();
        for (String name : new String[]{"All", "Unread", "Read"}) {
            JRadioButtonMenuItem choice = new JRadioButtonMenuItem(name, name.equals(filter));
            choice.addActionListener(e -> {
                filter = name;
                showItems();
            });
            group.add(choice);
            menu.add(choice);
        }
        menu.show(view.getFiltersButton(), 0, view.getFiltersButton().getHeight() + 2);
    }

    // ----- Look of the screen -----

    private void styleView(String userName) {
        styleSidebar();
        ScreenStyle.card(view.getCardPanel());
        ScreenStyle.field(view.getSearchField());
        ScreenStyle.button(view.getFiltersButton(), Color.WHITE, ScreenStyle.MENU_TEXT,
                ScreenStyle.LINE, new Insets(0, 8, 0, 8));
        ScreenStyle.button(view.getMarkAllButton(), Color.WHITE, ScreenStyle.GREEN,
                ScreenStyle.GREEN_LINE, new Insets(0, 6, 0, 6));
        ScreenStyle.pill(view.getAvatarLabel(), ScreenStyle.LIGHT_GREEN, ScreenStyle.GREEN);
        view.getAvatarLabel().setText(DisplayText.initials(userName));
        ScreenStyle.plainText(view.getUserNameLabel());
        view.getUserNameLabel().setText(userName);
        view.getUserNameLabel().setToolTipText(DisplayText.wrapped(userName, 220));

        badge.setFont(new Font("Segoe UI", Font.BOLD, 10));
        ScreenStyle.pill(badge, new Color(0xEA2E2E), Color.WHITE);
        view.getBellButton().getParent().add(badge, new AbsoluteConstraints(855, 9, 24, 18), 0);

        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        rows.setBackground(Color.WHITE);
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Color.WHITE);
        top.add(rows, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(top, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        ScreenStyle.scrollBar(scroll.getVerticalScrollBar());
        view.getListPanel().add(scroll, new AbsoluteConstraints(0, 0, 988, 550));
    }

    private void styleSidebar() {
        Component[] all = view.getSidebarPanel().getComponents();
        for (Component component : all) {
            if (component instanceof JToggleButton button) {
                ScreenStyle.menuButton(button, button == view.getNotificationsButton());
                button.addActionListener(e -> selectMenu());
            }
        }
        for (Component component : all) {
            // The logo is above the menu and keeps its own colours.
            if (component instanceof JLabel icon && icon.getY() > 104) {
                boolean active = view.getNotificationsButton().getBounds()
                        .contains(icon.getX(), icon.getY());
                icon.setIcon(ScreenStyle.colorIcon(icon.getIcon(),
                        active ? Color.WHITE : ScreenStyle.MENU_TEXT));
            }
        }
        selectMenu();
    }

    private void selectMenu() {
        for (Component component : view.getSidebarPanel().getComponents()) {
            if (component instanceof JToggleButton button) {
                button.setSelected(button == view.getNotificationsButton());
            }
        }
    }
}
