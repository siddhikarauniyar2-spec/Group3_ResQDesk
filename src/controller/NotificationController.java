package controller;

import dao.NotificationDao;
import model.Notification;
import model.NotificationAccount;
import view.Notifications;

import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.formdev.flatlaf.util.HiDPIUtils;

import org.netbeans.lib.awtextra.AbsoluteConstraints;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.sql.SQLException;
import java.text.BreakIterator;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import javax.swing.border.AbstractBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.ButtonUI;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.TextUI;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicLabelUI;
import javax.swing.plaf.basic.BasicPopupMenuUI;
import javax.swing.plaf.basic.BasicRadioButtonMenuItemUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicScrollPaneUI;
import javax.swing.plaf.basic.BasicSeparatorUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.text.JTextComponent;

/**
 * Controls the Notifications screen of one signed-in account.
 *
 * Create the View and this Controller on the Event Dispatch Thread, one new pair for each
 * login. open(), close() and endSession() can be called from any thread. After close(), the
 * same Controller can be opened again during the same login, and then it loads everything
 * again. After endSession() it can never be opened again.
 *
 * Other code must open and close the screen only through these methods. Calling dispose() or
 * setVisible() of the View directly is not supported.
 *
 * The account check only decides what this screen offers. It is not a login. The code that
 * opens the other screens must check the session and the permission itself.
 */
public class NotificationController {

    private static final Logger LOGGER =
            Logger.getLogger(NotificationController.class.getName());

    private static final int MAX_VISIBLE_ROWS = 6;
    private static final int EMPTY_LIST_HEIGHT = 110;

    private static final int CARD_HEIGHT = 78;
    private static final int SEPARATOR_HEIGHT = 1;

    private static final int ROW_LEFT_PADDING = 42;
    private static final int ROW_RIGHT_PADDING = 28;
    private static final int ICON_TEXT_GAP = 14;
    private static final int TIME_BADGE_GAP = 24;
    // With Windows scaling, a text can be a little wider than Swing calculates. The first
    // value keeps its last letter complete, the second one is for dividing it into lines.
    private static final int TEXT_END_ROOM = 2;
    private static final int TEXT_RESERVE = 10;
    private static final int MAX_MESSAGE_LINES = 2;

    private static final int TYPE_ICON_SIZE = 24;
    private static final int TYPE_CIRCLE_SIZE = 40;
    private static final int PILL_WIDTH = 54;
    private static final int PILL_HEIGHT = 26;

    private static final int CARD_ARC = 24;
    private static final int CONTROL_ARC = 16;
    private static final int SCROLL_BAR_WIDTH = 10;

    // The card ends directly below its last row. A list that scrolls ends a little
    // earlier, so that the lines between the rows never cross the rounded corners.
    private static final int CARD_BOTTOM_INSET = 1;
    private static final int SCROLLING_BOTTOM_INSET = 8;

    // Used when the operating system does not tell its double-click time.
    private static final int DEFAULT_DOUBLE_CLICK_MILLIS = 500;
    // In pixels, for a hand that moves a little during a double click.
    private static final int CLICK_TOLERANCE = 5;

    private static final int MAX_SHOWN_COUNT = 99;
    private static final int BADGE_HEIGHT = 16;
    // From the middle of the bell to the middle of the badge, to the right and up.
    private static final int BADGE_OFFSET = 11;
    private static final int BADGE_AVATAR_GAP = 2;

    // For the sidebar, the search field and the Filters button.
    private static final int SMALL_ICON_SIZE = 18;
    private static final int BELL_ICON_SIZE = 22;
    private static final int CONTROL_ICON_INSET = 11;
    private static final int SIDEBAR_TEXT_INSET = 42;

    private static final String FONT_NAME = "Segoe UI";

    private static final String WINDOW_TITLE =
            "ResQDesk - Disaster Relief Resource Management";

    // The values of users.role. Upper and lower case do not matter.
    private static final String COORDINATOR_ROLE = "Coordinator";
    private static final String VOLUNTEER_ROLE = "Volunteer";
    private static final String CITIZEN_ROLE = "Citizen";

    private static final String IMAGE_FOLDER = "/images/";
    private static final String SVG_FOLDER = "/images/svg/";
    private static final String BELL_SVG = "iconamoon_notification.svg";

    // The same logo as in the Design View, with two and three times as many pixels.
    private static final String[] LARGER_LOGOS = {
        "ResQDesk_White_320x294", "ResQDesk_White_480x441"
    };

    private static final String SEARCH_PLACEHOLDER = "Search...";

    private static final String REFRESH_FAILED_MESSAGE =
            "Your change was saved, but the notification list "
            + "could not be refreshed.";

    private static final String MARK_ALL_FAILED_MESSAGE =
            "Could not mark all notifications as read.";

    private static final String MARK_ONE_FAILED_MESSAGE =
            "Could not mark this notification as read.";

    private static final Color WHITE = Color.WHITE;

    private static final Color CARD_LINE_COLOR =
            new Color(210, 220, 212);

    private static final Color TEXT_COLOR =
            new Color(0x21, 0x21, 0x21);

    private static final Color META_COLOR =
            new Color(0x74, 0x7E, 0x78);

    private static final Color NEW_BACKGROUND =
            new Color(0xDB, 0xE8, 0xF7);

    private static final Color NEW_TEXT =
            new Color(0x02, 0x4C, 0x9F);

    private static final Color READ_BACKGROUND =
            new Color(0xEA, 0xEE, 0xE9);

    private static final Color READ_TEXT =
            new Color(0x46, 0x55, 0x4E);

    // The same colors as in the Volunteer screens.

    private static final Color PRIMARY_COLOR = new Color(0x195B40);
    private static final Color LIGHT_GREEN = new Color(0xDEF0D8);
    private static final Color GREEN_LINE = new Color(0x6D9E72);
    private static final Color LINE_COLOR = new Color(0xD1D5DB);
    private static final Color FIELD_COLOR = new Color(0xFAFCF9);
    private static final Color HOVER_COLOR = new Color(0xEDF4EC);
    private static final Color DISABLED_COLOR = new Color(0xEEF1EE);
    private static final Color DISABLED_TEXT_COLOR = new Color(0x7A857E);
    private static final Color SIDEBAR_ICON_COLOR = new Color(0x647069);
    private static final Color DISABLED_ICON_COLOR = new Color(0xA9B2AC);
    private static final Color BADGE_COLOR = new Color(0xEA2E2E);
    private static final Color AVATAR_COLOR = new Color(0xE8F4DE);
    private static final Color AVATAR_LINE_COLOR = new Color(0x5CAE42);
    private static final Color SCROLL_COLOR = new Color(0xC9D2CB);
    private static final Color SCROLL_HOVER_COLOR = new Color(0x9FACA3);

    private enum NotificationFilter {

        ALL("All"), UNREAD("Unread"), READ("Read");

        private final String label;

        NotificationFilter(String label) {
            this.label = label;
        }
    }

    /** ENDED is final: the login of this account is over. */
    private enum ScreenState {
        CLOSED, OPEN, ENDED
    }

    /** What the card shows. Only READY means that the list and the count are confirmed. */
    private enum ContentState {
        LOADING, READY, ACCOUNT_NOT_FOUND, ACCOUNT_UNAVAILABLE, LIST_UNAVAILABLE
    }

    private enum ActionOutcome {
        NOT_RUN, SAVED, NOT_SAVED
    }

    /** Why a destination was not opened. %s is for example "The Dashboard screen". */
    private enum NavigationProblem {

        NOT_CONFIGURED("Integration Required",
                "%s cannot be opened, because the Notifications module\n"
                + "is running without the application navigation service."),

        NOT_CONNECTED("Integration Required",
                "%s is not connected to the Notifications module yet.\n"
                + "Connect its Controller through the application navigation service."),

        PERMISSION_DENIED("Access Denied",
                "%s was not opened, because your account does not have\n"
                + "permission, or the permission could not be confirmed yet."),

        SESSION_EXPIRED("Session Expired",
                "%s was not opened, because your session has ended.\n"
                + "Please log in again."),

        FAILED("Navigation Failed",
                "%s could not be opened because of an unexpected error.\n"
                + "Please try again.");

        private final String title;
        private final String message;

        NavigationProblem(String title, String message) {
            this.title = title;
            this.message = message;
        }
    }

    private interface DatabaseAction {
        boolean run() throws SQLException;
    }

    /** Filled in the background and read on the EDT when the worker has finished. */
    private static class LoadResult {

        /** False when the account could not be read because of a database error. */
        private boolean accountChecked = false;

        /** Null when users.id does not exist. */
        private NotificationAccount account;

        private ActionOutcome actionOutcome = ActionOutcome.NOT_RUN;

        /** Null when the list could not be read. */
        private List<Notification> notifications;
    }

    /** What one button of the designed sidebar stands for with the role of this account. */
    private static class SidebarEntry {

        private final String text;

        /** The same icon in three versions. All of them are kept, so no color gets lost. */
        private final BoxIcon icon;
        private final Icon activeIcon;
        private final Icon disabledIcon;

        /** Null for the entry of this screen itself. */
        private final NotificationNavigation.Destination destination;

        SidebarEntry(
                String text,
                BoxIcon icon,
                NotificationNavigation.Destination destination) {

            this.text = text;
            this.icon = icon;
            this.activeIcon = icon.inColor(WHITE);
            this.disabledIcon = icon.inColor(DISABLED_ICON_COLOR);
            this.destination = destination;
        }
    }

    /*
     * ROUNDED OUTLINE FOR THE MAIN CARD AND THE SEARCH FIELD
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

            paintShape(
                    g,
                    new Rectangle(x, y, width, height),
                    arc,
                    fillColor,
                    lineColor
            );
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

    /** Null while the screen runs without the other modules. */
    private final NotificationNavigation navigation;

    private List<Notification> allNotifications =
            new ArrayList<>();

    private NotificationFilter currentFilter =
            NotificationFilter.ALL;

    // The query that is currently applied to the list. It is always trimmed
    // and lower case, and it is empty while the placeholder is showing.

    private String searchQuery = "";

    private boolean placeholderShowing = false;
    private boolean updatingSearchField = false;

    private boolean initialized = false;

    // Everything below belongs to the life of the screen. It is used on the EDT only.

    private ScreenState screenState = ScreenState.CLOSED;
    private ContentState contentState = ContentState.LOADING;

    /** Goes up with every opening, so that late callbacks can be recognized. */
    private int openingNumber = 0;

    // The last click that started to mark a notification as read. It is kept here and not
    // in the row, because the rows are created again after every change.

    private long lastClickTime = 0;
    /** On the screen, not in the row. Null when this opening had no such click yet. */
    private Point lastClickPoint;

    /**
     * The account as the last finished check confirmed it. Null before the first check, while
     * a check is running, after a failed one, and while the screen is closed. This is the only
     * permission state: without it, no page of a role can be opened.
     */
    private NotificationAccount confirmedAccount;

    /** The worker whose result may be shown, or null. A closed screen has none. */
    private NotificationTask activeTask;

    /** A change that is still being saved. It can belong to an earlier opening. */
    private NotificationTask unfinishedChange;

    /** A refresh that was requested while another worker was running. */
    private boolean refreshPending = false;

    /** Belongs to the current opening. Runs once when the user closes it, or null. */
    private Runnable onReturn;

    private final Map<JToggleButton, JLabel> sidebarIcons =
            new HashMap<>();

    /** The sidebar of the Coordinator, as it was designed. */
    private final Map<JToggleButton, SidebarEntry> designedEntries =
            new HashMap<>();

    /**
     * The entry that the user has clicked, until the other screen is open or the warning is
     * closed. Null means that the entry of this screen itself is the active one.
     */
    private JToggleButton requestedButton;

    /** The pages that only a Volunteer has. */
    private final Map<JToggleButton, SidebarEntry> volunteerEntries =
            new HashMap<>();

    /** The pages that only a Citizen has. */
    private final Map<JToggleButton, SidebarEntry> citizenEntries =
            new HashMap<>();

    /** The entries that the role of this account may use. */
    private final Map<JToggleButton, SidebarEntry> shownEntries =
            new HashMap<>();

    /** Where the profile entry and its line lie in the GUI Builder. */
    private final Map<Component, Rectangle> designedProfileBounds =
            new HashMap<>();

    /** The icons of the notification types. Loaded once and used by all rows. */
    private final Map<String, Icon> typeIcons =
            new HashMap<>();

    /** For a screen without connected navigation, for example in a local test. */
    public NotificationController(
            Notifications view,
            NotificationDao dao,
            int userId) {

        this(view, dao, userId, null);
    }

    /** navigation may be null. Then the sidebar explains that the integration is missing. */
    public NotificationController(
            Notifications view,
            NotificationDao dao,
            int userId,
            NotificationNavigation navigation) {

        this.view = Objects.requireNonNull(view);
        this.dao = Objects.requireNonNull(dao);
        this.navigation = navigation;

        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be a positive number, but was: " + userId
            );
        }

        this.userId = userId;

        loadTypeIcons();

        // The form says EXIT_ON_CLOSE, which would end the whole application.

        this.view.setDefaultCloseOperation(
                WindowConstants.DO_NOTHING_ON_CLOSE
        );
        this.view.addWindowListener(new CloseWindowListener());

        this.view.addMarkAllReadListener(new MarkAllReadListener());
        this.view.addFiltersListener(new FiltersListener());
        this.view.addBellListener(new BellListener());

        this.view.addDashboardListener(new DashboardListener());
        this.view.addIncidentListener(new IncidentListener());
        this.view.addAidRequestListener(new AidRequestListener());
        this.view.addInventoryListener(new InventoryListener());
        this.view.addAllocationListener(new AllocationListener());
        this.view.addSheltersListener(new SheltersListener());
        this.view.addVolunteersListener(new VolunteersListener());
        this.view.addDonationsListener(new DonationsListener());
        this.view.addReportsListener(new ReportsListener());
        this.view.addProfileSettingsListener(new ProfileSettingsListener());
        this.view.addLogOutListener(new LogOutListener());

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
            showFilterPopup();
        }
    }

    // One line of the filter popup. The popup is created at runtime.

    private class FilterOptionListener implements ActionListener {

        private final NotificationFilter filter;

        FilterOptionListener(NotificationFilter filter) {
            this.filter = filter;
        }

        @Override
        public void actionPerformed(ActionEvent event) {
            applyFilter(filter);
        }
    }

    // "Try again" is created at runtime when loading failed.

    private class TryAgainListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            refreshNotifications();
        }
    }

    // The bell stands for this screen, so it never opens a second window.

    private class BellListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            refreshNotifications();
        }
    }

    /*
     * SIDEBAR LISTENERS
     */

    private class DashboardListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            handleSidebarClick(view.getDashboardButton());
        }
    }

    private class IncidentListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            handleSidebarClick(view.getIncidentButton());
        }
    }

    private class AidRequestListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            handleSidebarClick(view.getAidRequestButton());
        }
    }

    private class InventoryListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            handleSidebarClick(view.getInventoryButton());
        }
    }

    private class AllocationListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            handleSidebarClick(view.getAllocationButton());
        }
    }

    private class SheltersListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            handleSidebarClick(view.getSheltersButton());
        }
    }

    private class VolunteersListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            handleSidebarClick(view.getVolunteersButton());
        }
    }

    private class DonationsListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            handleSidebarClick(view.getDonationsButton());
        }
    }

    private class ReportsListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            handleSidebarClick(view.getReportsButton());
        }
    }

    private class ProfileSettingsListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            handleSidebarClick(view.getProfileSettingsButton());
        }
    }

    private class LogOutListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent event) {
            handleSidebarClick(view.getLogOutButton());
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

    /** Opens the screen, or brings it to the front, and loads the notifications again. */
    public void open() {
        open(null);
    }

    /**
     * The same as open(). returnCallback runs once on the EDT when the user closes this
     * opening, for example to show the previous screen. It does not run after endSession().
     *
     * The callback belongs to the screen that really opened Notifications. While it is
     * already open, another request only brings it to the front, and its callback is not used.
     */
    public void open(Runnable returnCallback) {

        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> open(returnCallback));
            return;
        }

        if (screenState == ScreenState.ENDED) {
            LOGGER.warning("The session has ended, so Notifications was not opened.");
            return;
        }

        closeIfDisposed();

        // The callback of the disposed opening has just run. It can have ended the session.

        if (screenState == ScreenState.ENDED) {
            return;
        }

        if (screenState == ScreenState.OPEN) {
            view.setExtendedState(view.getExtendedState() & ~Frame.ICONIFIED);
            view.toFront();
            refreshNotifications();
            return;
        }

        screenState = ScreenState.OPEN;
        openingNumber++;
        onReturn = returnCallback;
        lastClickPoint = null;

        initController();

        // Nothing from the design or from an earlier opening may be visible.

        showAccount(null);
        showContent(ContentState.LOADING, new ArrayList<>());

        view.setLocationRelativeTo(null);
        view.setVisible(true);

        // Otherwise the first sidebar button would look chosen.

        view.getRootPane().setFocusable(true);
        view.getRootPane().requestFocusInWindow();

        refreshNotifications();
    }

    /** Closes the screen and returns to the previous one. The window button does the same. */
    public void close() {

        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::close);
            return;
        }

        closeScreen(true);
    }

    /**
     * For logout and for a change of the signed-in account. Closes the screen without
     * returning to the previous one. This Controller can never be opened again.
     */
    public void endSession() {

        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::endSession);
            return;
        }

        closeScreen(false);
        screenState = ScreenState.ENDED;
    }

    private void closeScreen(boolean returnToPrevious) {

        if (screenState != ScreenState.OPEN) {
            return;
        }

        screenState = ScreenState.CLOSED;
        refreshPending = false;
        confirmedAccount = null;

        // Only a load may be cancelled. A change that the user asked for is
        // finished in the background, but its result is no longer shown.

        NotificationTask task = activeTask;
        activeTask = null;

        if (task != null && task.action == null) {
            task.cancel(false);
        }

        Runnable callback = onReturn;
        onReturn = null;

        allNotifications = new ArrayList<>();

        MenuSelectionManager.defaultManager().clearSelectedPath();

        // Also closes a message that belongs to this window.

        view.dispose();

        // Last, so that a failing callback cannot leave a half closed screen.

        if (returnToPrevious && callback != null) {

            try {
                callback.run();
            } catch (RuntimeException ex) {
                LOGGER.log(Level.SEVERE, "The return callback failed.", ex);
            }
        }
    }

    /**
     * Only a safety net. Other code should not dispose the window. If it happens, the opening
     * ends here, because the window event that reports it can come too late.
     */
    private void closeIfDisposed() {

        if (screenState == ScreenState.OPEN && !view.isDisplayable()) {
            closeScreen(true);
        }
    }

    private class CloseWindowListener extends WindowAdapter {

        @Override
        public void windowClosing(WindowEvent event) {
            close();
        }

        // The event comes late. If the window is already open again, nothing happens.

        @Override
        public void windowClosed(WindowEvent event) {
            closeIfDisposed();
        }
    }

    /*
     * INITIALIZATION
     */

    // Runs once for each Controller, before the window is shown for the first time.

    private void initController() {

        if (initialized) {
            return;
        }

        initialized = true;

        view.setTitle(WINDOW_TITLE);

        styleFonts(view.getContentPane());
        styleLogo();
        styleMainCard();
        styleTopBar();
        styleSidebar();

        prepareSearchField();
    }

    /*
     * FONTS AND LOGO
     */

    /** The texts of the GUI Builder keep their style and size. All get the same font. */
    private void styleFonts(Container container) {

        for (Component component : container.getComponents()) {

            Font font = component.getFont();

            component.setFont(createFont(font.getStyle(), font.getSize()));

            if (component instanceof Container) {
                styleFonts((Container) component);
            }
        }
    }

    /**
     * On Windows, Java draws letters only in whole pixel sizes, but it keeps the exact
     * distance between them. With 125 percent scaling, size 11 is 13.75 pixels: the letters
     * would be drawn with 13 and stand too far apart. The nearest whole size prevents that.
     * Without scaling, nothing changes.
     */
    private Font createFont(int style, int size) {

        Font font = new Font(FONT_NAME, style, size);

        double scale = view.getGraphicsConfiguration()
                .getDefaultTransform().getScaleY();

        long pixels = Math.round(size * scale);

        // A very small addition, because Java cuts off the decimals.

        return pixels == size * scale
                ? font
                : font.deriveFont((float) ((pixels + 0.01) / scale));
    }

    // The Design View has only the smallest picture. It stays in use when a larger one
    // is missing.

    private void styleLogo() {

        JLabel logo = view.getLogoLabel();

        if (!(logo.getIcon() instanceof ImageIcon)) {
            return;
        }

        ImageIcon designed = (ImageIcon) logo.getIcon();

        List<Image> pictures = new ArrayList<>();
        pictures.add(designed.getImage());

        for (String name : LARGER_LOGOS) {

            ImageIcon larger = loadPng(name + ".png");

            if (larger == null) {
                larger = loadPng(name + " fin.png"); // Like the name of the small one.
            }

            if (isUsable(larger)) {
                pictures.add(larger.getImage());
            } else {
                LOGGER.log(Level.WARNING, "Logo missing or damaged: {0}{1}.png",
                        new Object[]{IMAGE_FOLDER, name});
            }
        }

        logo.setHorizontalAlignment(SwingConstants.CENTER);

        logo.setIcon(new LogoIcon(
                new BaseMultiResolutionImage(pictures.toArray(new Image[0])),
                designed.getIconWidth(),
                designed.getIconHeight()
        ));
    }

    /*
     * TOP BAR AND PROFILE
     */

    private void styleTopBar() {

        JPanel topBar = view.getTopBarPanel();

        JTextField searchField = view.getSearchField();
        changeUI(searchField, new RoundedFieldUI());
        searchField.setOpaque(false);
        searchField.setBackground(FIELD_COLOR);
        searchField.setBorder(
                BorderFactory.createCompoundBorder(
                        new RoundedBorder(null, LINE_COLOR, CONTROL_ARC),
                        BorderFactory.createEmptyBorder(5, 35, 5, 9)
                )
        );
        styleControlIcon(view.getSearchIcon(), "searchicon.svg", searchField);

        JButton filtersButton = view.getFiltersButton();
        styleButton(filtersButton, WHITE, LINE_COLOR);
        filtersButton.setBorder(
                BorderFactory.createEmptyBorder(0, 32, 0, 6)
        );
        styleControlIcon(view.getFiltersIcon(), "filters.svg", filtersButton);

        // The bell lies in the middle of its button, which keeps its place and size.

        JButton bell = view.getBellButton();
        bell.setText("");
        styleButton(bell, WHITE, null);

        JLabel bellIcon = view.getBellIcon();
        bellIcon.setIcon(createIcon(BELL_SVG, bellIcon.getIcon(), BELL_ICON_SIZE));
        bellIcon.setHorizontalAlignment(SwingConstants.CENTER);
        place(
                topBar,
                bellIcon,
                bell.getX() + (bell.getWidth() - BELL_ICON_SIZE) / 2,
                bell.getY() + (bell.getHeight() - BELL_ICON_SIZE) / 2,
                BELL_ICON_SIZE,
                BELL_ICON_SIZE
        );

        // The pictures of the two circles are only for the Design View. Here, the
        // labels with the text paint their own circle, which is sharp in every size.

        JLabel circle = view.getAvatarBackgroundLabel();
        circle.setVisible(false);
        view.getBadgeBackgroundLabel().setVisible(false);

        view.getBadgeCountLabel().setUI(new RoundedLabelUI(null));

        JLabel avatar = view.getAvatarLabel();
        avatar.setUI(new RoundedLabelUI(AVATAR_LINE_COLOR));
        avatar.setBackground(AVATAR_COLOR);
        place(topBar, avatar, circle.getX(), circle.getY(),
                circle.getWidth(), circle.getHeight());

        disableHtml(avatar);
        disableHtml(view.getUserNameLabel());
        disableHtml(view.getUserRoleLabel());
    }

    /** Puts an icon into the left end of a control, in the middle of its height. */
    private void styleControlIcon(
            JLabel iconLabel,
            String svgFile,
            JComponent control) {

        iconLabel.setIcon(
                createIcon(svgFile, iconLabel.getIcon(), SMALL_ICON_SIZE)
        );
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);

        place(
                view.getTopBarPanel(),
                iconLabel,
                control.getX() + CONTROL_ICON_INSET,
                control.getY() + (control.getHeight() - SMALL_ICON_SIZE) / 2,
                SMALL_ICON_SIZE,
                SMALL_ICON_SIZE
        );
    }

    /** account is null while it is unknown. Then no name of another person is visible. */
    private void showAccount(NotificationAccount account) {

        String name = "";
        String role = "";
        String initials = "";

        if (account != null) {

            name = valueOrEmpty(account.getName()).trim();
            role = valueOrEmpty(account.getRole()).trim();
            initials = getInitials(name);

            name = name.isEmpty() ? "Name not available" : name;
        }

        view.getAvatarLabel().setText(initials);
        view.getUserNameLabel().setText(name);
        view.getUserRoleLabel().setText(
                account != null && role.isEmpty() ? "Role not available" : role
        );

        showSidebar(account == null ? null : role);
    }

    /** The first letters of the first and the last word. "?" when there is no name. */
    private String getInitials(String name) {

        String trimmed = valueOrEmpty(name).trim();

        if (trimmed.isEmpty()) {
            return "?";
        }

        String[] words = trimmed.split("\\s+");

        String initials = getFirstCharacter(words[0]);

        if (words.length > 1) {
            initials += getFirstCharacter(words[words.length - 1]);
        }

        return initials.toUpperCase(Locale.ROOT);
    }

    // One character can be longer than one char in Java.

    private String getFirstCharacter(String word) {
        return new String(Character.toChars(word.codePointAt(0)));
    }

    /*
     * SIDEBAR AND NAVIGATION
     */

    private void styleSidebar() {

        JPanel sidebar = view.getSideBarPanel();

        styleSeparators(sidebar);

        for (Component component : sidebar.getComponents()) {

            if (component instanceof JLabel) {

                rememberSidebarIcon((JLabel) component);
            }
        }

        designEntry(view.getDashboardButton(), "dashboard.svg",
                NotificationNavigation.Destination.DASHBOARD);
        designEntry(view.getIncidentButton(), "incident.svg",
                NotificationNavigation.Destination.INCIDENT);
        designEntry(view.getAidRequestButton(), "aid-request.svg",
                NotificationNavigation.Destination.AID_REQUEST);
        designEntry(view.getInventoryButton(), "inventory.svg",
                NotificationNavigation.Destination.INVENTORY);
        designEntry(view.getAllocationButton(), "allocation.svg",
                NotificationNavigation.Destination.ALLOCATION);
        designEntry(view.getSheltersButton(), "shelter.svg",
                NotificationNavigation.Destination.SHELTERS);
        designEntry(view.getVolunteersButton(), "volunteer.svg",
                NotificationNavigation.Destination.VOLUNTEERS);
        designEntry(view.getDonationsButton(), "donation.svg",
                NotificationNavigation.Destination.DONATIONS);
        designEntry(view.getReportsButton(), "reports.svg",
                NotificationNavigation.Destination.REPORTS);
        designEntry(view.getProfileSettingsButton(), "profilensettings.svg",
                NotificationNavigation.Destination.PROFILE_SETTINGS);
        designEntry(view.getLogOutButton(), "logout.svg",
                NotificationNavigation.Destination.LOG_OUT);

        // The two PNG files belong to the Volunteer branch and exist after the merge.
        // Figma shows Home as a white icon. In the normal color it is always visible.

        BoxIcon homeIcon =
                createIcon("home.svg", loadPng("Home.png"), SMALL_ICON_SIZE)
                        .inColor(SIDEBAR_ICON_COLOR);
        BoxIcon bellIcon =
                createIcon(BELL_SVG, view.getBellIcon().getIcon(), SMALL_ICON_SIZE);

        volunteerEntries.put(view.getDashboardButton(), new SidebarEntry(
                "Home", homeIcon, NotificationNavigation.Destination.HOME));

        volunteerEntries.put(view.getIncidentButton(), new SidebarEntry(
                "Skills & Availability",
                createIcon("skills-availability.svg",
                        loadPng("skills n 24 24.png"), SMALL_ICON_SIZE),
                NotificationNavigation.Destination.SKILLS_AVAILABILITY));

        volunteerEntries.put(view.getAidRequestButton(), new SidebarEntry(
                "Notifications", bellIcon, null));

        citizenEntries.put(view.getDashboardButton(), new SidebarEntry(
                "Home", homeIcon, NotificationNavigation.Destination.HOME));

        // The same icon as Aid Request of the Coordinator, also when it is the PNG.

        citizenEntries.put(view.getIncidentButton(), new SidebarEntry(
                "Request Aid",
                designedEntries.get(view.getAidRequestButton()).icon,
                NotificationNavigation.Destination.AID_REQUEST));

        citizenEntries.put(view.getAidRequestButton(), new SidebarEntry(
                "My Request",
                createIcon("keyline-icons_list-todo.svg",
                        loadPng("keyline-icons_list-todo.png"), SMALL_ICON_SIZE),
                NotificationNavigation.Destination.MY_REQUEST));

        citizenEntries.put(view.getInventoryButton(), new SidebarEntry(
                "Notifications", bellIcon, null));

        rememberProfileBounds(view.getProfileSeparator());
        rememberProfileBounds(view.getProfileSettingsButton());
        rememberProfileBounds(sidebarIcons.get(view.getProfileSettingsButton()));
    }

    private void rememberProfileBounds(Component component) {

        if (component != null) {
            designedProfileBounds.put(component, component.getBounds());
        }
    }

    private void styleSeparators(JPanel panel) {

        for (Component component : panel.getComponents()) {

            if (component instanceof JSeparator) {

                styleSeparator((JSeparator) component);
            }
        }
    }

    private void styleSeparator(JSeparator separator) {
        separator.setUI(new LineUI());
        separator.setForeground(CARD_LINE_COLOR);
    }

    /** Finds the button that a designed icon lies on. */
    private void rememberSidebarIcon(JLabel iconLabel) {

        for (Component component : view.getSideBarPanel().getComponents()) {

            if (component instanceof JToggleButton
                    && component.getBounds().contains(iconLabel.getBounds())) {

                iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
                sidebarIcons.put((JToggleButton) component, iconLabel);
            }
        }
    }

    private void designEntry(
            JToggleButton button,
            String svgFile,
            NotificationNavigation.Destination destination) {

        JLabel iconLabel = sidebarIcons.get(button);

        designedEntries.put(
                button,
                new SidebarEntry(
                        button.getText(),
                        createIcon(
                                svgFile,
                                iconLabel == null ? null : iconLabel.getIcon(),
                                SMALL_ICON_SIZE
                        ),
                        destination
                )
        );
    }

    /**
     * Shows only the destinations of the role. role is null while the account is unknown.
     * The designed sidebar belongs to the Coordinator. For a Volunteer, its first three
     * buttons get the text and icon of the Volunteer pages, for a Citizen its first four
     * those of the Citizen pages. The others are hidden.
     */
    private void showSidebar(String role) {

        shownEntries.clear();

        // The button that the last page of this role lies on.

        JToggleButton lastButton = view.getReportsButton();

        if (COORDINATOR_ROLE.equalsIgnoreCase(role)) {

            shownEntries.putAll(designedEntries);

        } else if (VOLUNTEER_ROLE.equalsIgnoreCase(role)) {

            shownEntries.putAll(volunteerEntries);
            lastButton = view.getAidRequestButton();

        } else if (CITIZEN_ROLE.equalsIgnoreCase(role)) {

            shownEntries.putAll(citizenEntries);
            lastButton = view.getInventoryButton();
        }

        // Every known account has a profile. Logging out is always possible.

        if (role != null) {
            showDesignedEntry(view.getProfileSettingsButton());
        }

        showDesignedEntry(view.getLogOutButton());

        for (Map.Entry<JToggleButton, SidebarEntry> designed
                : designedEntries.entrySet()) {

            JToggleButton button = designed.getKey();

            showSidebarButton(button, shownEntries.get(button));
        }

        showActiveEntry();

        // The designed list ends at Reports. When the list of a role ends earlier, the
        // profile entry, its icon and its line move up by exactly this distance.

        int distance = view.getReportsButton().getY() - lastButton.getY();

        for (Map.Entry<Component, Rectangle> designed
                : designedProfileBounds.entrySet()) {

            Rectangle bounds = designed.getValue();

            place(view.getSideBarPanel(), designed.getKey(),
                    bounds.x, bounds.y - distance, bounds.width, bounds.height);
        }

        view.getProfileSeparator().setVisible(role != null);
        view.getSideBarPanel().repaint();
    }

    private void showDesignedEntry(JToggleButton button) {
        shownEntries.put(button, designedEntries.get(button));
    }

    private void showSidebarButton(JToggleButton button, SidebarEntry entry) {

        JLabel iconLabel = sidebarIcons.get(button);

        button.setVisible(entry != null);

        if (iconLabel != null) {
            iconLabel.setVisible(entry != null);
        }

        if (entry == null) {
            return;
        }

        button.setText(entry.text);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        styleButton(button, WHITE, null);
        button.setBorder(
                BorderFactory.createEmptyBorder(0, SIDEBAR_TEXT_INSET, 0, 6)
        );
    }

    private void selectEntry(JToggleButton requested) {
        requestedButton = requested;
        showActiveEntry();
    }

    /**
     * Makes exactly one entry dark green with white text and a white icon, and gives all
     * others their original look. Without a requested entry, the entry of this screen itself
     * is active. The Coordinator has no such entry, because the bell stands for this screen.
     */
    private void showActiveEntry() {

        for (Map.Entry<JToggleButton, SidebarEntry> shown
                : shownEntries.entrySet()) {

            JToggleButton button = shown.getKey();
            SidebarEntry entry = shown.getValue();
            JLabel iconLabel = sidebarIcons.get(button);

            boolean active = requestedButton == null
                    ? entry.destination == null
                    : button == requestedButton;

            button.setSelected(active);
            button.setBackground(active ? PRIMARY_COLOR : WHITE);
            button.setForeground(active ? WHITE : TEXT_COLOR);
            button.setFont(createFont(active ? Font.BOLD : Font.PLAIN, 13));

            if (iconLabel != null) {
                iconLabel.setIcon(active ? entry.activeIcon : entry.icon);
                iconLabel.setDisabledIcon(entry.disabledIcon);
            }
        }
    }

    // Every click ends in one of three ways: a screen opens, this screen loads again,
    // or the user reads why nothing was opened.

    private void handleSidebarClick(JToggleButton button) {

        if (screenState != ScreenState.OPEN) {

            // The window is already closed, so there is nobody to read a message.

            LOGGER.warning("A sidebar click after closing Notifications was refused.");
            return;
        }

        SidebarEntry entry = shownEntries.get(button);

        if (entry == null) {

            // A hidden button. Its page belongs to another role.

            selectEntry(null);
            showNavigationProblem(
                    NavigationProblem.PERMISSION_DENIED,
                    getScreenName(designedEntries.get(button))
            );

        } else if (entry.destination == null) {

            selectEntry(null);
            refreshNotifications();

        } else if (entry.destination == NotificationNavigation.Destination.LOG_OUT) {

            logOut(button, entry);

        } else {
            openPageOfRole(button, entry);
        }
    }

    // The entries belong to the last confirmed role. They can still be visible while the
    // account is being checked again, so the check itself decides here, not the buttons.

    private void openPageOfRole(JToggleButton button, SidebarEntry entry) {

        selectEntry(button);

        NavigationProblem problem = confirmedAccount == null
                ? NavigationProblem.PERMISSION_DENIED
                : requestNavigation(entry);

        // The clicked entry stays green while the warning is open. After OK, or when the
        // other screen is open, the entry of this screen is the active one again.

        showNavigationProblem(problem, getScreenName(entry));
        selectEntry(null);
    }

    /**
     * Asks the navigation to open the destination. Its entry is already the active one.
     * Returns null when it was opened, otherwise the reason why not.
     */
    private NavigationProblem requestNavigation(SidebarEntry entry) {

        if (navigation == null) {
            return NavigationProblem.NOT_CONFIGURED;
        }

        showRequest();

        try {

            NotificationNavigation.Result result = navigation.requestScreen(
                    entry.destination,
                    userId,
                    new ReturnCallback(openingNumber)
            );

            return getNavigationProblem(result);

        } catch (RuntimeException ex) {

            LOGGER.log(
                    Level.SEVERE,
                    "Could not open the screen " + entry.destination,
                    ex
            );

            return NavigationProblem.FAILED;

        } finally {
            view.getRootPane().setCursor(null);
        }
    }

    // The request runs in this click event, so the sidebar is painted at once. Otherwise the
    // change would only be painted when the request is already finished.

    private void showRequest() {

        view.getRootPane().setCursor(
                Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR)
        );

        view.getSideBarPanel().paintImmediately(
                0,
                0,
                view.getSideBarPanel().getWidth(),
                view.getSideBarPanel().getHeight()
        );
    }

    private NavigationProblem getNavigationProblem(
            NotificationNavigation.Result result) {

        if (result == null) {
            LOGGER.severe("The navigation service gave no answer.");
            return NavigationProblem.FAILED;
        }

        switch (result) {

            case OPENED:
                return null;

            case NOT_CONNECTED:
                return NavigationProblem.NOT_CONNECTED;

            case PERMISSION_DENIED:
                return NavigationProblem.PERMISSION_DENIED;

            case SESSION_EXPIRED:
                return NavigationProblem.SESSION_EXPIRED;

            default:
                return NavigationProblem.FAILED;
        }
    }

    private String getScreenName(SidebarEntry entry) {

        return entry.destination == NotificationNavigation.Destination.LOG_OUT
                ? entry.text
                : "The " + entry.text + " screen";
    }

    /** Shows nothing when there is no problem, or when the window is already closed. */
    private void showNavigationProblem(NavigationProblem problem, String name) {

        if (problem == null) {
            return;
        }

        LOGGER.log(Level.INFO, "{0} was not opened: {1}", new Object[]{name, problem});

        if (screenState == ScreenState.OPEN && view.isDisplayable()) {

            JOptionPane.showMessageDialog(
                    view,
                    String.format(problem.message, name),
                    problem.title,
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }

    // The previous screen belongs to the login that is ending, so it must not come
    // back, not even when the navigation closes this screen itself.

    private void logOut(JToggleButton button, SidebarEntry entry) {

        int opening = openingNumber;
        Runnable previousScreen = onReturn;
        onReturn = null;

        selectEntry(button);

        NavigationProblem problem = requestNavigation(entry);

        if (problem == null) {
            endSession();
            return;
        }

        // The navigation can also have closed this opening and started a new one.
        // Then the new one keeps its own callback.

        if (screenState == ScreenState.OPEN && opening == openingNumber) {
            onReturn = previousScreen;
        }

        showNavigationProblem(problem, getScreenName(entry));
        selectEntry(null);
    }

    /** The other screen runs this when the user comes back. Only the first run counts. */
    private class ReturnCallback implements Runnable {

        private final int opening;
        private boolean used = false;

        ReturnCallback(int opening) {
            this.opening = opening;
        }

        @Override
        public void run() {

            if (!SwingUtilities.isEventDispatchThread()) {
                SwingUtilities.invokeLater(this);
                return;
            }

            if (!used && opening == openingNumber) {
                used = true;
                refreshNotifications();
            }
        }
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

        styleSeparators(mainCard);

        JButton markAllButton = view.getMarkAllReadButton();

        changeUI(
                markAllButton,
                new RoundedButtonUI(markAllButton.getForeground())
        );

        markAllButton.setBackground(WHITE);
        markAllButton.setBorder(
                BorderFactory.createEmptyBorder(1, 1, 1, 1)
        );

        JScrollPane scrollPane = getScrollPane();

        if (scrollPane != null) {

            // Transparent, so that the rounded card is visible in its lower corners.
            // The scroll pane of Nimbus would draw a frame of its own.

            scrollPane.setUI(new BasicScrollPaneUI());
            scrollPane.setOpaque(false);
            scrollPane.getViewport().setOpaque(false);
            view.getNotificationListPanel().setOpaque(false);

            scrollPane.setHorizontalScrollBarPolicy(
                    JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
            );

            JScrollBar scrollBar = scrollPane.getVerticalScrollBar();

            scrollBar.setUI(new ThinScrollBarUI());
            scrollBar.setOpaque(false);
            scrollBar.setPreferredSize(new Dimension(SCROLL_BAR_WIDTH, 0));
            scrollBar.setUnitIncrement(20);
        }

        resizeMainCard(EMPTY_LIST_HEIGHT, CARD_BOTTOM_INSET);
    }

    // Updates the existing AbsoluteLayout constraints so the card ends
    // at its last visible row. X, Y and width stay as designed.

    private void resizeMainCard(int listHeight, int bottomInset) {

        JPanel mainCard = view.getNotificationCardPanel();
        JScrollPane scrollPane = getScrollPane();

        if (scrollPane == null) {
            return;
        }

        // Keeps the rows and the scroll bar inside the card outline.

        scrollPane.setBorder(
                BorderFactory.createEmptyBorder(0, 1, bottomInset, 1)
        );

        int scrollHeight = listHeight + bottomInset;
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
        updateControls();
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

    /**
     * Loads the account, the list and the unread count again. Does nothing while the screen
     * is closed, because opening it loads everything anyway.
     */
    public void refreshNotifications() {

        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::refreshNotifications);
            return;
        }

        closeIfDisposed();

        if (screenState != ScreenState.OPEN) {
            return;
        }

        // Only one worker at a time. This refresh starts when the other one is finished.

        if (activeTask != null || unfinishedChange != null) {
            refreshPending = true;
            return;
        }

        showContent(ContentState.LOADING, new ArrayList<>());

        startTask(new NotificationTask(null, null));
    }

    private void startTask(NotificationTask task) {

        activeTask = task;

        // Every task checks the account again. Until then it is not confirmed.

        confirmedAccount = null;

        if (task.action != null) {
            unfinishedChange = task;
        }

        updateControls();

        task.execute();
    }

    private void startPendingRefresh() {

        if (refreshPending && activeTask == null && unfinishedChange == null) {
            refreshPending = false;
            refreshNotifications();
        }
    }

    /**
     * Checks the account, runs the action if there is one, and then loads the list. Every step
     * runs in the background. The result is shown only while this is still the active task.
     */
    private class NotificationTask extends SwingWorker<LoadResult, Void> {

        private final DatabaseAction action;
        private final String actionFailedMessage;

        NotificationTask(DatabaseAction action, String actionFailedMessage) {
            this.action = action;
            this.actionFailedMessage = actionFailedMessage;
        }

        @Override
        protected LoadResult doInBackground() {

            LoadResult result = new LoadResult();

            try {

                result.account = dao.findAccount(userId);
                result.accountChecked = true;

            } catch (SQLException | RuntimeException ex) {
                LOGGER.log(Level.SEVERE, "Could not check the account.", ex);
            }

            // Without a confirmed account, no notification is read or changed.

            if (result.account == null) {
                return result;
            }

            if (action != null) {

                result.actionOutcome = ActionOutcome.NOT_SAVED;

                try {

                    if (action.run()) {
                        result.actionOutcome = ActionOutcome.SAVED;
                    }

                } catch (SQLException | RuntimeException ex) {
                    LOGGER.log(Level.SEVERE, actionFailedMessage, ex);
                }
            }

            try {

                List<Notification> loaded =
                        dao.getNotificationsByUserId(userId);

                result.notifications = loaded == null
                        ? new ArrayList<>()
                        : new ArrayList<>(loaded);

            } catch (SQLException | RuntimeException ex) {
                LOGGER.log(Level.SEVERE, "Could not load the notifications.", ex);
            }

            return result;
        }

        @Override
        protected void done() {

            closeIfDisposed();

            boolean current = activeTask == this;

            if (current) {
                activeTask = null;
            }

            if (unfinishedChange == this) {
                unfinishedChange = null;
            }

            // The screen was closed after this task had started. Its result is
            // ignored, but a newer opening can be waiting for it to finish.

            if (!current) {
                startPendingRefresh();
                return;
            }

            LoadResult result = new LoadResult();

            try {

                result = get();

            } catch (InterruptedException ex) {

                Thread.currentThread().interrupt();
                LOGGER.log(Level.WARNING, "Notification task interrupted.", ex);

            } catch (ExecutionException | CancellationException ex) {
                LOGGER.log(Level.SEVERE, "Notification task failed.", ex);
            }

            showResult(result);
            startPendingRefresh();

            // Last, because a message waits until the user closes it.

            String message = getActionMessage(result);

            if (message != null) {
                showError(message);
            }
        }

        /** Null when there is nothing to tell. */
        private String getActionMessage(LoadResult result) {

            boolean accountMissing =
                    result.accountChecked && result.account == null;

            if (action == null || accountMissing) {
                return null; // The card itself says what is wrong.
            }

            if (result.actionOutcome != ActionOutcome.SAVED) {
                return actionFailedMessage;
            }

            return result.notifications == null
                    ? REFRESH_FAILED_MESSAGE : null;
        }
    }

    private void showResult(LoadResult result) {

        List<Notification> notifications = new ArrayList<>();

        ContentState state;

        // Null when the account does not exist and when it could not be checked. In both
        // cases the old profile and the pages of the old role disappear.

        confirmedAccount = result.account;
        showAccount(confirmedAccount);

        if (!result.accountChecked) {

            state = ContentState.ACCOUNT_UNAVAILABLE;

        } else if (confirmedAccount == null) {

            state = ContentState.ACCOUNT_NOT_FOUND;

        } else if (result.notifications == null) {

            // Only the list failed. The account keeps its profile and its pages.

            state = ContentState.LIST_UNAVAILABLE;

        } else {

            state = ContentState.READY;
            notifications = result.notifications;
        }

        showContent(state, notifications);
    }

    /** The list, the badge and the buttons always change together. */
    private void showContent(
            ContentState state,
            List<Notification> notifications) {

        contentState = state;
        allNotifications = notifications;

        displayNotifications();
        updateBadge();
        updateControls();
    }

    private void updateControls() {

        boolean accountUsable =
                contentState != ContentState.ACCOUNT_NOT_FOUND;

        view.getSearchField().setEnabled(accountUsable);
        view.getFiltersButton().setEnabled(accountUsable);

        boolean canChange = contentState == ContentState.READY
                && activeTask == null;

        setUsable(view.getMarkAllReadButton(), canChange && countUnread() > 0);

        for (Map.Entry<JToggleButton, SidebarEntry> shown
                : shownEntries.entrySet()) {

            NotificationNavigation.Destination destination =
                    shown.getValue().destination;

            boolean alwaysUsable = destination == null
                    || destination == NotificationNavigation.Destination.LOG_OUT;

            boolean usable = alwaysUsable || confirmedAccount != null;

            setUsable(shown.getKey(), usable);

            JLabel iconLabel = sidebarIcons.get(shown.getKey());

            if (iconLabel != null) {
                iconLabel.setEnabled(usable);
            }
        }

        for (Component row : view.getNotificationListPanel().getComponents()) {

            if (row.getMouseListeners().length > 0) {

                row.setCursor(Cursor.getPredefinedCursor(
                        canChange ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR
                ));
            }
        }
    }

    // Swing gives the focus of a disabled button to the next component, for example
    // the search field. The window itself takes it instead.

    private void setUsable(AbstractButton button, boolean usable) {

        boolean hadFocus = button.isFocusOwner();

        button.setEnabled(usable);

        if (hadFocus && !usable) {
            view.getRootPane().requestFocusInWindow();
        }
    }

    private boolean isReadyForChange() {

        return screenState == ScreenState.OPEN
                && contentState == ContentState.READY
                && activeTask == null
                && unfinishedChange == null;
    }

    // Counted in the loaded list, so the badge and the list can never disagree.

    private int countUnread() {

        int count = 0;

        for (Notification notification : allNotifications) {

            if (!notification.isRead()) {
                count++;
            }
        }

        return count;
    }

    /*
     * MARK AS READ
     */

    // The rows keep their status until the database has saved the change.

    private void handleMarkAllRead() {

        if (!isReadyForChange()) {
            return;
        }

        startTask(new NotificationTask(
                () -> dao.markAllAsRead(userId),
                MARK_ALL_FAILED_MESSAGE
        ));
    }

    private void handleCardClicked(Notification notification, MouseEvent event) {

        if (notification.isRead() || !isReadyForChange()
                || isSecondClickOfDoubleClick(event)) {
            return;
        }

        lastClickTime = event.getWhen();
        lastClickPoint = event.getLocationOnScreen();

        int notificationId = notification.getId();

        startTask(new NotificationTask(
                () -> dao.markAsRead(notificationId, userId),
                MARK_ONE_FAILED_MESSAGE
        ));
    }

    /**
     * After the first click, the rows are created again, and another notification can already
     * be in the same place. Swing can then report the second click as a new single click. So
     * the time and the place on the screen decide, not the row.
     */
    private boolean isSecondClickOfDoubleClick(MouseEvent event) {

        if (lastClickPoint == null) {
            return false;
        }

        long elapsed = event.getWhen() - lastClickTime;

        return elapsed >= 0
                && elapsed <= getDoubleClickMillis()
                && Math.abs(event.getXOnScreen() - lastClickPoint.x) <= CLICK_TOLERANCE
                && Math.abs(event.getYOnScreen() - lastClickPoint.y) <= CLICK_TOLERANCE;
    }

    private int getDoubleClickMillis() {

        Object value = Toolkit.getDefaultToolkit()
                .getDesktopProperty("awt.multiClickInterval");

        return value instanceof Integer && (Integer) value > 0
                ? (Integer) value : DEFAULT_DOUBLE_CLICK_MILLIS;
    }

    /** Only a single left click counts. */
    private class CardClickListener extends MouseAdapter {

        private final Notification notification;

        CardClickListener(Notification notification) {
            this.notification = notification;
        }

        @Override
        public void mouseClicked(MouseEvent event) {

            if (SwingUtilities.isLeftMouseButton(event)
                    && event.getClickCount() == 1) {

                handleCardClicked(notification, event);
            }
        }
    }

    /*
     * FILTER POPUP
     */

    private void showFilterPopup() {

        JPopupMenu popup = new JPopupMenu();

        popup.setUI(new BasicPopupMenuUI());
        popup.setBackground(WHITE);
        popup.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(LINE_COLOR),
                        BorderFactory.createEmptyBorder(6, 6, 6, 6)
                )
        );

        ButtonGroup group = new ButtonGroup();

        for (NotificationFilter filter : NotificationFilter.values()) {

            JRadioButtonMenuItem item =
                    new JRadioButtonMenuItem(
                            filter.label,
                            currentFilter == filter
                    );

            item.setUI(new FilterItemUI());
            item.setFont(createFont(Font.PLAIN, 13));
            item.addActionListener(new FilterOptionListener(filter));

            group.add(item);
            popup.add(item);
        }

        JButton button = view.getFiltersButton();

        popup.show(button, 0, button.getHeight());
    }

    private void applyFilter(NotificationFilter filter) {

        currentFilter = filter;

        // An active filter stays recognizable after the popup is closed.

        view.getFiltersButton().setBackground(
                filter == NotificationFilter.ALL ? WHITE : LIGHT_GREEN
        );

        displayNotifications();
        updateControls();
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

        boolean scrolling = visible.size() > MAX_VISIBLE_ROWS;

        if (visible.isEmpty()) {

            boolean failed =
                    contentState == ContentState.ACCOUNT_UNAVAILABLE
                    || contentState == ContentState.LIST_UNAVAILABLE;

            JLabel emptyLabel = new JLabel(
                    getEmptyMessage(),
                    SwingConstants.CENTER
            );

            emptyLabel.setFont(createFont(Font.PLAIN, 14));

            emptyLabel.setForeground(META_COLOR);

            listPanel.add(
                    emptyLabel,
                    new AbsoluteConstraints(
                            0,
                            failed ? 14 : 35,
                            panelWidth,
                            40
                    )
            );

            if (failed) {

                listPanel.add(
                        createTryAgainButton(),
                        new AbsoluteConstraints(
                                (panelWidth - 110) / 2,
                                58,
                                110,
                                32
                        )
                );
            }

        } else {

            int rowHeight = CARD_HEIGHT + SEPARATOR_HEIGHT;

            contentHeight =
                    visible.size() * rowHeight - SEPARATOR_HEIGHT;

            visibleHeight =
                    Math.min(visible.size(), MAX_VISIBLE_ROWS)
                            * rowHeight - SEPARATOR_HEIGHT;

            // The scroll bar lies in the free space on the right of the rows. So the
            // time and the status stay in the same place with and without it.

            int rightPadding = ROW_RIGHT_PADDING;

            if (scrolling) {
                panelWidth -= SCROLL_BAR_WIDTH;
                rightPadding -= SCROLL_BAR_WIDTH;
            }

            int y = 0;

            for (int i = 0; i < visible.size(); i++) {

                Notification notification = visible.get(i);

                listPanel.add(
                        createNotificationCard(
                                notification,
                                panelWidth,
                                rightPadding
                        ),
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

        resizeMainCard(
                visibleHeight,
                scrolling ? SCROLLING_BOTTOM_INSET : CARD_BOTTOM_INSET
        );
    }

    private JButton createTryAgainButton() {

        JButton button = new JButton("Try again");

        styleButton(button, WHITE, PRIMARY_COLOR);

        button.setFont(createFont(Font.PLAIN, 13));
        button.setForeground(PRIMARY_COLOR);
        button.addActionListener(new TryAgainListener());

        return button;
    }

    private String getEmptyMessage() {

        switch (contentState) {

            case LOADING:
                return "Loading notifications...";

            case ACCOUNT_NOT_FOUND:
                return "This account was not found. Please log in again.";

            case ACCOUNT_UNAVAILABLE:
                return "Your account could not be checked, "
                        + "because the database is not available.";

            case LIST_UNAVAILABLE:
                return "The notifications could not be loaded.";

            default:
                break;
        }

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

    private JSeparator createSeparator() {

        JSeparator separator = new JSeparator();

        styleSeparator(separator);

        return separator;
    }

    /*
     * CREATE NOTIFICATION CARD
     */

    private JPanel createNotificationCard(
            Notification notification,
            int width,
            int rightPadding) {

        boolean unread = !notification.isRead();

        JPanel card = new JPanel(
                new BorderLayout(ICON_TEXT_GAP, 0)
        );

        card.setOpaque(false);

        card.setBorder(
                BorderFactory.createEmptyBorder(
                        0,
                        ROW_LEFT_PADDING,
                        0,
                        rightPadding
                )
        );

        // LEFT ICON

        // BorderLayout stretches its WEST child to the full row height,
        // so the circle sits in a holder that keeps it 1:1 and centred.

        JPanel iconHolder = new JPanel();

        iconHolder.setOpaque(false);

        iconHolder.setLayout(
                new BoxLayout(iconHolder, BoxLayout.X_AXIS)
        );

        iconHolder.add(createTypeCircle(notification.getType()));

        card.add(iconHolder, BorderLayout.WEST);

        // TITLE AND MESSAGE

        JPanel statusPanel = createStatusPanel(
                notification,
                unread
        );

        // What the icon, the status and the distances leave free.

        int textWidth = width
                - ROW_LEFT_PADDING - TYPE_CIRCLE_SIZE - ICON_TEXT_GAP
                - ICON_TEXT_GAP - statusPanel.getPreferredSize().width - rightPadding
                - TEXT_RESERVE;

        JPanel textPanel = new JPanel();

        textPanel.setOpaque(false);

        textPanel.setLayout(
                new BoxLayout(
                        textPanel,
                        BoxLayout.Y_AXIS
                )
        );

        textPanel.add(Box.createVerticalGlue());
        addText(textPanel, notification.getTitle(),
                createFont(Font.BOLD, 14), textWidth, 1);
        textPanel.add(Box.createVerticalStrut(2));
        addText(textPanel, notification.getMessage(),
                createFont(Font.PLAIN, 12), textWidth, MAX_MESSAGE_LINES);
        textPanel.add(Box.createVerticalGlue());

        card.add(textPanel, BorderLayout.CENTER);

        // TIME AND STATUS

        card.add(statusPanel, BorderLayout.EAST);

        // Only unread rows can be clicked, because clicking marks them as read.

        if (unread) {

            card.setCursor(
                    Cursor.getPredefinedCursor(
                            Cursor.HAND_CURSOR
                    )
            );

            MouseListener clickListener =
                    new CardClickListener(notification);

            addClickListenerToAll(card, clickListener);
        }

        return card;
    }

    /**
     * Adds a text from the database, divided into lines of the given width. When it needs
     * more lines than allowed, Swing ends the last one with "...", and the whole text is
     * shown as a tooltip.
     */
    private void addText(
            JPanel panel,
            String text,
            Font font,
            int width,
            int maxLines) {

        String wholeText = valueOrEmpty(text).trim().replaceAll("\\s+", " ");
        String rest = wholeText;

        FontMetrics metrics =
                view.getNotificationListPanel().getFontMetrics(font);

        List<JLabel> lines = new ArrayList<>();

        while (lines.size() < maxLines - 1 && metrics.stringWidth(rest) > width) {

            int end = findLineEnd(rest, metrics, width);

            lines.add(createPlainTextLabel(rest.substring(0, end).trim()));
            rest = rest.substring(end);
        }

        lines.add(createPlainTextLabel(rest));

        boolean complete = metrics.stringWidth(rest) <= width;

        for (JLabel line : lines) {

            styleText(line, font, TEXT_COLOR);
            line.setToolTipText(complete ? null : createToolTip(wholeText));

            panel.add(line);
        }
    }

    private void styleText(JLabel label, Font font, Color color) {

        label.setFont(font);
        label.setForeground(color);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, TEXT_END_ROOM));
    }

    /** The end of the last word that fits. A single word that is too long is divided. */
    private int findLineEnd(String text, FontMetrics metrics, int width) {

        BreakIterator[] divisions = {
            BreakIterator.getLineInstance(),
            BreakIterator.getCharacterInstance()
        };

        for (BreakIterator division : divisions) {

            division.setText(text);

            int end = 0;
            int next = division.next();

            while (next != BreakIterator.DONE
                    && metrics.stringWidth(text.substring(0, next).trim()) <= width) {

                end = next;
                next = division.next();
            }

            if (end > 0) {
                return end;
            }
        }

        return text.length();
    }

    // HTML gives the tooltip several lines. The text itself must not be read as HTML.

    private String createToolTip(String text) {

        String plainText = text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");

        return "<html><div style='width: 320px'>" + plainText + "</div></html>";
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

        styleText(timeLabel, createFont(Font.PLAIN, 11), META_COLOR);

        JLabel statusBadge = unread
                ? createPill("New", NEW_BACKGROUND, NEW_TEXT)
                : createPill("Read", READ_BACKGROUND, READ_TEXT);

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

    private JLabel createPill(String text, Color background, Color foreground) {

        JLabel pill = createRoundLabel(PILL_WIDTH, PILL_HEIGHT, background);

        pill.setText(text);
        pill.setFont(createFont(Font.BOLD, 11));
        pill.setForeground(foreground);

        return pill;
    }

    /** The label paints its own rounded background. A square one becomes a circle. */
    private JLabel createRoundLabel(int width, int height, Color background) {

        JLabel label = new JLabel();

        label.setUI(new RoundedLabelUI(null));
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setBackground(background);

        Dimension size = new Dimension(width, height);

        label.setPreferredSize(size);
        label.setMinimumSize(size);
        label.setMaximumSize(size);

        return label;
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

    private JLabel createTypeCircle(String type) {

        JLabel circle = createRoundLabel(
                TYPE_CIRCLE_SIZE,
                TYPE_CIRCLE_SIZE,
                getIconBackgroundColor(type)
        );

        Icon icon = typeIcons.get(type);

        circle.setIcon(icon != null
                ? icon : new BoxIcon(new NeutralIcon(), TYPE_ICON_SIZE, null));

        return circle;
    }

    private Color getIconBackgroundColor(String type) {

        if (type == null) {
            return new Color(0xF1, 0xF2, 0xF4);
        }

        switch (type) {

            case "REPORT":
                return new Color(0xFE, 0xF0, 0xCD);

            case "DISTRIBUTION":
            case "SHELTER_ALMOST_FULL":
                return new Color(0xE8, 0xF4, 0xDE);

            case "VOLUNTEER":
            case "AID_REQUEST":
                return new Color(0xEC, 0xF3, 0xFB);

            case "LOW_STOCK":
                return new Color(0xFD, 0xE4, 0xDE);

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

    // Zero hides the badge only when it is confirmed. While loading, and after a
    // failure, the badge is grey, because a hidden one would claim that nothing is new.

    private void updateBadge() {

        switch (contentState) {

            case READY:
                int count = countUnread();
                showBadge(
                        count > MAX_SHOWN_COUNT
                                ? MAX_SHOWN_COUNT + "+"
                                : String.valueOf(count),
                        BADGE_COLOR,
                        "Notifications: " + count + " unread"
                );
                view.getBadgeCountLabel().setVisible(count > 0);
                break;

            case LOADING:
                showBadge(
                        "...",
                        DISABLED_TEXT_COLOR,
                        "The unread notifications are being loaded."
                );
                break;

            case ACCOUNT_NOT_FOUND:
                // There is no account, so there is no count that could be unknown.
                view.getBadgeCountLabel().setVisible(false);
                view.getBellButton().setToolTipText("Notifications");
                break;

            default:
                showBadge(
                        "?",
                        DISABLED_TEXT_COLOR,
                        "The number of unread notifications could not be read."
                );
                break;
        }
    }

    // The badge lies on the upper right edge of the bell. A wider one grows to the left,
    // so it never reaches the avatar.

    private void showBadge(String text, Color background, String toolTip) {

        JLabel badge = view.getBadgeCountLabel();
        JLabel bell = view.getBellIcon();

        int textWidth =
                badge.getFontMetrics(badge.getFont()).stringWidth(text);

        int width = text.length() == 1 || text.equals("...")
                ? BADGE_HEIGHT
                : Math.max(BADGE_HEIGHT, textWidth + 8);

        int left = bell.getX() + bell.getWidth() / 2
                + BADGE_OFFSET - BADGE_HEIGHT / 2;

        int top = bell.getY() + bell.getHeight() / 2
                - BADGE_OFFSET - BADGE_HEIGHT / 2;

        int rightLimit = view.getAvatarLabel().getX() - BADGE_AVATAR_GAP;

        badge.setText(text);
        badge.setBackground(background);

        place(
                view.getTopBarPanel(),
                badge,
                Math.min(left, rightLimit - width),
                top,
                width,
                BADGE_HEIGHT
        );

        badge.setVisible(true);
        view.getBellButton().setToolTipText(toolTip);
    }

    /*
     * LOAD ICONS
     */

    // The SVG and the PNG of a type have the same name.

    private void loadTypeIcons() {

        loadTypeIcon("REPORT", "lsicon_report-outline");
        loadTypeIcon("DISTRIBUTION", "mdi_check-circle-outline");
        loadTypeIcon("VOLUNTEER", "mdi_account-group-outline");
        loadTypeIcon("SHELTER_ALMOST_FULL", "andrsrxn_tent");
        loadTypeIcon("AID_REQUEST",
                "material-symbols-light_volunteer-activism-outline-rounded");
        loadTypeIcon("LOW_STOCK", "mdi_alert-outline");
    }

    private void loadTypeIcon(String type, String name) {

        typeIcons.put(
                type,
                createIcon(name + ".svg", loadPng(name + ".png"), TYPE_ICON_SIZE)
        );
    }

    /**
     * Loads the SVG. When it is missing or damaged, the PNG of the Design View is shown
     * instead, and without a PNG a neutral symbol. pngIcon can be null.
     */
    private BoxIcon createIcon(String svgFile, Icon pngIcon, int size) {

        Icon source = loadSvg(svgFile);

        if (source == null) {

            LOGGER.log(Level.WARNING, "SVG icon missing or damaged: {0}{1}",
                    new Object[]{SVG_FOLDER, svgFile});

            source = isUsable(pngIcon) ? pngIcon : new NeutralIcon();
        }

        return new BoxIcon(source, size, null);
    }

    /** Null when the file cannot be used. FlatLaf itself would paint a red box then. */
    private FlatSVGIcon loadSvg(String fileName) {

        URL url = NotificationController.class.getResource(SVG_FOLDER + fileName);

        if (url == null) {
            return null;
        }

        try {

            FlatSVGIcon icon = new FlatSVGIcon(url);

            return icon.hasFound() && isUsable(icon) ? icon : null;

        } catch (RuntimeException | LinkageError ex) {

            // A LinkageError means that a library is missing in the folder lib.

            LOGGER.log(Level.WARNING, "Could not read the SVG icon " + fileName, ex);

            return null;
        }
    }

    /** Null when the file does not exist. */
    private ImageIcon loadPng(String fileName) {

        URL url = NotificationController.class.getResource(IMAGE_FOLDER + fileName);

        return url == null ? null : new ImageIcon(url);
    }

    private boolean isUsable(Icon icon) {
        return icon != null && icon.getIconWidth() > 0 && icon.getIconHeight() > 0;
    }

    /*
     * ICONS THAT FIT THE SCREEN
     */

    // With a Windows scaling of 125 or 150 percent, one unit of Swing is not a whole number
    // of pixels. HiDPIUtils.paintAtScale1x() gives the painter real pixels instead.

    /**
     * An icon in the middle of a square box, with its own proportions and never enlarged. An
     * SVG stays a vector graphic: it is drawn only when the screen is painted.
     */
    private static class BoxIcon implements Icon {

        private final Icon source;
        private final int size;

        /** One color for all visible parts. Null keeps the original colors. */
        private final Color color;

        BoxIcon(Icon source, int size, Color color) {
            this.source = source;
            this.size = size;
            this.color = color;
        }

        BoxIcon inColor(Color newColor) {
            return new BoxIcon(source, size, newColor);
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component component, Graphics g, int x, int y) {

            HiDPIUtils.paintAtScale1x(
                    (Graphics2D) g, x, y, size, size, this::paintPixels
            );
        }

        private void paintPixels(
                Graphics2D g,
                int x,
                int y,
                int width,
                int height,
                double scale) {

            if (color == null) {
                paintSource(g, x, y, width, height, scale);
                return;
            }

            // The finished drawing gets the color, not the SVG. FlatLaf can also change
            // the colors of an SVG, but not those of parts that lie behind a mask.

            BufferedImage image = new BufferedImage(
                    width,
                    height,
                    BufferedImage.TYPE_INT_ARGB
            );

            Graphics2D g2 = image.createGraphics();

            paintSource(g2, 0, 0, width, height, scale);

            g2.setComposite(AlphaComposite.SrcIn);
            g2.setColor(color);
            g2.fillRect(0, 0, width, height);
            g2.dispose();

            g.drawImage(image, x, y, null);
        }

        private void paintSource(
                Graphics2D g,
                int x,
                int y,
                int width,
                int height,
                double scale) {

            double factor = Math.min(scale, Math.min(
                    (double) width / source.getIconWidth(),
                    (double) height / source.getIconHeight()
            ));

            Graphics2D g2 = createSmoothGraphics(g);

            g2.translate(
                    x + Math.round((width - source.getIconWidth() * factor) / 2),
                    y + Math.round((height - source.getIconHeight() * factor) / 2)
            );
            g2.scale(factor, factor);

            source.paintIcon(null, g2, 0, 0);

            g2.dispose();
        }
    }

    /** A circle with a dot, for an unknown type or when there is no picture at all. */
    private static class NeutralIcon implements Icon {

        @Override
        public int getIconWidth() {
            return TYPE_ICON_SIZE;
        }

        @Override
        public int getIconHeight() {
            return TYPE_ICON_SIZE;
        }

        @Override
        public void paintIcon(Component component, Graphics g, int x, int y) {

            Graphics2D g2 = createSmoothGraphics(g);

            g2.setColor(META_COLOR);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new Ellipse2D.Double(x + 4, y + 4, 16, 16));
            g2.fill(new Ellipse2D.Double(x + 9, y + 9, 6, 6));
            g2.dispose();
        }
    }

    /**
     * The logo in the resolution of the screen. When one of the pictures has exactly the
     * right size, for example with 200 percent, its pixels are not changed. Otherwise the
     * largest one is reduced once. That is smoother than what Swing does by itself.
     */
    private static class LogoIcon implements Icon {

        private final BaseMultiResolutionImage pictures;
        private final int width;
        private final int height;

        /** The picture that was used last. It is calculated again only for another size. */
        private Image fitted;

        LogoIcon(BaseMultiResolutionImage pictures, int width, int height) {
            this.pictures = pictures;
            this.width = width;
            this.height = height;
        }

        @Override
        public int getIconWidth() {
            return width;
        }

        @Override
        public int getIconHeight() {
            return height;
        }

        @Override
        public void paintIcon(Component component, Graphics g, int x, int y) {

            Graphics2D g2 = createSmoothGraphics(g);

            HiDPIUtils.paintAtScale1x(
                    g2, x, y, width, height, this::paintPixels
            );

            g2.dispose();
        }

        private void paintPixels(
                Graphics2D g,
                int x,
                int y,
                int pixelWidth,
                int pixelHeight,
                double scale) {

            if (fitted == null || !hasSize(fitted, pixelWidth, pixelHeight)) {
                fitted = getFittedPicture(pixelWidth, pixelHeight);
            }

            g.drawImage(fitted, x, y, pixelWidth, pixelHeight, null);
        }

        private Image getFittedPicture(int pixelWidth, int pixelHeight) {

            Image next = pictures.getResolutionVariant(pixelWidth, pixelHeight);

            if (hasSize(next, pixelWidth, pixelHeight)) {
                return next;
            }

            List<Image> all = pictures.getResolutionVariants();
            Image largest = all.get(all.size() - 1);

            if (largest.getWidth(null) <= pixelWidth) {
                return largest; // Nothing to reduce. It is enlarged while painting.
            }

            Image reduced = largest.getScaledInstance(
                    pixelWidth,
                    pixelHeight,
                    Image.SCALE_SMOOTH
            );

            return new ImageIcon(reduced).getImage(); // Waits until it is calculated.
        }

        private static boolean hasSize(Image image, int width, int height) {
            return image.getWidth(null) == width && image.getHeight(null) == height;
        }
    }

    /*
     * FLAT CONTROLS, AS IN THE VOLUNTEER SCREENS
     */

    private void styleButton(
            AbstractButton button,
            Color background,
            Color line) {

        changeUI(button, new RoundedButtonUI(line));

        button.setBackground(background);
        button.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );
    }

    // Nimbus keeps the keyboard actions in its own UI, so they are copied to the new one.

    private void changeUI(JComponent component, ComponentUI ui) {

        InputMap keys = SwingUtilities.getUIInputMap(
                component,
                JComponent.WHEN_FOCUSED
        );

        if (component instanceof AbstractButton) {
            ((AbstractButton) component).setUI((ButtonUI) ui);
        } else {
            ((JTextField) component).setUI((TextUI) ui);
        }

        if (SwingUtilities.getUIInputMap(
                component, JComponent.WHEN_FOCUSED) == null) {

            SwingUtilities.replaceUIInputMap(
                    component,
                    JComponent.WHEN_FOCUSED,
                    keys
            );
        }
    }

    // Moves a designed component at runtime. The generated code stays as it is.

    private void place(
            JPanel panel,
            Component component,
            int x,
            int y,
            int width,
            int height) {

        ((LayoutManager2) panel.getLayout()).addLayoutComponent(
                component,
                new AbsoluteConstraints(x, y, width, height)
        );

        component.setBounds(x, y, width, height);

        panel.revalidate();
    }

    private static Graphics2D createSmoothGraphics(Graphics g) {

        Graphics2D g2 = (Graphics2D) g.create();

        Object textHints = Toolkit.getDefaultToolkit()
                .getDesktopProperty("awt.font.desktophints");

        if (textHints instanceof Map) {
            g2.addRenderingHints((Map<?, ?>) textHints);
        }

        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );
        g2.setRenderingHint(
                RenderingHints.KEY_STROKE_CONTROL,
                RenderingHints.VALUE_STROKE_PURE
        );
        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC
        );

        return g2;
    }

    /** A line has a whole number of pixels: 1 up to 199 percent scaling, then 2. */
    private static int getLineThickness(double scale) {
        return Math.max(1, (int) scale);
    }

    /** Paints a rounded area and its outline in real pixels. Each color can be null. */
    private static void paintShape(
            Graphics g,
            Rectangle area,
            int arc,
            Color fill,
            Color line) {

        Graphics2D g2 = createSmoothGraphics(g);

        HiDPIUtils.paintAtScale1x(
                g2, area.x, area.y, area.width, area.height,
                (pixels, x, y, width, height, scale) -> {

            // The middle of the outline is half a line inside the area.

            int thickness = line == null ? 0 : getLineThickness(scale);
            double edge = thickness / 2.0;
            double pixelArc = arc * scale - thickness;

            RoundRectangle2D shape = new RoundRectangle2D.Double(
                    x + edge, y + edge, width - thickness, height - thickness,
                    pixelArc, pixelArc
            );

            if (fill != null) {
                pixels.setColor(fill);
                pixels.fill(shape);
            }

            if (line != null) {
                pixels.setColor(line);
                pixels.setStroke(new BasicStroke(thickness));
                pixels.draw(shape);
            }
        });

        g2.dispose();
    }

    /**
     * The height at which the letters of the sample lie exactly in the middle. Swing centers
     * the whole line instead, and then capital letters and numbers lie a little too low.
     */
    private static float getCenteredBaseline(
            Graphics2D g2,
            String sample,
            int height) {

        Rectangle2D letters = g2.getFont()
                .createGlyphVector(g2.getFontRenderContext(), sample)
                .getVisualBounds();

        return (float) ((height - letters.getHeight()) / 2 - letters.getY());
    }

    /** share is the part of the second color, from 0 to 1. */
    private static Color mix(Color first, Color second, double share) {

        return new Color(
                (int) Math.round(first.getRed() * (1 - share)
                        + second.getRed() * share),
                (int) Math.round(first.getGreen() * (1 - share)
                        + second.getGreen() * share),
                (int) Math.round(first.getBlue() * (1 - share)
                        + second.getBlue() * share)
        );
    }

    /** A flat rounded button in its own background and text color. */
    private static class RoundedButtonUI extends BasicButtonUI {

        private final Color line;

        RoundedButtonUI(Color line) {
            this.line = line;
        }

        @Override
        public void installUI(JComponent component) {

            super.installUI(component);

            component.setOpaque(false);
            ((AbstractButton) component).setRolloverEnabled(true);
        }

        @Override
        public void paint(Graphics g, JComponent component) {

            AbstractButton button = (AbstractButton) component;

            Color fill = button.getBackground();
            Color edge = line;
            Color textColor = button.getForeground();

            if (!button.isEnabled()) {

                // A sidebar entry has no line. Only its text becomes grey.

                fill = edge == null ? fill : DISABLED_COLOR;
                edge = edge == null ? null : mix(edge, WHITE, 0.6);
                textColor = DISABLED_TEXT_COLOR;

            } else if (button.getModel().isArmed()
                    && button.getModel().isPressed()) {

                fill = mix(fill, PRIMARY_COLOR, 0.2);

            } else if (button.getModel().isRollover()) {

                fill = fill.equals(PRIMARY_COLOR)
                        ? mix(fill, WHITE, 0.12)
                        : mix(fill, PRIMARY_COLOR, 0.07);
            }

            int width = button.getWidth();
            int height = button.getHeight();

            paintShape(
                    g,
                    new Rectangle(width, height),
                    CONTROL_ARC,
                    fill,
                    edge
            );

            if (button.isFocusOwner()) {

                paintShape(
                        g,
                        new Rectangle(2, 2, width - 4, height - 4),
                        CONTROL_ARC - 4,
                        null,
                        GREEN_LINE
                );
            }

            Graphics2D g2 = createSmoothGraphics(g);

            paintText(g2, button, textColor);

            g2.dispose();
        }

        private void paintText(
                Graphics2D g2,
                AbstractButton button,
                Color textColor) {

            Insets insets = button.getInsets();

            Rectangle area = new Rectangle(
                    insets.left,
                    insets.top,
                    button.getWidth() - insets.left - insets.right,
                    button.getHeight() - insets.top - insets.bottom
            );

            Rectangle textArea = new Rectangle();

            g2.setFont(button.getFont());

            FontMetrics metrics = g2.getFontMetrics();

            String shown = SwingUtilities.layoutCompoundLabel(
                    button,
                    metrics,
                    button.getText(),
                    null,
                    SwingConstants.CENTER,
                    button.getHorizontalAlignment(),
                    SwingConstants.CENTER,
                    SwingConstants.TRAILING,
                    area,
                    new Rectangle(),
                    textArea,
                    0
            );

            g2.setColor(textColor);
            g2.drawString(
                    shown,
                    textArea.x,
                    getCenteredBaseline(g2, "H", button.getHeight())
            );
        }
    }

    /** A label on its own rounded background. A square label becomes a circle. */
    private static class RoundedLabelUI extends BasicLabelUI {

        /** Null for no outline. */
        private final Color line;

        RoundedLabelUI(Color line) {
            this.line = line;
        }

        @Override
        public void paint(Graphics g, JComponent component) {

            paintShape(
                    g,
                    new Rectangle(component.getSize()),
                    component.getHeight(),
                    component.getBackground(),
                    line
            );

            super.paint(g, component);
        }

        /** Centers what is visible of the letters, not their line. */
        @Override
        protected void paintEnabledText(
                JLabel label,
                Graphics g,
                String text,
                int x,
                int y) {

            if (text.isEmpty()) {
                return;
            }

            Graphics2D g2 = createSmoothGraphics(g);

            g2.setFont(label.getFont());
            g2.setColor(label.getForeground());

            Rectangle2D letters = g2.getFont()
                    .createGlyphVector(g2.getFontRenderContext(), text)
                    .getVisualBounds();

            g2.drawString(
                    text,
                    (float) ((label.getWidth() - letters.getWidth()) / 2
                            - letters.getX()),
                    getCenteredBaseline(g2, text, label.getHeight())
            );
            g2.dispose();
        }
    }

    /** A line that has the same thickness everywhere, also with Windows scaling. */
    private static class LineUI extends BasicSeparatorUI {

        @Override
        public void paint(Graphics g, JComponent component) {

            HiDPIUtils.paintAtScale1x((Graphics2D) g, component,
                    (pixels, x, y, width, height, scale) -> {

                pixels.setColor(component.getForeground());
                pixels.fillRect(x, y, width, getLineThickness(scale));
            });
        }
    }

    /** A narrow scroll bar without arrows. Mouse wheel and dragging work as usual. */
    private static class ThinScrollBarUI extends BasicScrollBarUI {

        @Override
        protected void installDefaults() {

            super.installDefaults();

            // Nimbus lets the thumb overlap its arrows. Here there are none.

            decrGap = 0;
            incrGap = 0;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return createHiddenButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return createHiddenButton();
        }

        private JButton createHiddenButton() {

            JButton button = new JButton();

            button.setPreferredSize(new Dimension(0, 0));

            return button;
        }

        @Override
        protected Dimension getMinimumThumbSize() {
            return new Dimension(SCROLL_BAR_WIDTH, 40);
        }

        /** Nothing. The white card stays visible. */
        @Override
        protected void paintTrack(Graphics g, JComponent bar, Rectangle track) {
        }

        @Override
        protected void paintThumb(Graphics g, JComponent bar, Rectangle thumb) {

            Rectangle area = new Rectangle(
                    thumb.x + 2,
                    thumb.y + 2,
                    thumb.width - 4,
                    thumb.height - 4
            );

            paintShape(
                    g,
                    area,
                    area.width,
                    isDragging || isThumbRollover()
                            ? SCROLL_HOVER_COLOR : SCROLL_COLOR,
                    null
            );
        }
    }

    /** Paints the background itself, so that the search icon can lie on the field. */
    private static class RoundedFieldUI extends BasicTextFieldUI {

        @Override
        protected void paintSafely(Graphics g) {

            JTextComponent field = getComponent();

            paintShape(
                    g,
                    new Rectangle(field.getSize()),
                    CONTROL_ARC,
                    field.isEnabled() ? field.getBackground() : DISABLED_COLOR,
                    null
            );

            super.paintSafely(g);
        }
    }

    /** One line of the filter popup. The active one is light green with a tick. */
    private static class FilterItemUI extends BasicRadioButtonMenuItemUI {

        @Override
        public Dimension getPreferredSize(JComponent component) {
            return new Dimension(130, 32);
        }

        @Override
        public void paint(Graphics g, JComponent component) {

            AbstractButton item = (AbstractButton) component;

            int height = item.getHeight();

            Graphics2D g2 = createSmoothGraphics(g);

            g2.setColor(WHITE);
            g2.fillRect(0, 0, item.getWidth(), height);

            if (item.isSelected() || item.getModel().isArmed()) {

                g2.setColor(item.isSelected() ? LIGHT_GREEN : HOVER_COLOR);
                g2.fillRoundRect(0, 1, item.getWidth(), height - 2, 10, 10);
            }

            g2.setColor(item.isSelected() ? PRIMARY_COLOR : TEXT_COLOR);

            if (item.isSelected()) {

                int middle = height / 2;

                g2.setStroke(new BasicStroke(1.8f));
                g2.drawPolyline(
                        new int[]{10, 13, 19},
                        new int[]{middle, middle + 4, middle - 4},
                        3
                );
            }

            g2.setFont(item.getFont());

            FontMetrics metrics = g2.getFontMetrics();

            g2.drawString(
                    item.getText(),
                    28,
                    (height - metrics.getHeight()) / 2 + metrics.getAscent()
            );

            g2.dispose();
        }
    }

    /*
     * GENERAL HELPERS
     */

    private void disableHtml(JLabel label) {
        label.putClientProperty("html.disable", Boolean.TRUE);
    }

    // For text from the database. HTML must be switched off before
    // the text is set, otherwise "<html>..." would be rendered as HTML.

    private JLabel createPlainTextLabel(String text) {

        JLabel label = new JLabel();

        disableHtml(label);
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
