package controller;

import dao.NotificationDao;
import model.Notification;
import view.Notifications;

import org.netbeans.lib.awtextra.AbsoluteConstraints;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.LayoutManager2;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.AbstractBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class NotificationController {

    private static final Logger LOGGER =
            Logger.getLogger(NotificationController.class.getName());

    private static final int MAX_VISIBLE_ROWS = 6;
    private static final int EMPTY_LIST_HEIGHT = 110;

    private static final int CARD_HEIGHT = 68;
    private static final int SEPARATOR_HEIGHT = 1;

    private static final int ROW_LEFT_PADDING = 42;
    private static final int ROW_RIGHT_PADDING = 28;
    private static final int ICON_TEXT_GAP = 14;
    private static final int TIME_BADGE_GAP = 22;

    private static final int ICON_SIZE = 22;
    private static final int ICON_PANEL_SIZE = 36;

    private static final int CARD_ARC = 24;
    private static final int BUTTON_ARC = 16;
    private static final int CARD_BOTTOM_INSET = 8;

    private static final String IMAGE_FOLDER = "/images/";

    private static final String SEARCH_PLACEHOLDER = "Search...";

    private static final String REFRESH_FAILED_MESSAGE =
            "Your change was saved, but the notification list "
            + "could not be refreshed.";

    private static final Color WHITE = Color.WHITE;

    private static final Color CARD_LINE_COLOR =
            new Color(210, 220, 212);

    private static final Color TEXT_COLOR =
            new Color(0x21, 0x21, 0x21);

    private static final Color META_COLOR =
            new Color(0x8A, 0x8F, 0x98);

    private static final Color NEW_BACKGROUND =
            new Color(0xE8, 0xF0, 0xFE);

    private static final Color NEW_TEXT =
            new Color(0x25, 0x63, 0xC7);

    private static final Color READ_BACKGROUND =
            new Color(0xF1, 0xF2, 0xF4);

    private static final Color READ_TEXT =
            new Color(0x55, 0x5B, 0x63);

    private enum NotificationFilter {
        ALL, UNREAD, READ
    }

    private interface DatabaseAction {
        boolean run() throws SQLException;
    }

    private static class LoadResult {

        private final List<Notification> notifications;
        private final int unreadCount;
        private final boolean actionSucceeded;

        LoadResult(
                List<Notification> notifications,
                int unreadCount,
                boolean actionSucceeded) {

            this.notifications = notifications;
            this.unreadCount = unreadCount;
            this.actionSucceeded = actionSucceeded;
        }
    }

    /*
     * CUSTOM ROUNDED STATUS PILL
     */

    private static class PillLabel extends JLabel {

        private final Color pillBackground;

        PillLabel(
                String text,
                Color background,
                Color foreground) {

            super(text, SwingConstants.CENTER);

            this.pillBackground = background;

            setFont(new Font("Segoe UI", Font.BOLD, 11));
            setForeground(foreground);
            setOpaque(false);

            setBorder(
                    BorderFactory.createEmptyBorder(4, 10, 4, 10)
            );

            setPreferredSize(new Dimension(52, 24));
            setMinimumSize(new Dimension(52, 24));
            setMaximumSize(new Dimension(52, 24));
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setColor(pillBackground);

            g2.fillRoundRect(
                    0,
                    0,
                    getWidth(),
                    getHeight(),
                    getHeight(),
                    getHeight()
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }

    /*
     * ROUNDED OUTLINE FOR THE MAIN CARD AND HEADER BUTTON
     */

    private static class RoundedBorder extends AbstractBorder {

        private static final long serialVersionUID = 1L;

        private final Color fillColor;
        private final Color lineColor;
        private final int arc;

        RoundedBorder(
                Color fillColor,
                Color lineColor,
                int arc) {

            this.fillColor = fillColor;
            this.lineColor = lineColor;
            this.arc = arc;
        }

        @Override
        public void paintBorder(
                Component component,
                Graphics g,
                int x,
                int y,
                int width,
                int height) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            if (fillColor != null) {

                g2.setColor(fillColor);

                g2.fillRoundRect(
                        x,
                        y,
                        width - 1,
                        height - 1,
                        arc,
                        arc
                );
            }

            g2.setColor(lineColor);

            g2.drawRoundRect(
                    x,
                    y,
                    width - 1,
                    height - 1,
                    arc,
                    arc
            );

            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(
                Component component,
                Insets insets) {

            insets.set(1, 1, 1, 1);

            return insets;
        }
    }

    private final Notifications view;
    private final NotificationDao dao;
    private final int userId;

    private List<Notification> allNotifications =
            new ArrayList<>();

    private int unreadCount = 0;

    private NotificationFilter currentFilter =
            NotificationFilter.ALL;

    // The query that is currently applied to the list. It is always trimmed
    // and lower case, and it is empty while the placeholder is showing.

    private String searchQuery = "";

    private boolean placeholderShowing = false;
    private boolean updatingSearchField = false;

    private boolean initialized = false;
    private boolean busy = false;

    private final Map<String, ImageIcon> normalIcons =
            new HashMap<>();

    private ImageIcon fallbackIcon;

    public NotificationController(
            Notifications view,
            NotificationDao dao,
            int userId) {

        this.view = Objects.requireNonNull(view);
        this.dao = Objects.requireNonNull(dao);

        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be a positive number, but was: " + userId
            );
        }

        this.userId = userId;

        loadIcons();

        this.view.addMarkAllReadListener(new MarkAllReadListener());
        this.view.addFiltersListener(new FiltersListener());

        this.view.addSearchTextListener(new SearchTextListener());
        this.view.addSearchEnterListener(new SearchEnterListener());
        this.view.addSearchIconClickListener(new SearchIconClickListener());
        this.view.addSearchFocusListener(new SearchFocusListener());
    }

    /*
     * BUTTON LISTENERS
     */

    private class MarkAllReadListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            handleMarkAllRead();
        }
    }

    private class FiltersListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            showFilterPopup(event);
        }
    }

    /*
     * SEARCH LISTENERS
     */

    // Live search: runs after every change to the text.

    private class SearchTextListener implements DocumentListener {

        @Override
        public void insertUpdate(DocumentEvent event) {
            applySearch();
        }

        @Override
        public void removeUpdate(DocumentEvent event) {
            applySearch();
        }

        @Override
        public void changedUpdate(DocumentEvent event) {
            applySearch();
        }
    }

    // Enter gives the same result as live search, so it only
    // changes the list if the query has not been applied yet.

    private class SearchEnterListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            applySearch();
        }
    }

    private class SearchIconClickListener extends MouseAdapter {

        @Override
        public void mouseClicked(MouseEvent event) {

            if (!SwingUtilities.isLeftMouseButton(event)) {
                return;
            }

            view.getSearchField().requestFocusInWindow();

            applySearch();
        }
    }

    private class SearchFocusListener extends FocusAdapter {

        @Override
        public void focusGained(FocusEvent event) {
            hideSearchPlaceholder();
        }

        @Override
        public void focusLost(FocusEvent event) {
            restoreSearchPlaceholderIfEmpty();
        }
    }

    /*
     * OPEN AND CLOSE THE SCREEN
     */

    public void open() {

        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::open);
            return;
        }

        initController();

        view.setLocationRelativeTo(null);
        view.setVisible(true);
    }

    public void close() {
        view.dispose();
    }

    /*
     * INITIALIZATION
     */

    public void initController() {

        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::initController);
            return;
        }

        if (initialized) {
            return;
        }

        initialized = true;

        styleMainCard();

        prepareSearchField();

        updateBadge();
        refreshNotifications();
    }

    /*
     * MAIN CARD APPEARANCE
     */

    private void styleMainCard() {

        JPanel mainCard = view.getNotificationCardPanel();

        mainCard.setOpaque(false);

        mainCard.setBorder(
                new RoundedBorder(WHITE, CARD_LINE_COLOR, CARD_ARC)
        );

        JButton markAllButton = view.getMarkAllReadButton();

        markAllButton.setContentAreaFilled(false);
        markAllButton.setFocusPainted(false);

        markAllButton.setBorder(
                new RoundedBorder(
                        null,
                        markAllButton.getForeground(),
                        BUTTON_ARC
                )
        );

        JScrollPane scrollPane = getScrollPane();

        if (scrollPane != null) {

            scrollPane.setOpaque(false);

            // Keeps the rows and scroll bar inside the card outline.

            scrollPane.setBorder(
                    BorderFactory.createEmptyBorder(
                            0,
                            1,
                            CARD_BOTTOM_INSET,
                            1
                    )
            );

            scrollPane.setHorizontalScrollBarPolicy(
                    JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
            );

            scrollPane.getVerticalScrollBar()
                    .setUnitIncrement(20);
        }

        resizeMainCard(EMPTY_LIST_HEIGHT);
    }

    // Updates the existing AbsoluteLayout constraints so the card ends
    // just below its last visible row. X, Y and width stay as designed.

    private void resizeMainCard(int listHeight) {

        JPanel mainCard = view.getNotificationCardPanel();
        JScrollPane scrollPane = getScrollPane();

        if (scrollPane == null) {
            return;
        }

        int scrollHeight = listHeight + CARD_BOTTOM_INSET;
        int cardHeight = scrollPane.getY() + scrollHeight;

        setAbsoluteHeight(scrollPane, scrollHeight);
        setAbsoluteHeight(mainCard, cardHeight);

        mainCard.getParent().revalidate();
        mainCard.getParent().repaint();
    }

    private void setAbsoluteHeight(Component component, int height) {

        LayoutManager2 layout =
                (LayoutManager2) component.getParent().getLayout();

        layout.addLayoutComponent(
                component,
                new AbsoluteConstraints(
                        component.getX(),
                        component.getY(),
                        component.getWidth(),
                        height
                )
        );
    }

    private JScrollPane getScrollPane() {

        return (JScrollPane) SwingUtilities.getAncestorOfClass(
                JScrollPane.class,
                view.getNotificationListPanel()
        );
    }

    /*
     * SEARCH
     */

    // Runs once, before the first load. The form already puts the text
    // "Search..." in the field, so only that exact text is the placeholder.

    private void prepareSearchField() {

        JTextField field = view.getSearchField();

        String text = field.getText();

        boolean hasRealText = !text.trim().isEmpty()
                && !text.equals(SEARCH_PLACEHOLDER);

        if (hasRealText) {

            // The first load draws the list using this query.

            placeholderShowing = false;
            searchQuery = text.trim().toLowerCase(Locale.ROOT);

            field.setForeground(TEXT_COLOR);

        } else if (field.isFocusOwner()) {

            // The user is already in the field, so it starts empty.

            placeholderShowing = true;
            searchQuery = "";

            hideSearchPlaceholder();

        } else {
            showSearchPlaceholder();
        }
    }

    private void restoreSearchPlaceholderIfEmpty() {

        if (!placeholderShowing
                && view.getSearchField().getText().trim().isEmpty()) {

            showSearchPlaceholder();
        }
    }

    private void showSearchPlaceholder() {

        JTextField field = view.getSearchField();

        updatingSearchField = true;

        try {

            field.setText(SEARCH_PLACEHOLDER);
            field.setForeground(META_COLOR);

            placeholderShowing = true;

        } finally {
            updatingSearchField = false;
        }

        applySearch();
    }

    private void hideSearchPlaceholder() {

        if (!placeholderShowing) {
            return;
        }

        JTextField field = view.getSearchField();

        updatingSearchField = true;

        try {

            field.setText("");
            field.setForeground(TEXT_COLOR);

            placeholderShowing = false;

        } finally {
            updatingSearchField = false;
        }
    }

    // The placeholder is never a query. Only redraws the list
    // when the query really changed, and never uses the database.

    private void applySearch() {

        if (updatingSearchField) {
            return;
        }

        String newQuery = placeholderShowing
                ? ""
                : view.getSearchField().getText()
                        .trim().toLowerCase(Locale.ROOT);

        if (newQuery.equals(searchQuery)) {
            return;
        }

        searchQuery = newQuery;

        displayNotifications();
    }

    private boolean matchesSearch(Notification notification) {

        if (searchQuery.isEmpty()) {
            return true;
        }

        String type = valueOrEmpty(notification.getType())
                .toLowerCase(Locale.ROOT);

        return valueOrEmpty(notification.getTitle())
                        .toLowerCase(Locale.ROOT).contains(searchQuery)
                || valueOrEmpty(notification.getMessage())
                        .toLowerCase(Locale.ROOT).contains(searchQuery)
                || type.contains(searchQuery)
                || type.replace('_', ' ').contains(searchQuery);
    }

    /*
     * DATABASE REFRESH
     */

    public void refreshNotifications() {

        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::refreshNotifications);
            return;
        }

        if (busy) {
            return;
        }

        runDatabaseTask(
                null,
                "Could not load notifications. Please try again."
        );
    }

    private void runDatabaseTask(
            DatabaseAction action,
            String errorMessage) {

        busy = true;

        new SwingWorker<LoadResult, Void>() {

            // True once the operation is saved, so a failure after
            // that point can only come from reloading the list.

            private boolean changeSaved = false;

            @Override
            protected LoadResult doInBackground()
                    throws SQLException {

                boolean actionSucceeded =
                        action == null || action.run();

                changeSaved = action != null && actionSucceeded;

                List<Notification> notifications =
                        dao.getNotificationsByUserId(userId);

                if (notifications == null) {
                    notifications = new ArrayList<>();
                } else {
                    notifications =
                            new ArrayList<>(notifications);
                }

                int count = dao.getUnreadCount(userId);

                return new LoadResult(
                        notifications,
                        count,
                        actionSucceeded
                );
            }

            @Override
            protected void done() {

                busy = false;

                try {

                    LoadResult result = get();

                    allNotifications = result.notifications;
                    unreadCount = result.unreadCount;

                    displayNotifications();
                    updateBadge();

                    if (!result.actionSucceeded) {
                        showError(errorMessage);
                    }

                } catch (InterruptedException ex) {

                    Thread.currentThread().interrupt();

                    LOGGER.log(
                            Level.WARNING,
                            "Notification task interrupted.",
                            ex
                    );

                } catch (ExecutionException ex) {

                    String message = changeSaved
                            ? REFRESH_FAILED_MESSAGE
                            : errorMessage;

                    LOGGER.log(
                            Level.SEVERE,
                            message,
                            ex.getCause()
                    );

                    showError(message);
                }
            }

        }.execute();
    }

    /*
     * MARK AS READ
     */

    private void handleMarkAllRead() {

        if (busy) {
            return;
        }

        runDatabaseTask(
                () -> dao.markAllAsRead(userId),
                "Could not mark all notifications as read."
        );
    }

    private void handleCardClicked(Notification notification) {

        if (notification.isRead() || busy) {
            return;
        }

        int notificationId = notification.getId();

        runDatabaseTask(
                () -> dao.markAsRead(notificationId, userId),
                "Could not mark this notification as read."
        );
    }

    /*
     * FILTER POPUP
     */

    private void showFilterPopup(ActionEvent event) {

        JPopupMenu popup = new JPopupMenu();

        ButtonGroup group = new ButtonGroup();

        addFilterOption(
                popup,
                group,
                "All",
                NotificationFilter.ALL
        );

        addFilterOption(
                popup,
                group,
                "Unread",
                NotificationFilter.UNREAD
        );

        addFilterOption(
                popup,
                group,
                "Read",
                NotificationFilter.READ
        );

        if (event.getSource() instanceof Component) {

            Component button = (Component) event.getSource();

            popup.show(button, 0, button.getHeight());

        } else {

            popup.show(view, 0, 0);
        }
    }

    private void addFilterOption(
            JPopupMenu popup,
            ButtonGroup group,
            String text,
            NotificationFilter filter) {

        JRadioButtonMenuItem item =
                new JRadioButtonMenuItem(
                        text,
                        currentFilter == filter
                );

        item.addActionListener(e -> applyFilter(filter));

        group.add(item);
        popup.add(item);
    }

    private void applyFilter(NotificationFilter filter) {

        currentFilter = filter;

        displayNotifications();
    }

    private List<Notification> getFilteredNotifications() {

        List<Notification> filtered = new ArrayList<>();

        for (Notification notification : allNotifications) {

            boolean include;

            switch (currentFilter) {

                case UNREAD:
                    include = !notification.isRead();
                    break;

                case READ:
                    include = notification.isRead();
                    break;

                default:
                    include = true;
                    break;
            }

            if (include && matchesSearch(notification)) {
                filtered.add(notification);
            }
        }

        return filtered;
    }

    /*
     * DISPLAY NOTIFICATIONS
     */

    private void displayNotifications() {

        JPanel listPanel = view.getNotificationListPanel();

        listPanel.removeAll();

        List<Notification> visible =
                getFilteredNotifications();

        JScrollPane scrollPane = getScrollPane();

        int panelWidth = listPanel.getWidth();

        if (scrollPane != null) {

            Insets insets = scrollPane.getInsets();

            panelWidth = scrollPane.getWidth()
                    - insets.left - insets.right;
        }

        int contentHeight = EMPTY_LIST_HEIGHT;
        int visibleHeight = EMPTY_LIST_HEIGHT;

        if (visible.isEmpty()) {

            JLabel emptyLabel = new JLabel(
                    getEmptyMessage(),
                    SwingConstants.CENTER
            );

            emptyLabel.setFont(
                    new Font("Segoe UI", Font.PLAIN, 14)
            );

            emptyLabel.setForeground(META_COLOR);

            listPanel.add(
                    emptyLabel,
                    new AbsoluteConstraints(
                            0,
                            35,
                            panelWidth,
                            40
                    )
            );

        } else {

            int rowHeight = CARD_HEIGHT + SEPARATOR_HEIGHT;

            contentHeight =
                    visible.size() * rowHeight - SEPARATOR_HEIGHT;

            visibleHeight =
                    Math.min(visible.size(), MAX_VISIBLE_ROWS)
                            * rowHeight - SEPARATOR_HEIGHT;

            if (visible.size() > MAX_VISIBLE_ROWS
                    && scrollPane != null) {

                panelWidth -= scrollPane.getVerticalScrollBar()
                        .getPreferredSize().width;
            }

            int y = 0;

            for (int i = 0; i < visible.size(); i++) {

                Notification notification = visible.get(i);

                listPanel.add(
                        createNotificationCard(notification),
                        new AbsoluteConstraints(
                                0,
                                y,
                                panelWidth,
                                CARD_HEIGHT
                        )
                );

                y += CARD_HEIGHT;

                // Divider only between notification rows.

                if (i < visible.size() - 1) {

                    listPanel.add(
                            createSeparator(),
                            new AbsoluteConstraints(
                                    0,
                                    y,
                                    panelWidth,
                                    SEPARATOR_HEIGHT
                            )
                    );

                    y += SEPARATOR_HEIGHT;
                }
            }
        }

        listPanel.setPreferredSize(
                new Dimension(panelWidth, contentHeight)
        );

        listPanel.revalidate();
        listPanel.repaint();

        resizeMainCard(visibleHeight);
    }

    private String getEmptyMessage() {

        if (!searchQuery.isEmpty()) {

            switch (currentFilter) {

                case UNREAD:
                    return "No unread notifications match your search.";

                case READ:
                    return "No read notifications match your search.";

                default:
                    return "No notifications match your search.";
            }
        }

        switch (currentFilter) {

            case UNREAD:
                return "No unread notifications.";

            case READ:
                return "No read notifications.";

            default:
                return "You have no notifications yet.";
        }
    }

    private JPanel createSeparator() {

        JPanel separator = new JPanel();

        separator.setBackground(CARD_LINE_COLOR);

        return separator;
    }

    /*
     * CREATE NOTIFICATION CARD
     */

    private JPanel createNotificationCard(
            Notification notification) {

        boolean unread = !notification.isRead();

        JPanel card = new JPanel(
                new BorderLayout(ICON_TEXT_GAP, 0)
        );

        card.setOpaque(false);

        card.setBorder(
                BorderFactory.createEmptyBorder(
                        8,
                        ROW_LEFT_PADDING,
                        8,
                        ROW_RIGHT_PADDING
                )
        );

        // LEFT ICON

        JLabel iconLabel = new JLabel(
                getIcon(notification.getType())
        );

        iconLabel.setHorizontalAlignment(
                SwingConstants.CENTER
        );

        JPanel iconPanel = createIconBackground(
                notification.getType(),
                iconLabel
        );

        // BorderLayout stretches its WEST child to the full row height,
        // so the circle sits in a holder that keeps it 1:1 and centred.

        JPanel iconHolder = new JPanel();

        iconHolder.setOpaque(false);

        iconHolder.setLayout(
                new BoxLayout(iconHolder, BoxLayout.X_AXIS)
        );

        iconHolder.add(iconPanel);

        card.add(iconHolder, BorderLayout.WEST);

        // TITLE

        JLabel titleLabel = createPlainTextLabel(
                notification.getTitle()
        );

        titleLabel.setFont(
                new Font("Segoe UI", Font.BOLD, 14)
        );

        titleLabel.setForeground(TEXT_COLOR);

        // DESCRIPTION

        JLabel messageLabel = createPlainTextLabel(
                notification.getMessage()
        );

        messageLabel.setFont(
                new Font("Segoe UI", Font.PLAIN, 12)
        );

        messageLabel.setForeground(TEXT_COLOR);

        JPanel textPanel = new JPanel();

        textPanel.setOpaque(false);

        textPanel.setLayout(
                new BoxLayout(
                        textPanel,
                        BoxLayout.Y_AXIS
                )
        );

        textPanel.add(Box.createVerticalGlue());
        textPanel.add(titleLabel);
        textPanel.add(Box.createVerticalStrut(3));
        textPanel.add(messageLabel);
        textPanel.add(Box.createVerticalGlue());

        card.add(textPanel, BorderLayout.CENTER);

        // TIME AND STATUS

        JPanel statusPanel = createStatusPanel(
                notification,
                unread
        );

        card.add(statusPanel, BorderLayout.EAST);

        // Only unread rows can be clicked, because clicking marks them as read.

        if (unread) {

            card.setCursor(
                    Cursor.getPredefinedCursor(
                            Cursor.HAND_CURSOR
                    )
            );

            MouseListener clickListener = new MouseAdapter() {

                @Override
                public void mouseClicked(MouseEvent e) {
                    handleCardClicked(notification);
                }
            };

            addClickListenerToAll(card, clickListener);
        }

        return card;
    }

    /*
     * TIME AND NEW / READ STATUS
     */

    private JPanel createStatusPanel(
            Notification notification,
            boolean unread) {

        JLabel timeLabel = new JLabel(
                getRelativeTime(notification.getCreatedAt())
        );

        timeLabel.setFont(
                new Font("Segoe UI", Font.PLAIN, 11)
        );

        timeLabel.setForeground(META_COLOR);

        PillLabel statusBadge;

        if (unread) {

            statusBadge = new PillLabel(
                    "New",
                    NEW_BACKGROUND,
                    NEW_TEXT
            );

        } else {

            statusBadge = new PillLabel(
                    "Read",
                    READ_BACKGROUND,
                    READ_TEXT
            );
        }

        JPanel statusPanel = new JPanel();

        statusPanel.setOpaque(false);

        statusPanel.setLayout(
                new BoxLayout(statusPanel, BoxLayout.X_AXIS)
        );

        timeLabel.setAlignmentY(Component.CENTER_ALIGNMENT);
        statusBadge.setAlignmentY(Component.CENTER_ALIGNMENT);

        statusPanel.add(timeLabel);
        statusPanel.add(Box.createHorizontalStrut(TIME_BADGE_GAP));
        statusPanel.add(statusBadge);

        return statusPanel;
    }

    /*
     * DYNAMIC RELATIVE TIME
     */

    private String getRelativeTime(LocalDateTime dateTime) {

        if (dateTime == null) {
            return "";
        }

        Duration duration = Duration.between(
                dateTime,
                LocalDateTime.now()
        );

        if (duration.isNegative()) {
            return "Just now";
        }

        long minutes = duration.toMinutes();

        if (minutes < 1) {
            return "Just now";
        }

        if (minutes < 60) {

            return minutes
                    + (minutes == 1
                    ? " min ago"
                    : " mins ago");
        }

        long hours = duration.toHours();

        if (hours < 24) {

            return hours
                    + (hours == 1
                    ? " hour ago"
                    : " hours ago");
        }

        long days = duration.toDays();

        if (days == 1) {
            return "Yesterday";
        }

        if (days < 7) {
            return days + " days ago";
        }

        long weeks = days / 7;

        if (weeks < 5) {

            return weeks
                    + (weeks == 1
                    ? " week ago"
                    : " weeks ago");
        }

        long months = days / 30;

        if (months < 12) {

            return months
                    + (months == 1
                    ? " month ago"
                    : " months ago");
        }

        long years = days / 365;

        return years
                + (years == 1
                ? " year ago"
                : " years ago");
    }

    /*
     * CIRCULAR PASTEL ICON BACKGROUND
     */

    private JPanel createIconBackground(
            String type,
            JLabel iconLabel) {

        Color backgroundColor =
                getIconBackgroundColor(type);

        JPanel iconPanel = new JPanel(
                new BorderLayout()
        ) {

            @Override
            protected void paintComponent(Graphics g) {

                Graphics2D g2 =
                        (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                g2.setColor(backgroundColor);

                g2.fillOval(
                        0,
                        0,
                        getWidth(),
                        getHeight()
                );

                g2.dispose();
            }
        };

        iconPanel.setOpaque(false);

        Dimension size = new Dimension(
                ICON_PANEL_SIZE,
                ICON_PANEL_SIZE
        );

        iconPanel.setPreferredSize(size);
        iconPanel.setMinimumSize(size);
        iconPanel.setMaximumSize(size);

        iconPanel.add(iconLabel, BorderLayout.CENTER);

        return iconPanel;
    }

    private Color getIconBackgroundColor(String type) {

        if (type == null) {
            return new Color(0xF1, 0xF2, 0xF4);
        }

        switch (type) {

            case "REPORT":
                return new Color(0xFE, 0xF3, 0xDC);

            case "DISTRIBUTION":
            case "SHELTER_ALMOST_FULL":
                return new Color(0xE9, 0xF5, 0xEC);

            case "VOLUNTEER":
            case "AID_REQUEST":
                return new Color(0xE8, 0xF0, 0xFE);

            case "LOW_STOCK":
                return new Color(0xFD, 0xEC, 0xEC);

            default:
                return new Color(0xF1, 0xF2, 0xF4);
        }
    }

    /*
     * CLICK LISTENER
     */

    private void addClickListenerToAll(
            Component component,
            MouseListener listener) {

        component.addMouseListener(listener);

        if (component instanceof Container) {

            for (Component child :
                    ((Container) component).getComponents()) {

                addClickListenerToAll(
                        child,
                        listener
                );
            }
        }
    }

    /*
     * UNREAD COUNT BADGE
     */

    private void updateBadge() {

        JLabel countLabel =
                view.getBadgeCountLabel();

        JLabel backgroundLabel =
                view.getBadgeBackgroundLabel();

        boolean hasUnread = unreadCount > 0;

        countLabel.setText(
                unreadCount > 99
                        ? "99+"
                        : String.valueOf(unreadCount)
        );

        countLabel.setVisible(hasUnread);
        backgroundLabel.setVisible(hasUnread);
    }

    /*
     * GET ICON
     */

    private ImageIcon getIcon(String type) {

        ImageIcon icon =
                type == null ? null : normalIcons.get(type);

        return icon != null ? icon : fallbackIcon;
    }

    /*
     * LOAD ICONS
     */

    private void loadIcons() {

        fallbackIcon = createFallbackIcon(META_COLOR);

        loadTypeIcon(
                "REPORT",
                "lsicon_report-outline.png"
        );

        loadTypeIcon(
                "DISTRIBUTION",
                "mdi_check-circle-outline.png"
        );

        loadTypeIcon(
                "VOLUNTEER",
                "mdi_account-group-outline.png"
        );

        loadTypeIcon(
                "SHELTER_ALMOST_FULL",
                "andrsrxn_tent.png"
        );

        loadTypeIcon(
                "AID_REQUEST",
                "material-symbols-light_volunteer-activism-outline-rounded.png"
        );

        loadTypeIcon(
                "LOW_STOCK",
                "mdi_alert-outline.png"
        );
    }

    private void loadTypeIcon(
            String type,
            String fileName) {

        BufferedImage source = readImage(fileName);

        if (source == null) {
            return;
        }

        BufferedImage scaled = scaleImage(source);

        normalIcons.put(
                type,
                new ImageIcon(scaled)
        );
    }

    private BufferedImage readImage(String fileName) {

        URL url = NotificationController.class.getResource(
                IMAGE_FOLDER + fileName
        );

        if (url == null) {

            LOGGER.log(
                    Level.WARNING,
                    "Icon not found: {0}{1}",
                    new Object[]{
                        IMAGE_FOLDER,
                        fileName
                    }
            );

            return null;
        }

        try {

            return ImageIO.read(url);

        } catch (IOException ex) {

            LOGGER.log(
                    Level.WARNING,
                    "Could not read icon: " + fileName,
                    ex
            );

            return null;
        }
    }

    private BufferedImage scaleImage(
            BufferedImage source) {

        double scale = Math.min(
                (double) ICON_SIZE / source.getWidth(),
                (double) ICON_SIZE / source.getHeight()
        );

        int width = Math.max(
                1,
                (int) Math.round(
                        source.getWidth() * scale
                )
        );

        int height = Math.max(
                1,
                (int) Math.round(
                        source.getHeight() * scale
                )
        );

        BufferedImage result = new BufferedImage(
                ICON_SIZE,
                ICON_SIZE,
                BufferedImage.TYPE_INT_ARGB
        );

        Graphics2D g2 = result.createGraphics();

        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );

        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        g2.drawImage(
                source,
                (ICON_SIZE - width) / 2,
                (ICON_SIZE - height) / 2,
                width,
                height,
                null
        );

        g2.dispose();

        return result;
    }

    private ImageIcon createFallbackIcon(Color color) {

        BufferedImage image = new BufferedImage(
                ICON_SIZE,
                ICON_SIZE,
                BufferedImage.TYPE_INT_ARGB
        );

        Graphics2D g2 = image.createGraphics();

        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        g2.setColor(color);

        g2.setStroke(new BasicStroke(2f));

        g2.drawOval(
                3,
                3,
                ICON_SIZE - 7,
                ICON_SIZE - 7
        );

        g2.fillOval(
                ICON_SIZE / 2 - 3,
                ICON_SIZE / 2 - 3,
                6,
                6
        );

        g2.dispose();

        return new ImageIcon(image);
    }

    /*
     * GENERAL HELPERS
     */

    // For text from the database. HTML must be switched off before
    // the text is set, otherwise "<html>..." would be rendered as HTML.

    private JLabel createPlainTextLabel(String text) {

        JLabel label = new JLabel();

        label.putClientProperty("html.disable", Boolean.TRUE);
        label.setText(valueOrEmpty(text));

        return label;
    }

    private String valueOrEmpty(String text) {
        return text == null ? "" : text;
    }

    private void showError(String message) {

        JOptionPane.showMessageDialog(
                view,
                message,
                "Notifications",
                JOptionPane.ERROR_MESSAGE
        );
    }
}