package controller;

import dao.SkillsAvailabilityDao;
import dao.VolunteerDao;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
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
import javax.swing.JRootPane;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.MenuSelectionManager;
import javax.swing.ScrollPaneConstants;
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
import javax.swing.plaf.basic.BasicSeparatorUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.text.JTextComponent;
import model.AvailabilityOption;
import model.Skill;
import model.SkillsAvailability;
import model.UserAccount;
import org.netbeans.lib.awtextra.AbsoluteConstraints;
import view.SkillsNAvaibality;

/**
 * Lets the signed-in volunteer manage only their own skills and availability.
 *
 * Every database call runs in one of the SwingWorker classes near the end of this file:
 * doInBackground() uses only the DAOs, and done() runs on the EDT and uses only Swing.
 */
public class SkillsAvailabilityController {

    private static final Logger LOGGER
            = Logger.getLogger(SkillsAvailabilityController.class.getName());

    private static final String CONTROLLER_PROPERTY = "resqdesk.controller";
    private static final String OTHER_SKILL_HINT = "Type another skill and press Enter";
    private static final String SEARCH_HINT = "Search...";
    private static final int MAX_SKILL_LENGTH = 100;

    private static final int MESSAGE_WIDTH = 310;
    private static final int TOOLTIP_WIDTH = 220;
    private static final int MESSAGE_NAME_LENGTH = 40;

    private static final int SKILLS_ROW_WIDTH = 430;
    private static final int SKILLS_ROW_HEIGHT = 45;
    private static final int SKILL_BUTTON_GAP = 10;
    private static final int SKILL_BUTTON_HEIGHT = 30;
    private static final int SKILL_BUTTON_MIN_WIDTH = 95;
    private static final int SKILL_BUTTON_PADDING = 50;

    private static final Color TEXT_COLOR = new Color(33, 33, 33);
    private static final Color FILTERS_COLOR = new Color(50, 60, 55);
    private static final Color HINT_COLOR = new Color(130, 140, 135);
    private static final Color INFO_COLOR = new Color(110, 120, 115);
    private static final Color SUCCESS_COLOR = new Color(27, 99, 56);
    private static final Color ERROR_COLOR = new Color(185, 28, 28);

    private static final Color PRIMARY_COLOR = new Color(0x195B40);
    private static final Color LIGHT_GREEN = new Color(0xDEF0D8);
    private static final Color GREEN_LINE = new Color(0x6D9E72);
    private static final Color LINE_COLOR = new Color(0xD1D5DB);
    private static final Color CARD_LINE_COLOR = new Color(0xDDE4DB);
    private static final Color FIELD_COLOR = new Color(0xFAFCF9);
    private static final Color HOVER_COLOR = new Color(0xEDF4EC);
    private static final Color DISABLED_COLOR = new Color(0xEEF1EE);
    private static final Color DISABLED_TEXT_COLOR = new Color(0x7A857E);
    private static final Color SIDEBAR_TEXT_COLOR = new Color(0x414B46);
    private static final Color BADGE_COLOR = new Color(0xEA2E2E);
    private static final String FONT_NAME = "Segoe UI";
    private static final int CARD_ARC = 18;
    private static final int CONTROL_ARC = 12;
    private static final int SIDEBAR_ICON_SIZE = 24;
    private static final int BADGE_HEIGHT = 18;
    /** The badge grows to the left from here, so it never reaches the avatar. */
    private static final int BADGE_RIGHT_LIMIT = 882;
    private static final int BADGE_LEFT = 856;
    private static final int BADGE_TOP = 11;
    private static final int MAX_SHOWN_COUNT = 99;
    /**
     * DEMONSTRATION VALUE ONLY, not a real number of unread notifications. It is shown only
     * while this screen runs alone, without ScreenLinks. With ScreenLinks it is never used,
     * not even when reading the real count fails.
     */
    private static final int DEMONSTRATION_COUNT = 3;
    private static final String TICK_PATH = "/images/Tick-Vector.png";
    private static final int TICK_WIDTH = 10;
    private static final int PILL_ARC = 30;

    private static final String NOT_REGISTERED_MESSAGE
            = "You do not have a volunteer profile yet. Ask a coordinator to register "
            + "you, then open this page again.";
    private static final String LOAD_FAILED_MESSAGE
            = "Your skills and availability could not be loaded. "
            + "Close this page and open it again.";
    private static final String STILL_SAVING_MESSAGE
            = "Your last changes are still being saved...";
    private static final String UNSAVED_MESSAGE
            = "You have unsaved changes. Click Save Changes to keep them.";
    private static final String SAVED_MESSAGE = "Your skills and availability were saved.";
    private static final String SAVE_FAILED_MESSAGE
            = "Your changes could not be saved. Please try again.";
    private static final String LATE_SAVE_FAILED_MESSAGE
            = "Your last changes could not be saved. Please choose them again.";
    private static final String REFRESH_FAILED_MESSAGE
            = "Your changes were saved, but the page could not be refreshed. "
            + "Close it and open it again.";
    private static final String MISSING_SKILL_MESSAGE
            = "\" is a standard skill, but its database record is missing. It cannot be "
            + "added as a custom skill. Ask the administrator to restore it.";
    private static final String NOT_IN_DATABASE_MESSAGE
            = "Not available, because the database has no record for it.";

    private final int volunteerUserId;
    private final SkillsNAvaibality view;
    private final VolunteerDao volunteerDAO;
    private final SkillsAvailabilityDao skillsDAO;
    /** The connection to the other modules, or null while they are not merged. */
    private final ScreenLinks screenLinks;

    /** Loaded once for all toggles. It is null when the image is missing. */
    private final Icon tickIcon = loadTickIcon();

    /** The buttons designed in NetBeans, by toKey() of the name each has in the database. */
    private final Map<String, JToggleButton> skillButtons = new LinkedHashMap<>();
    private final Map<String, JToggleButton> dayButtons = new LinkedHashMap<>();
    private final Map<String, JToggleButton> timeButtons = new LinkedHashMap<>();

    /** The database record behind each button. A button without a record stays disabled. */
    private final Map<String, SkillOption> skillOptions = new LinkedHashMap<>();
    private final Map<JToggleButton, AvailabilityOption> dayOptions = new LinkedHashMap<>();
    private final Map<JToggleButton, AvailabilityOption> timeOptions = new LinkedHashMap<>();

    /** Created by this controller at runtime. They are not in the NetBeans design. */
    private final JPanel pnlSkillsFlow;
    private final JLabel lblStatusMessage;
    private final JLabel lblSkillsEmpty;
    private final FieldPlaceholder otherSkillText;
    private final FieldPlaceholder searchText;

    /** Decides together with the search text which skill buttons are visible. */
    private SkillFilter skillFilter = SkillFilter.ALL;

    /** What the database holds for this volunteer, to recognise unsaved changes. */
    private SkillsAvailability savedSelections = new SkillsAvailability();
    /** Saved days and times that have no button here. Saving must not remove them. */
    private List<AvailabilityOption> daysWithoutButton = new ArrayList<>();
    private List<AvailabilityOption> timesWithoutButton = new ArrayList<>();

    /** A worker's answer is used only while its number is still the current one. */
    private int screenSession;
    private int loadRequest;
    private int badgeRequest;

    private boolean opening;
    private boolean profileReady;
    private boolean saving;
    /** Why the page is locked for the signed-in user, or null. */
    private String pageRefusal;
    /** The result of a save that finished after its screen was closed, or null. */
    private String lateMessage;
    private Color lateColor;

    /** For use without the other modules: hidden badge, no navigation. */
    public SkillsAvailabilityController(int volunteerUserId, SkillsNAvaibality view,
                                        VolunteerDao volunteerDAO,
                                        SkillsAvailabilityDao skillsDAO) {
        this(volunteerUserId, view, volunteerDAO, skillsDAO, null);
    }

    /**
     * Creates the runtime components first and then connects every listener once. It must
     * run on the EDT because it changes Swing components. It does not use the database.
     */
    public SkillsAvailabilityController(int volunteerUserId, SkillsNAvaibality view,
                                        VolunteerDao volunteerDAO,
                                        SkillsAvailabilityDao skillsDAO,
                                        ScreenLinks screenLinks) {
        // Step 1: check everything before the View is changed.
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException(
                    "Create this controller on the Event Dispatch Thread.");
        }
        if (volunteerUserId <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be a positive number, but was: " + volunteerUserId);
        }
        this.volunteerUserId = volunteerUserId;
        this.view = Objects.requireNonNull(view, "view");
        this.volunteerDAO = Objects.requireNonNull(volunteerDAO, "volunteerDAO");
        this.skillsDAO = Objects.requireNonNull(skillsDAO, "skillsDAO");
        this.screenLinks = screenLinks;
        claimView();

        // Step 2: create and prepare everything the listeners use.
        collectDesignedButtons();
        lblSkillsEmpty = createSkillsEmptyLabel();
        pnlSkillsFlow = createSkillsArea();
        lblStatusMessage = createStatusMessageLabel();
        otherSkillText = new FieldPlaceholder(view.getOtherSkillField(), OTHER_SKILL_HINT);
        searchText = new FieldPlaceholder(view.getSearchField(), SEARCH_HINT);
        // The window's X button goes through close(), like every other way of closing.
        view.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        styleTopBar();
        styleSidebar(view.getSkillsNavigationButton());
        styleCards();
        view.getUserNameLabel().putClientProperty("html.disable", Boolean.TRUE);
        applySkillFilter();
        updateControls();

        // Step 3: connect one named listener to each button and field.
        view.addSaveListener(new SaveListener());
        view.addOtherSkillListener(new OtherSkillListener());
        view.addOtherSkillFocusListener(otherSkillText);
        view.addWindowListener(new CloseWindowListener());

        view.addSearchListener(new SearchListener());
        view.addSearchEnterListener(new SearchEnterListener());
        view.addSearchFocusListener(searchText);
        view.addSearchIconListener(new SearchIconListener());
        view.addFilterListener(new FilterListener());
        view.addFiltersIconListener(new FiltersIconListener());

        view.addBellListener(new BellListener());
        view.addHomeListener(new HomeListener());
        view.addSkillsNavigationListener(new SkillsNavigationListener());
        view.addNotificationsListener(new NotificationsListener());
        view.addProfileSettingsListener(new ProfileSettingsListener());
        view.addLogOutListener(new LogOutListener());

        view.addFirstAidListener(new FirstAidListener());
        view.addDrivingListener(new DrivingListener());
        view.addCookingListener(new CookingListener());
        view.addRescueListener(new RescueListener());
        view.addCounsellingListener(new CounsellingListener());
        view.addMedicalSupportListener(new MedicalSupportListener());
        view.addTranslationListener(new TranslationListener());
        view.addLogisticsListener(new LogisticsListener());
        view.addConstructionListener(new ConstructionListener());
        view.addCommunicationListener(new CommunicationListener());

        view.addMondayListener(new MondayListener());
        view.addTuesdayListener(new TuesdayListener());
        view.addWednesdayListener(new WednesdayListener());
        view.addThursdayListener(new ThursdayListener());
        view.addFridayListener(new FridayListener());
        view.addSaturdayListener(new SaturdayListener());
        view.addSundayListener(new SundayListener());

        view.addMorningListener(new MorningListener());
        view.addAfternoonListener(new AfternoonListener());
        view.addEveningListener(new EveningListener());
        view.addNightListener(new NightListener());
    }

    // ----- Window -----

    /** Checks the role in the database first. The window is shown only if the check passes. */
    public void open() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::open);
            return;
        }
        if (opening) {
            return;
        }
        if (view.isVisible()) {
            view.toFront();
            return;
        }

        ignorePendingAnswers();
        opening = true;
        new OpenTask(screenSession).execute();
    }

    /** Closes the window. A save that is already running still finishes. */
    public void close() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::close);
            return;
        }

        ignorePendingAnswers();
        view.setVisible(false);
        disposeIfIdle();
    }

    /** Makes every answer that is still on its way too old to change the screen. */
    private void ignorePendingAnswers() {
        screenSession++;
        loadRequest++;
        badgeRequest++;
        opening = false;
    }

    /** Waits for a running save, because Java may exit when the last window is gone. */
    private void disposeIfIdle() {
        if (!saving && !view.isVisible()) {
            view.dispose();
        }
    }

    private void showScreen(UserAccount account) {
        view.setAvatarText(DisplayText.initials(account.getFullName()));
        view.setUserName(account.getFullName());
        view.setUserRole(account.getRole());
        view.getUserNameLabel().setToolTipText(
                DisplayText.wrapped(account.getFullName(), TOOLTIP_WIDTH));

        pageRefusal = null;
        hideUnreadCount();
        refreshUnreadCount();

        if (saving) {
            // keepLateResult() loads the page as soon as the save has finished.
            clearPage();
            showMessage(STILL_SAVING_MESSAGE, INFO_COLOR);
        } else {
            loadSelections();
        }

        view.setLocationRelativeTo(null);
        view.setVisible(true);
        clearFirstFocus();
    }

    /** Frees the window that was never shown, otherwise Java would keep running unseen. */
    private void showOpenError(String message) {
        disposeIfIdle();
        JOptionPane.showMessageDialog(null, message, "ResQDesk", JOptionPane.ERROR_MESSAGE);
    }

    // ----- Styling: top bar, sidebar and cards -----

    private void styleTopBar() {
        JPanel topBar = view.getTopBarPanel();
        styleField(view.getSearchField(), new Insets(6, 36, 6, 10));

        JButton filtersButton = view.getFiltersButton();
        place(topBar, filtersButton, 374, 14, 94, 36);
        styleButton(filtersButton, Color.WHITE, LINE_COLOR, new Insets(0, 34, 0, 8));
        for (Component component : topBar.getComponents()) {
            // The icon has no name of its own here: it is the label inside the button.
            if (component instanceof JLabel
                    && filtersButton.getBounds().contains(component.getBounds())) {
                place(topBar, component, 386, 23, 18, 18);
            }
        }

        JButton bell = view.getNotificationsButton();
        styleButton(bell, Color.WHITE, null, new Insets(0, 0, 0, 0));
        bell.setToolTipText("Notifications");

        JLabel avatar = view.getAvatarLabel();
        avatar.setUI(new RoundedLabelUI(GREEN_LINE));
        avatar.setOpaque(false);
        avatar.setBackground(LIGHT_GREEN);
        avatar.setForeground(PRIMARY_COLOR);

        JLabel badge = view.getBadgeCountLabel();
        badge.setUI(new RoundedLabelUI(null));
        badge.setOpaque(false);
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.setVisible(false);

        place(topBar, view.getUserNameLabel(), 930, 14, 124, 18);
        place(topBar, view.getUserRoleLabel(), 930, 32, 124, 16);
    }

    /** The active item belongs to this screen. It does not depend on the last click. */
    private void styleSidebar(JToggleButton activeItem) {
        JPanel sidebar = view.getSidebarPanel();
        for (Component component : sidebar.getComponents()) {
            if (component instanceof JToggleButton) {
                JToggleButton item = (JToggleButton) component;
                boolean active = item == activeItem;
                item.setFont(new Font(FONT_NAME, active ? Font.BOLD : Font.PLAIN, 13));
                item.setForeground(active ? Color.WHITE : SIDEBAR_TEXT_COLOR);
                item.setHorizontalAlignment(SwingConstants.LEFT);
                styleButton(item, active ? PRIMARY_COLOR : Color.WHITE, null,
                        new Insets(0, 46, 0, 6));
                item.setSelected(active);
                styleSidebarIcon(sidebar, item, active);
            } else if (component instanceof JSeparator) {
                ((JSeparator) component).setUI(new BasicSeparatorUI());
                component.setForeground(CARD_LINE_COLOR);
                component.setBackground(Color.WHITE);
            }
        }
    }

    /** Puts the icon of an item in the same column as all other icons, white when active. */
    private void styleSidebarIcon(JPanel sidebar, JToggleButton item, boolean active) {
        for (Component component : sidebar.getComponents()) {
            int middle = component.getY() + component.getHeight() / 2;
            if (component instanceof JLabel && middle > item.getY()
                    && middle < item.getY() + item.getHeight()) {
                JLabel iconLabel = (JLabel) component;
                iconLabel.setText(null);
                iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
                iconLabel.setIcon(fitIcon(iconLabel.getIcon(), active));
                place(sidebar, iconLabel, item.getX() + 13,
                        item.getY() + (item.getHeight() - SIDEBAR_ICON_SIZE) / 2,
                        SIDEBAR_ICON_SIZE, SIDEBAR_ICON_SIZE);
            }
        }
    }

    /** The original icon, made smaller if it is too big, and white for the active item. */
    private static Icon fitIcon(Icon original, boolean white) {
        if (original == null || original.getIconWidth() <= 0 || original.getIconHeight() <= 0) {
            return original;
        }
        double scale = Math.min(1.0, (double) SIDEBAR_ICON_SIZE
                / Math.max(original.getIconWidth(), original.getIconHeight()));
        if (!white && scale == 1.0) {
            return original;
        }

        int width = Math.max(1, (int) Math.round(original.getIconWidth() * scale));
        int height = Math.max(1, (int) Math.round(original.getIconHeight() * scale));
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        AffineTransform normal = graphics.getTransform();
        graphics.scale(scale, scale);
        original.paintIcon(null, graphics, 0, 0);
        if (white) {
            // SrcAtop changes only the pixels of the icon and keeps their transparency.
            graphics.setTransform(normal);
            graphics.setComposite(AlphaComposite.SrcAtop);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
        }
        graphics.dispose();
        return new ImageIcon(image);
    }

    private void styleCard(JPanel card) {
        card.setBackground(Color.WHITE);
        card.setBorder(new RoundedBorder(CARD_LINE_COLOR, CARD_ARC, new Insets(0, 0, 0, 0)));
    }

    /** Without its own UI, Nimbus would paint a grey edge around the white popup. */
    private static void stylePopup(JPopupMenu popup) {
        popup.setUI(new BasicPopupMenuUI());
        popup.setBackground(Color.WHITE);
        popup.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE_COLOR),
                BorderFactory.createEmptyBorder(6, 6, 6, 6)));
    }

    /** No button should look chosen before the user has done anything. */
    private void clearFirstFocus() {
        view.getRootPane().setFocusable(true);
        view.getRootPane().requestFocusInWindow();
    }

    /** padding is the space between the edge of the button and its text. */
    private static void styleButton(AbstractButton button, Color background, Color line,
                                    Insets padding) {
        changeUI(button, new RoundedButtonUI(line, CONTROL_ARC));
        button.setBackground(background);
        button.setBorder(BorderFactory.createEmptyBorder(
                padding.top, padding.left, padding.bottom, padding.right));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private static void stylePrimaryButton(AbstractButton button) {
        styleButton(button, PRIMARY_COLOR, null, new Insets(8, 18, 8, 18));
        button.setForeground(Color.WHITE);
    }

    private static void styleField(JTextField field, Insets padding) {
        changeUI(field, new RoundedFieldUI());
        field.setOpaque(false);
        field.setBackground(FIELD_COLOR);
        field.setCaretColor(TEXT_COLOR);
        field.setDisabledTextColor(DISABLED_TEXT_COLOR);
        field.setSelectionColor(LIGHT_GREEN);
        field.setSelectedTextColor(TEXT_COLOR);
        field.setBorder(new RoundedBorder(LINE_COLOR, CONTROL_ARC, padding));
    }

    /** Nimbus keeps the keyboard actions in its own UI, so they are copied to the new one. */
    private static void changeUI(JComponent component, ComponentUI ui) {
        InputMap keys = SwingUtilities.getUIInputMap(component, JComponent.WHEN_FOCUSED);
        if (component instanceof AbstractButton) {
            ((AbstractButton) component).setUI((ButtonUI) ui);
        } else {
            ((JTextField) component).setUI((TextUI) ui);
        }
        if (SwingUtilities.getUIInputMap(component, JComponent.WHEN_FOCUSED) == null) {
            SwingUtilities.replaceUIInputMap(component, JComponent.WHEN_FOCUSED, keys);
        }
    }

    /** Changes a position at runtime. The order in which components overlap stays the same. */
    private static void place(JPanel panel, Component component, int x, int y,
                              int width, int height) {
        ((LayoutManager2) panel.getLayout()).addLayoutComponent(
                component, new AbsoluteConstraints(x, y, width, height));
        component.setBounds(x, y, width, height);
        panel.revalidate();
    }

    // ----- Notification badge and navigation -----

    /**
     * A locked screen shows no count and never asks for it. Opening it again checks the role
     * again.
     */
    private void refreshUnreadCount() {
        if (pageRefusal != null) {
            return;
        }

        if (screenLinks == null) {
            showUnreadCount(DEMONSTRATION_COUNT);
            // The tooltip must not claim that these are real unread notifications.
            view.getNotificationsButton().setToolTipText("Notifications");
        } else {
            badgeRequest++;
            new UnreadCountTask(badgeRequest).execute();
        }
    }

    /**
     * Zero hides the badge. count is null when it could not be read. Then the badge shows a
     * question mark, because a hidden badge would claim that nothing is unread.
     */
    private void showUnreadCount(Integer count) {
        JLabel badge = view.getBadgeCountLabel();
        String text = count == null ? "?"
                : count > MAX_SHOWN_COUNT ? MAX_SHOWN_COUNT + "+" : String.valueOf(count);
        int textWidth = badge.getFontMetrics(badge.getFont()).stringWidth(text);
        int width = Math.max(BADGE_HEIGHT, textWidth + 10);
        if (text.length() == 1) {
            width = BADGE_HEIGHT;
        }

        badge.setText(text);
        badge.setBackground(count == null ? DISABLED_TEXT_COLOR : BADGE_COLOR);
        view.getNotificationsButton().setToolTipText(count == null
                ? "The number of unread notifications could not be read."
                : "Notifications: " + count + " unread");
        place(view.getTopBarPanel(), badge, Math.min(BADGE_LEFT, BADGE_RIGHT_LIMIT - width),
                BADGE_TOP, width, BADGE_HEIGHT);
        badge.setVisible(count == null || count > 0);
    }

    /** Without a number and without a claim. An answer that is still on its way is ignored. */
    private void hideUnreadCount() {
        badgeRequest++;
        view.getBadgeCountLabel().setVisible(false);
        view.getNotificationsButton().setToolTipText("Notifications");
    }

    /** A destination that is not available yet does nothing. This screen simply stays open. */
    private void openScreen(ScreenLinks.Screen screen) {
        styleSidebarSelection();
        if (screenLinks != null) {
            screenLinks.openScreen(
                    screen, volunteerUserId, new ReturnCallback(screenSession));
        }
    }

    /** A click on a sidebar item selects it. Only the item of this screen stays selected. */
    private void styleSidebarSelection() {
        for (Component component : view.getSidebarPanel().getComponents()) {
            if (component instanceof JToggleButton) {
                ((JToggleButton) component).setSelected(
                        component == view.getSkillsNavigationButton());
            }
        }
    }

    /**
     * The other screen runs this when the user comes back, for example from Notifications. It
     * belongs to one opening of this screen. After close() it does nothing any more.
     */
    private class ReturnCallback implements Runnable {

        private final int session;

        ReturnCallback(int session) {
            this.session = session;
        }

        @Override
        public void run() {
            if (!SwingUtilities.isEventDispatchThread()) {
                SwingUtilities.invokeLater(this);
            } else if (session == screenSession && view.isVisible()) {
                refreshUnreadCount();
            }
        }
    }

    // ----- Styling: this screen -----

    private void styleCards() {
        JPanel skillsCard = view.getMySkillsPanel();
        JPanel availabilityCard = view.getMyAvailabilityPanel();
        styleCard(skillsCard);
        styleCard(availabilityCard);
        styleCardLabels(skillsCard);
        styleCardLabels(availabilityCard);

        for (JToggleButton button : skillButtons.values()) {
            styleToggle(button);
        }
        for (JToggleButton button : dayButtons.values()) {
            styleToggle(button);
        }
        for (JToggleButton button : timeButtons.values()) {
            styleToggle(button);
        }
        styleField(view.getOtherSkillField(), new Insets(6, 14, 6, 14));
        stylePrimaryButton(view.getSaveChangesButton());
    }

    /** Some designed texts start with a tab, which would move them to the right. */
    private void styleCardLabels(JPanel card) {
        for (Component component : card.getComponents()) {
            if (component instanceof JLabel) {
                JLabel label = (JLabel) component;
                label.setFont(new Font(
                        FONT_NAME, label.getFont().getStyle(), label.getFont().getSize()));
                label.setText(label.getText() == null ? "" : label.getText().trim());
            }
        }
    }

    /** The look follows the selection of the button, so it can never be out of date. */
    private void styleToggle(JToggleButton button) {
        button.setFont(new Font(FONT_NAME, Font.PLAIN, 13));
        changeUI(button, new ToggleUI(tickIcon));
        button.setBackground(Color.WHITE);
        button.setForeground(TEXT_COLOR);
        button.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** Without the image the selected colors still show the selection. */
    private static Icon loadTickIcon() {
        URL url = SkillsAvailabilityController.class.getResource(TICK_PATH);
        ImageIcon image = url == null ? null : new ImageIcon(url);
        if (image == null || image.getIconWidth() <= 0) {
            LOGGER.log(Level.WARNING, "Image not found: {0}", TICK_PATH);
            return null;
        }
        return new TickIcon(image.getImage(), image.getIconWidth(), image.getIconHeight());
    }

    // ----- Runtime components -----

    /**
     * A second controller for the same View would connect every listener twice. The mark is
     * only a flag, because this controller is not complete yet while its constructor runs.
     */
    private void claimView() {
        JRootPane rootPane = view.getRootPane();
        if (rootPane.getClientProperty(CONTROLLER_PROPERTY) != null) {
            throw new IllegalStateException("This View already has a controller.");
        }
        rootPane.putClientProperty(CONTROLLER_PROPERTY, Boolean.TRUE);
    }

    private void collectDesignedButtons() {
        skillButtons.put(toKey("First Aid"), view.getFirstAidButton());
        skillButtons.put(toKey("Driving"), view.getDrivingButton());
        skillButtons.put(toKey("Cooking"), view.getCookingButton());
        skillButtons.put(toKey("Rescue"), view.getRescueButton());
        skillButtons.put(toKey("Counselling"), view.getCounsellingButton());
        skillButtons.put(toKey("Medical Support"), view.getMedicalSupportButton());
        skillButtons.put(toKey("Translation"), view.getTranslationButton());
        skillButtons.put(toKey("Logistics"), view.getLogisticsButton());
        skillButtons.put(toKey("Construction"), view.getConstructionButton());
        skillButtons.put(toKey("Communication"), view.getCommunicationButton());

        dayButtons.put(toKey("Monday"), view.getMondayButton());
        dayButtons.put(toKey("Tuesday"), view.getTuesdayButton());
        dayButtons.put(toKey("Wednesday"), view.getWednesdayButton());
        dayButtons.put(toKey("Thursday"), view.getThursdayButton());
        dayButtons.put(toKey("Friday"), view.getFridayButton());
        dayButtons.put(toKey("Saturday"), view.getSaturdayButton());
        dayButtons.put(toKey("Sunday"), view.getSundayButton());

        timeButtons.put(toKey("Morning"), view.getMorningButton());
        timeButtons.put(toKey("Afternoon"), view.getAfternoonButton());
        timeButtons.put(toKey("Evening"), view.getEveningButton());
        timeButtons.put(toKey("Night"), view.getNightButton());
    }

    /** Moves the skill buttons into a panel that scrolls when there are many skills. */
    private JPanel createSkillsArea() {
        JPanel flowPanel = new JPanel(null);
        flowPanel.setBackground(Color.WHITE);
        for (JToggleButton button : skillButtons.values()) {
            button.setPreferredSize(button.getSize());
            flowPanel.add(button);
        }

        JScrollPane scrollPane = new JScrollPane(flowPanel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.getVerticalScrollBar().setUnitIncrement(SKILLS_ROW_HEIGHT);
        styleScrollBar(scrollPane);

        JPanel skillsCard = view.getMySkillsPanel();
        skillsCard.add(scrollPane, new AbsoluteConstraints(20, 100, 448, 218));
        skillsCard.revalidate();
        skillsCard.repaint();
        return flowPanel;
    }

    /** Lies above the empty skills area, so the Other Skills field below stays usable. */
    private JLabel createSkillsEmptyLabel() {
        JLabel label = new JLabel();
        label.setFont(new Font(FONT_NAME, Font.PLAIN, 13));
        label.setForeground(INFO_COLOR);
        label.setVisible(false);

        JPanel skillsCard = view.getMySkillsPanel();
        skillsCard.add(label, new AbsoluteConstraints(20, 100, 430, 30));
        return label;
    }

    private JLabel createStatusMessageLabel() {
        JLabel label = new JLabel();
        label.setFont(new Font(FONT_NAME, Font.PLAIN, 12));
        label.setVerticalAlignment(SwingConstants.BOTTOM);

        JPanel availabilityCard = view.getMyAvailabilityPanel();
        availabilityCard.add(label, new AbsoluteConstraints(20, 325, 430, 55));
        availabilityCard.revalidate();
        availabilityCard.repaint();
        return label;
    }

    /** A long name ends in "..." on its button. The tooltip always has the full name. */
    private JToggleButton createSkillButton(Skill skill) {
        String name = skill.getSkillName();
        JToggleButton button = new JToggleButton();
        button.putClientProperty("html.disable", Boolean.TRUE);
        button.setText(name);
        button.setToolTipText(DisplayText.wrapped(name, TOOLTIP_WIDTH));
        styleToggle(button);

        int textWidth = button.getFontMetrics(button.getFont()).stringWidth(name);
        int width = Math.max(SKILL_BUTTON_MIN_WIDTH, textWidth + SKILL_BUTTON_PADDING);
        button.setPreferredSize(new Dimension(width, SKILL_BUTTON_HEIGHT));

        if (skill.isPredefined()) {
            button.addActionListener(new PredefinedSkillToggleListener());
        } else {
            button.addActionListener(new CustomSkillToggleListener(name));
        }
        return button;
    }

    /**
     * Places the visible buttons left to right and starts a new row when one does not fit.
     * No button gets wider than a row, however long its name is.
     */
    private void arrangeSkillButtons() {
        int x = 0;
        int y = 0;

        for (Component button : pnlSkillsFlow.getComponents()) {
            if (!button.isVisible()) {
                continue;
            }
            int width = Math.min(button.getPreferredSize().width, SKILLS_ROW_WIDTH);
            if (x > 0 && x + width > SKILLS_ROW_WIDTH) {
                x = 0;
                y += SKILLS_ROW_HEIGHT;
            }
            button.setBounds(x, y, width, SKILL_BUTTON_HEIGHT);
            x += width + SKILL_BUTTON_GAP;
        }

        pnlSkillsFlow.setPreferredSize(
                new Dimension(SKILLS_ROW_WIDTH, y + SKILL_BUTTON_HEIGHT));
        pnlSkillsFlow.revalidate();
        pnlSkillsFlow.repaint();
    }

    private void scrollToSkillButton(JToggleButton button) {
        view.getMySkillsPanel().validate();
        pnlSkillsFlow.scrollRectToVisible(button.getBounds());
    }

    // ----- Loading -----

    private void loadSelections() {
        clearPage();
        showMessage("Loading your skills and availability...", INFO_COLOR);
        loadRequest++;
        new LoadSelectionsTask(loadRequest).execute();
    }

    /** Empties and locks the page, so nothing from an earlier opening stays on it. */
    private void clearPage() {
        profileReady = false;
        removeSkillOptions(false);
        dayOptions.clear();
        timeOptions.clear();
        deselectAll(skillButtons);
        deselectAll(dayButtons);
        deselectAll(timeButtons);

        daysWithoutButton = new ArrayList<>();
        timesWithoutButton = new ArrayList<>();
        savedSelections = new SkillsAvailability();
        otherSkillText.setValue("");
        searchText.setValue("");
        MenuSelectionManager.defaultManager().clearSelectedPath();
        chooseSkillFilter(SkillFilter.ALL);
        updateAvailabilitySummary();
        updateControls();
    }

    /** Removes the volunteer's data from the page and locks it until it is opened again. */
    private void refuseAccess(String message) {
        loadRequest++;
        pageRefusal = message;
        hideUnreadCount();
        clearPage();
        showMessage(message, ERROR_COLOR);
    }

    /** Keeps the result of a save that finished while the screen was closed. */
    private void refuseAccessAfterSave(String refusal) {
        refuseAccess(lateMessage == null || lateMessage.contains(refusal)
                ? refusal : lateMessage + " " + refusal);
        lateMessage = null;
    }

    private void deselectAll(Map<String, JToggleButton> buttons) {
        for (JToggleButton button : buttons.values()) {
            button.setSelected(false);
        }
    }

    private void showLoadedPage(PageData data) {
        if (data.refusal != null) {
            refuseAccessAfterSave(data.refusal);
            return;
        }

        for (Skill skill : data.predefinedSkills) {
            addSkillOption(skill);
        }
        matchOptions(data.days, dayButtons, dayOptions);
        matchOptions(data.times, timeButtons, timeOptions);

        profileReady = true;
        if (pageRefusal != null) {
            pageRefusal = null;
            refreshUnreadCount();
        }
        showSelections(data.selections);
        showLoadedMessage();
    }

    /** Days and times are matched the same way as skills: letter case does not matter. */
    private void matchOptions(List<AvailabilityOption> options,
                              Map<String, JToggleButton> buttons,
                              Map<JToggleButton, AvailabilityOption> matches) {
        for (AvailabilityOption option : options) {
            JToggleButton button = buttons.get(toKey(option.getOptionName()));
            if (button != null) {
                matches.put(button, option);
            }
        }
    }

    private void showLoadedMessage() {
        List<String> missing = getMissingOptions();
        if (!missing.isEmpty()) {
            LOGGER.log(Level.WARNING, "No database record for: {0}", missing);
        }

        if (lateMessage != null) {
            showMessage(lateMessage, lateColor);
            lateMessage = null;
        } else if (!missing.isEmpty()) {
            showMessage("Not available, because the database has no record for: "
                    + DisplayText.shortList(missing, 6), ERROR_COLOR);
        } else {
            showMessage("", INFO_COLOR);
        }
    }

    private List<String> getMissingOptions() {
        List<String> missing = new ArrayList<>();
        for (Map.Entry<String, JToggleButton> entry : skillButtons.entrySet()) {
            if (!hasPredefinedRecord(entry.getKey())) {
                missing.add(entry.getValue().getText());
            }
        }
        addMissing(dayButtons, dayOptions, missing);
        addMissing(timeButtons, timeOptions, missing);
        return missing;
    }

    private void addMissing(Map<String, JToggleButton> buttons,
                            Map<JToggleButton, AvailabilityOption> options,
                            List<String> missing) {
        for (JToggleButton button : buttons.values()) {
            if (!options.containsKey(button)) {
                missing.add(button.getText());
            }
        }
    }

    // ----- Showing what is saved -----

    private void showSelections(SkillsAvailability selections) {
        removeSkillOptions(true);
        for (SkillOption option : skillOptions.values()) {
            option.button.setSelected(false);
        }
        for (Skill skill : selections.getSkills()) {
            SkillOption option = skillOptions.get(toKey(skill.getSkillName()));
            if (option == null) {
                option = addSkillOption(skill);
            }
            option.button.setSelected(true);
        }

        daysWithoutButton = selectSaved(dayOptions, selections.getDays());
        timesWithoutButton = selectSaved(timeOptions, selections.getTimes());
        savedSelections = selections;
        applySkillFilter();
        updateAvailabilitySummary();
        updateControls();
    }

    /** Selects the saved options and returns the saved ones that have no button. */
    private List<AvailabilityOption> selectSaved(
            Map<JToggleButton, AvailabilityOption> options, List<AvailabilityOption> saved) {
        Set<Integer> savedIds = toIds(saved);
        Set<Integer> shownIds = new HashSet<>();
        for (Map.Entry<JToggleButton, AvailabilityOption> entry : options.entrySet()) {
            int optionId = entry.getValue().getOptionId();
            entry.getKey().setSelected(savedIds.contains(optionId));
            shownIds.add(optionId);
        }

        List<AvailabilityOption> withoutButton = new ArrayList<>();
        for (AvailabilityOption option : saved) {
            if (!shownIds.contains(option.getOptionId())) {
                withoutButton.add(option);
            }
        }
        return withoutButton;
    }

    // ----- Skill options -----

    /**
     * A designed button belongs to a predefined skill only. Every other skill gets a button
     * of its own, also a saved custom skill that has the name of a designed button.
     */
    private SkillOption addSkillOption(Skill skill) {
        String key = toKey(skill.getSkillName());
        JToggleButton designedButton = skillButtons.get(key);
        SkillOption option;

        if (designedButton != null && skill.isPredefined()) {
            option = new SkillOption(skill, designedButton, false);
        } else {
            option = new SkillOption(skill, createSkillButton(skill), true);
            pnlSkillsFlow.add(option.button);
        }
        skillOptions.put(key, option);
        return option;
    }

    /** True when the designed button with this key has its predefined skill in the database. */
    private boolean hasPredefinedRecord(String key) {
        SkillOption option = skillOptions.get(key);
        return option != null && option.skill.isPredefined();
    }

    private void removeSkillOptions(boolean customOnly) {
        for (SkillOption option : new ArrayList<>(skillOptions.values())) {
            if (customOnly && option.skill.isPredefined()) {
                continue;
            }
            if (option.addedAtRuntime) {
                pnlSkillsFlow.remove(option.button);
            } else {
                option.button.setSelected(false);
            }
            skillOptions.remove(toKey(option.skill.getSkillName()));
        }
    }

    /**
     * There are four cases: a predefined or custom skill that is already on the page is
     * selected, a designed skill without its predefined record is refused, and any other
     * name becomes a new custom skill.
     */
    private void addOtherSkill() {
        if (!profileReady || saving) {
            return;
        }

        String name = otherSkillText.getValue().replaceAll("\\s+", " ");

        if (name.isEmpty() || name.equalsIgnoreCase(OTHER_SKILL_HINT)) {
            showMessage("Type a skill first, then press Enter.", ERROR_COLOR);
            return;
        }
        if (name.codePointCount(0, name.length()) > MAX_SKILL_LENGTH) {
            showMessage("A skill can have at most " + MAX_SKILL_LENGTH + " characters.",
                    ERROR_COLOR);
            return;
        }

        String key = toKey(name);
        SkillOption option = skillOptions.get(key);
        if (option == null && skillButtons.containsKey(key)) {
            showMessage("\"" + skillButtons.get(key).getText() + MISSING_SKILL_MESSAGE,
                    ERROR_COLOR);
            return;
        }

        String shortName = DisplayText.shorten(name, MESSAGE_NAME_LENGTH);
        String message;

        if (option == null) {
            option = addSkillOption(new Skill(name, false));
            updateControls();
            message = "\"" + shortName + "\" was added. Click Save Changes to keep it.";
        } else {
            message = "\"" + shortName + "\" is already in the list, so it was selected.";
        }

        option.button.setSelected(true);
        applySkillFilter();
        if (option.button.isVisible()) {
            scrollToSkillButton(option.button);
        } else {
            message += " It is hidden by your search or filter.";
        }
        otherSkillText.setValue("");
        showMessage(message, INFO_COLOR);
    }

    /** The database ignores letter case in skill names, so the page does the same. */
    private static String toKey(String name) {
        return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    // ----- Search and filter: they change only which skill buttons are visible -----

    private void chooseSkillFilter(SkillFilter filter) {
        skillFilter = filter;
        boolean active = filter != SkillFilter.ALL;

        JButton filtersButton = view.getFiltersButton();
        filtersButton.setForeground(active ? SUCCESS_COLOR : FILTERS_COLOR);
        filtersButton.setBackground(active ? LIGHT_GREEN : Color.WHITE);
        filtersButton.setToolTipText(active ? "Showing: " + filter.label : null);
        applySkillFilter();
    }

    /** Hiding a button never changes its selection, and saving reads hidden buttons too. */
    private void applySkillFilter() {
        String query = toKey(searchText.getValue());
        boolean anyVisible = false;

        for (Map.Entry<String, JToggleButton> entry : skillButtons.entrySet()) {
            boolean visible = entry.getKey().contains(query)
                    && matchesFilter(entry.getValue(), false,
                            hasPredefinedRecord(entry.getKey()));
            entry.getValue().setVisible(visible);
            anyVisible |= visible;
        }
        for (Map.Entry<String, SkillOption> entry : skillOptions.entrySet()) {
            SkillOption option = entry.getValue();
            if (option.addedAtRuntime) {
                boolean visible = entry.getKey().contains(query)
                        && matchesFilter(option.button, !option.skill.isPredefined(), true);
                option.button.setVisible(visible);
                anyVisible |= visible;
            }
        }

        arrangeSkillButtons();
        lblSkillsEmpty.setText(getSkillsEmptyMessage(!query.isEmpty()));
        lblSkillsEmpty.setVisible(!anyVisible);
    }

    /** A designed button without a database record cannot be chosen, so only All shows it. */
    private boolean matchesFilter(JToggleButton button, boolean custom, boolean inDatabase) {
        switch (skillFilter) {
            case SELECTED:
                return button.isSelected();
            case UNSELECTED:
                return !button.isSelected() && inDatabase;
            case CUSTOM:
                return custom;
            default:
                return true;
        }
    }

    private String getSkillsEmptyMessage(boolean searching) {
        if (searching) {
            return skillFilter == SkillFilter.ALL
                    ? "No skills match your search."
                    : "No skills match your search and the filter \"" + skillFilter.label
                    + "\".";
        }
        switch (skillFilter) {
            case SELECTED:
                return "You have not selected any skills.";
            case UNSELECTED:
                return "You have selected every skill.";
            default:
                return "You have not added any skills of your own.";
        }
    }

    private void focusSearchField() {
        view.getSearchField().requestFocusInWindow();
    }

    private void showFiltersPopup() {
        JButton anchor = view.getFiltersButton();
        if (!anchor.isEnabled()) {
            return;
        }

        JPopupMenu popup = new JPopupMenu();
        stylePopup(popup);
        ButtonGroup group = new ButtonGroup();
        for (SkillFilter filter : SkillFilter.values()) {
            JRadioButtonMenuItem item
                    = new JRadioButtonMenuItem(filter.label, filter == skillFilter);
            item.setUI(new FilterItemUI(tickIcon));
            item.setFont(new Font(FONT_NAME, Font.PLAIN, 13));
            item.addActionListener(new SkillFilterListener(filter));
            group.add(item);
            popup.add(item);
        }
        popup.show(anchor, 0, anchor.getHeight());
    }

    // ----- Toggle actions -----

    private void skillToggled() {
        applySkillFilter();
        showUnsavedChanges();
    }

    private void customSkillToggled(String skillName) {
        applySkillFilter();
        SkillOption option = skillOptions.get(toKey(skillName));
        if (option != null && !option.button.isSelected()) {
            showMessage("\"" + DisplayText.shorten(skillName, MESSAGE_NAME_LENGTH)
                    + "\" will not be in your skills after you save.", INFO_COLOR);
        } else {
            showUnsavedChanges();
        }
    }

    private void availabilityToggled() {
        updateAvailabilitySummary();
        showUnsavedChanges();
    }

    private void showUnsavedChanges() {
        showMessage(hasUnsavedChanges() ? UNSAVED_MESSAGE : "", INFO_COLOR);
    }

    private boolean hasUnsavedChanges() {
        SkillsAvailability current = collectSelections();
        return !toKeys(current.getSkills()).equals(toKeys(savedSelections.getSkills()))
                || !toIds(current.getDays()).equals(toIds(savedSelections.getDays()))
                || !toIds(current.getTimes()).equals(toIds(savedSelections.getTimes()));
    }

    private Set<String> toKeys(List<Skill> skills) {
        Set<String> keys = new HashSet<>();
        for (Skill skill : skills) {
            keys.add(toKey(skill.getSkillName()));
        }
        return keys;
    }

    private Set<Integer> toIds(List<AvailabilityOption> options) {
        Set<Integer> ids = new HashSet<>();
        for (AvailabilityOption option : options) {
            ids.add(option.getOptionId());
        }
        return ids;
    }

    // ----- Saving -----

    private void saveChanges() {
        if (!profileReady || saving) {
            return;
        }

        String unfinishedSkill = otherSkillText.getValue();
        if (!unfinishedSkill.isEmpty()) {
            showMessage("Press Enter to add \""
                    + DisplayText.shorten(unfinishedSkill, MESSAGE_NAME_LENGTH)
                    + "\" or clear the Other Skills box, then save.", ERROR_COLOR);
            view.getOtherSkillField().requestFocusInWindow();
            return;
        }

        saving = true;
        updateControls();
        showMessage("Saving...", INFO_COLOR);
        new SaveTask(screenSession, collectSelections()).execute();
    }

    /** Reads every option, also hidden ones, so a search or filter never loses a skill. */
    private SkillsAvailability collectSelections() {
        List<Skill> skills = new ArrayList<>();
        for (SkillOption option : skillOptions.values()) {
            if (option.button.isSelected()) {
                skills.add(option.skill);
            }
        }

        List<AvailabilityOption> days = getSelectedOptions(dayOptions);
        List<AvailabilityOption> times = getSelectedOptions(timeOptions);
        days.addAll(daysWithoutButton);
        times.addAll(timesWithoutButton);
        return new SkillsAvailability(skills, days, times);
    }

    /** result is null when the database call failed. */
    private void showSaveResult(SaveResult result, SkillsAvailability sentSelections) {
        if (result == null) {
            updateControls();
            showMessage(SAVE_FAILED_MESSAGE, ERROR_COLOR);
        } else if (result.refusal != null) {
            refuseAccess(result.saved
                    ? SAVED_MESSAGE + " " + result.refusal : result.refusal);
        } else if (pageRefusal != null) {
            // The page was locked while the changes were being saved, so nothing is shown.
            showMessage(SAVED_MESSAGE + " " + pageRefusal, ERROR_COLOR);
        } else if (result.reloaded == null) {
            savedSelections = sentSelections;
            updateControls();
            showMessage(REFRESH_FAILED_MESSAGE, ERROR_COLOR);
        } else {
            showSelections(result.reloaded);
            showMessage(SAVED_MESSAGE, SUCCESS_COLOR);
        }
    }

    /** The screen was closed while the save was running. Its result is not lost. */
    private void keepLateResult(SaveResult result) {
        if (result == null) {
            lateMessage = LATE_SAVE_FAILED_MESSAGE;
            lateColor = ERROR_COLOR;
        } else if (!result.saved) {
            lateMessage = result.refusal;
            lateColor = ERROR_COLOR;
        } else {
            lateMessage = SAVED_MESSAGE;
            lateColor = SUCCESS_COLOR;
        }

        if (view.isVisible()) {
            loadSelections();
        } else {
            disposeIfIdle();
        }
    }

    /** Runs in the background. Returns null while the signed-in user is a Volunteer. */
    private String findRoleRefusal() throws SQLException {
        UserAccount account = volunteerDAO.findAccountById(volunteerUserId);
        return AccessControl.hasRole(account, AccessControl.VOLUNTEER_ROLE)
                ? null : AccessControl.explainRefusal(account, AccessControl.VOLUNTEER_ROLE);
    }

    // ----- Display -----

    private List<AvailabilityOption> getSelectedOptions(
            Map<JToggleButton, AvailabilityOption> options) {
        List<AvailabilityOption> selected = new ArrayList<>();
        for (Map.Entry<JToggleButton, AvailabilityOption> entry : options.entrySet()) {
            if (entry.getKey().isSelected()) {
                selected.add(entry.getValue());
            }
        }
        return selected;
    }

    private void updateAvailabilitySummary() {
        String days = DisplayText.dayRanges(getSelectedOptions(dayOptions));
        String times = DisplayText.timesSentence(getSelectedOptions(timeOptions));
        String summary;

        if (days.isEmpty() && times.isEmpty()) {
            summary = "Selected: None";
        } else if (times.isEmpty()) {
            summary = "Selected: " + days + " (also choose a time of day)";
        } else if (days.isEmpty()) {
            summary = "Selected: " + times + " (also choose a day)";
        } else {
            summary = "Selected: " + days + ", " + times;
        }

        view.setSelectedAvailability(DisplayText.wrapped(summary, MESSAGE_WIDTH));
    }

    private void showMessage(String message, Color color) {
        lblStatusMessage.setForeground(color);
        lblStatusMessage.setText(DisplayText.wrapped(message, MESSAGE_WIDTH));
    }

    private void updateControls() {
        boolean enabled = profileReady && !saving;

        for (Map.Entry<String, JToggleButton> entry : skillButtons.entrySet()) {
            updateDesignedButton(entry.getValue(), enabled,
                    hasPredefinedRecord(entry.getKey()));
        }
        for (JToggleButton button : dayButtons.values()) {
            updateDesignedButton(button, enabled, dayOptions.containsKey(button));
        }
        for (JToggleButton button : timeButtons.values()) {
            updateDesignedButton(button, enabled, timeOptions.containsKey(button));
        }
        for (SkillOption option : skillOptions.values()) {
            option.button.setEnabled(enabled);
        }
        view.getOtherSkillField().setEnabled(enabled);
        view.getSaveChangesButton().setEnabled(enabled);
        view.getSearchField().setEnabled(profileReady);
        view.getFiltersButton().setEnabled(profileReady);
    }

    /** An option that the database does not have cannot be saved, so it cannot be chosen. */
    private void updateDesignedButton(JToggleButton button, boolean enabled,
                                      boolean inDatabase) {
        button.setEnabled(enabled && inDatabase);
        button.setToolTipText(profileReady && !inDatabase ? NOT_IN_DATABASE_MESSAGE : null);
    }

    // ----- Button listeners: one named class for each designed button -----

    private class SaveListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            saveChanges();
        }
    }

    private class FilterListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            showFiltersPopup();
        }
    }

    // Navigation

    private class BellListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.NOTIFICATIONS);
        }
    }

    private class HomeListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.HOME);
        }
    }

    private class NotificationsListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.NOTIFICATIONS);
        }
    }

    private class ProfileSettingsListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.PROFILE_SETTINGS);
        }
    }

    private class LogOutListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.LOG_OUT);
        }
    }

    /** This screen is already open, so its own item only stays active. */
    private class SkillsNavigationListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            styleSidebarSelection();
        }
    }

    // Skills

    private class FirstAidListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            skillToggled();
        }
    }

    private class DrivingListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            skillToggled();
        }
    }

    private class CookingListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            skillToggled();
        }
    }

    private class RescueListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            skillToggled();
        }
    }

    private class CounsellingListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            skillToggled();
        }
    }

    private class MedicalSupportListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            skillToggled();
        }
    }

    private class TranslationListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            skillToggled();
        }
    }

    private class LogisticsListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            skillToggled();
        }
    }

    private class ConstructionListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            skillToggled();
        }
    }

    private class CommunicationListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            skillToggled();
        }
    }

    // Days

    private class MondayListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            availabilityToggled();
        }
    }

    private class TuesdayListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            availabilityToggled();
        }
    }

    private class WednesdayListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            availabilityToggled();
        }
    }

    private class ThursdayListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            availabilityToggled();
        }
    }

    private class FridayListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            availabilityToggled();
        }
    }

    private class SaturdayListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            availabilityToggled();
        }
    }

    private class SundayListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            availabilityToggled();
        }
    }

    // Times

    private class MorningListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            availabilityToggled();
        }
    }

    private class AfternoonListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            availabilityToggled();
        }
    }

    private class EveningListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            availabilityToggled();
        }
    }

    private class NightListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            availabilityToggled();
        }
    }

    // ----- Listeners for buttons that this controller creates at runtime -----

    /** For a predefined skill in the database that has no button in the NetBeans design. */
    private class PredefinedSkillToggleListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            skillToggled();
        }
    }

    /** For one of the volunteer's own custom skills. */
    private class CustomSkillToggleListener implements ActionListener {

        private final String skillName;

        CustomSkillToggleListener(String skillName) {
            this.skillName = skillName;
        }

        @Override
        public void actionPerformed(ActionEvent event) {
            customSkillToggled(skillName);
        }
    }

    /** For one of the choices in the Filters popup. */
    private class SkillFilterListener implements ActionListener {

        private final SkillFilter filter;

        SkillFilterListener(SkillFilter filter) {
            this.filter = filter;
        }

        @Override
        public void actionPerformed(ActionEvent event) {
            chooseSkillFilter(filter);
        }
    }

    // ----- Other listeners -----

    private class SearchListener implements DocumentListener {
        @Override
        public void insertUpdate(DocumentEvent event) {
            searchChanged();
        }

        @Override
        public void removeUpdate(DocumentEvent event) {
            searchChanged();
        }

        @Override
        public void changedUpdate(DocumentEvent event) {
            searchChanged();
        }

        private void searchChanged() {
            if (!searchText.isUpdating()) {
                applySkillFilter();
            }
        }
    }

    /** Pressing Enter in the search field. */
    private class SearchEnterListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            applySkillFilter();
        }
    }

    private class SearchIconListener extends MouseAdapter {
        @Override
        public void mouseReleased(MouseEvent event) {
            if (SwingUtilities.isLeftMouseButton(event)) {
                focusSearchField();
            }
        }
    }

    /** The icon lies on top of the Filters button, so it must do the same. */
    private class FiltersIconListener extends MouseAdapter {
        @Override
        public void mouseReleased(MouseEvent event) {
            if (SwingUtilities.isLeftMouseButton(event)) {
                showFiltersPopup();
            }
        }
    }

    /** Pressing Enter in the Other Skills field. */
    private class OtherSkillListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            addOtherSkill();
        }
    }

    private class CloseWindowListener extends WindowAdapter {
        @Override
        public void windowClosing(WindowEvent event) {
            close();
        }
    }

    // ----- Database work in the background -----

    /** Reads the signed-in account, so the role is checked before the window is shown. */
    private class OpenTask extends SwingWorker<UserAccount, Void> {

        private final int session;

        OpenTask(int session) {
            this.session = session;
        }

        @Override
        protected UserAccount doInBackground() throws SQLException {
            return volunteerDAO.findAccountById(volunteerUserId);
        }

        @Override
        protected void done() {
            if (session != screenSession) {
                return;
            }
            opening = false;

            try {
                UserAccount account = get();
                if (AccessControl.hasRole(account, AccessControl.VOLUNTEER_ROLE)) {
                    showScreen(account);
                } else {
                    showOpenError(AccessControl.explainRefusal(
                            account, AccessControl.VOLUNTEER_ROLE));
                }
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not open Skills & Availability.", e);
                showOpenError("Skills & Availability could not be opened because of a "
                        + "database error.");
            }
        }
    }

    /** Checks the role again before it reads anything, because the page may be open long. */
    private class LoadSelectionsTask extends SwingWorker<PageData, Void> {

        private final int request;

        LoadSelectionsTask(int request) {
            this.request = request;
        }

        @Override
        protected PageData doInBackground() throws SQLException {
            PageData data = new PageData();
            data.refusal = findRoleRefusal();
            if (data.refusal != null) {
                return data;
            }

            data.selections = skillsDAO.findByUserId(volunteerUserId);
            if (data.selections == null) {
                data.refusal = NOT_REGISTERED_MESSAGE;
                return data;
            }

            data.predefinedSkills = skillsDAO.findPredefinedSkills();
            data.days = skillsDAO.findAllDays();
            data.times = skillsDAO.findAllTimes();
            return data;
        }

        @Override
        protected void done() {
            if (request != loadRequest) {
                return;
            }

            try {
                showLoadedPage(get());
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not load skills and availability.", e);
                showMessage(LOAD_FAILED_MESSAGE, ERROR_COLOR);
            }
        }
    }

    private class SaveTask extends SwingWorker<SaveResult, Void> {

        private final int session;
        private final SkillsAvailability selections;

        SaveTask(int session, SkillsAvailability selections) {
            this.session = session;
            this.selections = selections;
        }

        @Override
        protected SaveResult doInBackground() throws SQLException {
            SaveResult result = new SaveResult();
            result.saved = skillsDAO.saveForUser(
                    volunteerUserId, AccessControl.VOLUNTEER_ROLE, selections);
            if (!result.saved) {
                String roleRefusal = findRoleRefusal();
                result.refusal = roleRefusal == null ? NOT_REGISTERED_MESSAGE : roleRefusal;
                return result;
            }

            // From here on the changes are saved, even if reading them back fails.
            try {
                result.refusal = findRoleRefusal();
                if (result.refusal == null) {
                    result.reloaded = skillsDAO.findByUserId(volunteerUserId);
                }
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "Saved, but the reload failed.", e);
            }
            return result;
        }

        @Override
        protected void done() {
            saving = false;
            SaveResult result = null;

            try {
                result = get();
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not save skills and availability.", e);
            }

            if (session == screenSession) {
                showSaveResult(result, selections);
            } else {
                keepLateResult(result);
            }
        }
    }

    /**
     * Reads the badge number. The role is checked before the count is read and again after it,
     * because it can change in between. A refusal locks the screen. A late answer is ignored.
     */
    private class UnreadCountTask extends SwingWorker<UnreadCount, Void> {

        private final int request;

        UnreadCountTask(int request) {
            this.request = request;
        }

        @Override
        protected UnreadCount doInBackground() throws SQLException {
            UnreadCount result = new UnreadCount();
            result.accessRefusal = findRoleRefusal();
            if (result.accessRefusal != null) {
                return result;
            }

            try {
                result.count = screenLinks.getUnreadCount(volunteerUserId);
            } catch (SQLException | RuntimeException e) {
                LOGGER.log(Level.WARNING, "Could not read the unread count.", e);
            }
            result.accessRefusal = findRoleRefusal();
            return result;
        }

        @Override
        protected void done() {
            if (request != badgeRequest) {
                return;
            }

            try {
                UnreadCount result = get();
                if (result.accessRefusal == null) {
                    showUnreadCount(result.count);
                } else {
                    refuseAccessAfterSave(result.accessRefusal);
                }
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.WARNING, "Could not check the role for the unread count.", e);
                showUnreadCount(null);
            }
        }
    }

    // ----- Swing classes for the look of this screen -----

    /** Smooth edges, and text drawn the way the operating system draws it. */
    private static Graphics2D createSmoothGraphics(Graphics graphics) {
        Graphics2D smooth = (Graphics2D) graphics.create();
        Object textHints = Toolkit.getDefaultToolkit()
                .getDesktopProperty("awt.font.desktophints");
        if (textHints instanceof Map) {
            smooth.addRenderingHints((Map<?, ?>) textHints);
        }
        smooth.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        smooth.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                RenderingHints.VALUE_STROKE_PURE);
        return smooth;
    }

    /** share is the part of the second color, from 0 to 1. */
    private static Color mix(Color first, Color second, double share) {
        return new Color(
                (int) Math.round(first.getRed() * (1 - share) + second.getRed() * share),
                (int) Math.round(first.getGreen() * (1 - share) + second.getGreen() * share),
                (int) Math.round(first.getBlue() * (1 - share) + second.getBlue() * share));
    }

    /** A flat rounded button in its own background and text color, without a gradient. */
    private static class RoundedButtonUI extends BasicButtonUI {

        private final Color line;
        private final int arc;

        RoundedButtonUI(Color line, int arc) {
            this.line = line;
            this.arc = arc;
        }

        Color getFill(AbstractButton button) {
            return button.getBackground();
        }

        Color getLine(AbstractButton button) {
            return line;
        }

        Color getTextColor(AbstractButton button) {
            return button.getForeground();
        }

        Icon getShownIcon(AbstractButton button) {
            return button.getIcon();
        }

        @Override
        public void installUI(JComponent component) {
            super.installUI(component);
            component.setOpaque(false);
            ((AbstractButton) component).setRolloverEnabled(true);
        }

        @Override
        public void paint(Graphics graphics, JComponent component) {
            AbstractButton button = (AbstractButton) component;
            Graphics2D g = createSmoothGraphics(graphics);
            Color fill = getFill(button);
            Color edge = getLine(button);
            Color textColor = getTextColor(button);

            if (!button.isEnabled()) {
                fill = fill.equals(LIGHT_GREEN) ? mix(fill, Color.WHITE, 0.5) : DISABLED_COLOR;
                edge = edge == null ? null : mix(edge, Color.WHITE, 0.4);
                textColor = DISABLED_TEXT_COLOR;
            } else if (button.getModel().isArmed() && button.getModel().isPressed()) {
                fill = mix(fill, PRIMARY_COLOR, 0.2);
            } else if (button.getModel().isRollover()) {
                fill = fill.equals(PRIMARY_COLOR)
                        ? mix(fill, Color.WHITE, 0.12) : mix(fill, PRIMARY_COLOR, 0.07);
            }

            RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5,
                    button.getWidth() - 1.0, button.getHeight() - 1.0, arc, arc);
            g.setColor(fill);
            g.fill(shape);
            if (edge != null) {
                g.setColor(edge);
                g.draw(shape);
            }
            if (button.isFocusOwner()) {
                g.setColor(fill.equals(Color.WHITE) || edge != null ? GREEN_LINE : LIGHT_GREEN);
                g.draw(new RoundRectangle2D.Double(2.5, 2.5, button.getWidth() - 5.0,
                        button.getHeight() - 5.0, arc - 4.0, arc - 4.0));
            }
            paintContent(g, button, textColor);
            g.dispose();
        }

        /** Draws the text itself, so database text is never read as HTML. */
        private void paintContent(Graphics2D g, AbstractButton button, Color textColor) {
            Insets insets = button.getInsets();
            Rectangle area = new Rectangle(insets.left, insets.top,
                    button.getWidth() - insets.left - insets.right,
                    button.getHeight() - insets.top - insets.bottom);
            Rectangle iconArea = new Rectangle();
            Rectangle textArea = new Rectangle();
            Icon icon = getShownIcon(button);
            String text = button.getText() == null ? "" : button.getText().trim();
            g.setFont(button.getFont());
            FontMetrics metrics = g.getFontMetrics();
            String shown = SwingUtilities.layoutCompoundLabel(button, metrics, text, icon,
                    SwingConstants.CENTER, button.getHorizontalAlignment(),
                    SwingConstants.CENTER, SwingConstants.TRAILING,
                    area, iconArea, textArea, text.isEmpty() ? 0 : 5);

            if (icon != null) {
                icon.paintIcon(button, g, iconArea.x, iconArea.y);
            }
            g.setColor(textColor);
            g.drawString(shown, textArea.x, textArea.y + metrics.getAscent());
        }
    }

    /** A label with a rounded background. A square label becomes a circle. */
    private static class RoundedLabelUI extends BasicLabelUI {

        private final Color line;

        RoundedLabelUI(Color line) {
            this.line = line;
        }

        @Override
        public void paint(Graphics graphics, JComponent component) {
            Graphics2D g = createSmoothGraphics(graphics);
            double arc = component.getHeight() - 1.0;
            RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5,
                    component.getWidth() - 1.0, component.getHeight() - 1.0, arc, arc);
            g.setColor(component.getBackground());
            g.fill(shape);
            if (line != null) {
                g.setColor(line);
                g.draw(shape);
            }
            super.paint(g, component);
            g.dispose();
        }
    }

    /** Paints the rounded background itself. The field is not opaque, so an icon can lie on it. */
    private static class RoundedFieldUI extends BasicTextFieldUI {

        @Override
        protected void paintSafely(Graphics graphics) {
            JTextComponent field = getComponent();
            Graphics2D g = createSmoothGraphics(graphics);
            g.setColor(field.getBackground());
            g.fill(new RoundRectangle2D.Double(0.5, 0.5, field.getWidth() - 1.0,
                    field.getHeight() - 1.0, CONTROL_ARC, CONTROL_ARC));
            g.dispose();
            super.paintSafely(graphics);
        }
    }

    /** Draws a rounded line and gives the four corners the color of the panel behind. */
    private static class RoundedBorder extends AbstractBorder {

        private static final long serialVersionUID = 1L;

        private final Color line;
        private final int arc;
        private final Insets padding;

        RoundedBorder(Color line, int arc, Insets padding) {
            this.line = line;
            this.arc = arc;
            this.padding = padding;
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(padding.top, padding.left, padding.bottom, padding.right);
            return insets;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y,
                                int width, int height) {
            Graphics2D g = createSmoothGraphics(graphics);
            RoundRectangle2D shape = new RoundRectangle2D.Double(
                    x + 0.5, y + 0.5, width - 1.0, height - 1.0, arc, arc);
            Area corners = new Area(new Rectangle(x, y, width, height));
            corners.subtract(new Area(shape));
            if (component.getParent() != null) {
                g.setColor(component.getParent().getBackground());
                g.fill(corners);
            }
            g.setColor(component.isFocusOwner() ? GREEN_LINE : line);
            g.draw(shape);
            g.dispose();
        }
    }

    /** A thin scroll bar without arrow buttons. */
    private static class ThinScrollBarUI extends BasicScrollBarUI {

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return createEmptyButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return createEmptyButton();
        }

        private JButton createEmptyButton() {
            JButton button = new JButton();
            button.setPreferredSize(new Dimension(0, 0));
            button.setMinimumSize(new Dimension(0, 0));
            button.setMaximumSize(new Dimension(0, 0));
            return button;
        }

        @Override
        protected void paintTrack(Graphics graphics, JComponent component, Rectangle area) {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(area.x, area.y, area.width, area.height);
        }

        @Override
        protected void paintThumb(Graphics graphics, JComponent component, Rectangle area) {
            Graphics2D g = createSmoothGraphics(graphics);
            g.setColor(isDragging || isThumbRollover() ? GREEN_LINE : LINE_COLOR);
            g.fillRoundRect(area.x + 2, area.y + 1, area.width - 4, area.height - 2, 8, 8);
            g.dispose();
        }
    }

    private static void styleScrollBar(JScrollPane scrollPane) {
        JScrollBar bar = scrollPane.getVerticalScrollBar();
        bar.setUI(new ThinScrollBarUI());
        bar.setPreferredSize(new Dimension(10, 0));
        scrollPane.getViewport().setBackground(Color.WHITE);
    }

    /** Selected: light green with a tick before the text. Not selected: white, no tick. */
    private static class ToggleUI extends RoundedButtonUI {

        private final Icon tick;

        ToggleUI(Icon tick) {
            super(LINE_COLOR, PILL_ARC);
            this.tick = tick;
        }

        @Override
        Color getFill(AbstractButton button) {
            return button.isSelected() ? LIGHT_GREEN : button.getBackground();
        }

        @Override
        Color getLine(AbstractButton button) {
            return button.isSelected() ? GREEN_LINE : LINE_COLOR;
        }

        @Override
        Color getTextColor(AbstractButton button) {
            return button.isSelected() ? PRIMARY_COLOR : button.getForeground();
        }

        @Override
        Icon getShownIcon(AbstractButton button) {
            return button.isSelected() ? tick : null;
        }
    }

    /** The tick image in the size of the button text. It keeps its proportions. */
    private static class TickIcon implements Icon {

        private final Image image;
        private final int height;

        TickIcon(Image image, int imageWidth, int imageHeight) {
            this.image = image;
            this.height = Math.max(1, Math.round((float) TICK_WIDTH * imageHeight / imageWidth));
        }

        @Override
        public int getIconWidth() {
            return TICK_WIDTH;
        }

        @Override
        public int getIconHeight() {
            return height;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(image, x, y, TICK_WIDTH, height, null);
            g.dispose();
        }
    }

    /** One line of the Filters popup. The active one is light green with a tick. */
    private static class FilterItemUI extends BasicRadioButtonMenuItemUI {

        private final Icon tick;

        FilterItemUI(Icon tick) {
            this.tick = tick;
        }

        @Override
        public Dimension getPreferredSize(JComponent component) {
            FontMetrics metrics = component.getFontMetrics(component.getFont());
            return new Dimension(Math.max(130, metrics.stringWidth(
                    ((AbstractButton) component).getText()) + 50), 32);
        }

        @Override
        public void paint(Graphics graphics, JComponent component) {
            AbstractButton item = (AbstractButton) component;
            Graphics2D g = createSmoothGraphics(graphics);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, item.getWidth(), item.getHeight());
            if (item.isSelected() || item.getModel().isArmed()) {
                g.setColor(item.isSelected() ? LIGHT_GREEN : HOVER_COLOR);
                g.fillRoundRect(0, 1, item.getWidth(), item.getHeight() - 2, 10, 10);
            }
            if (item.isSelected() && tick != null) {
                tick.paintIcon(item, g, 10, (item.getHeight() - tick.getIconHeight()) / 2);
            }
            g.setFont(item.getFont());
            g.setColor(item.isSelected() ? PRIMARY_COLOR : TEXT_COLOR);
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(item.getText(), 28,
                    (item.getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            g.dispose();
        }
    }

    // ----- Swing class used only by this controller -----

    /** Shows grey hint text in an empty field. The hint is never returned as a value. */
    private static class FieldPlaceholder extends FocusAdapter {

        private final JTextField field;
        private final String hint;
        private boolean hintShowing;
        private boolean updating;

        FieldPlaceholder(JTextField field, String hint) {
            this.field = field;
            this.hint = hint;
            String text = field.getText().trim();
            setValue(text.equals(hint) ? "" : text);
        }

        @Override
        public void focusGained(FocusEvent event) {
            if (hintShowing) {
                write("", TEXT_COLOR);
                hintShowing = false;
            }
            field.repaint();
        }

        @Override
        public void focusLost(FocusEvent event) {
            field.repaint();
            if (!event.isTemporary() && !hintShowing && field.getText().trim().isEmpty()) {
                showHint();
            }
        }

        String getValue() {
            return hintShowing ? "" : field.getText().trim();
        }

        void setValue(String value) {
            if (value.isEmpty() && !field.isFocusOwner()) {
                showHint();
            } else {
                write(value, TEXT_COLOR);
                hintShowing = false;
            }
        }

        /** True while this class, not the user, is changing the text. */
        boolean isUpdating() {
            return updating;
        }

        private void showHint() {
            write(hint, HINT_COLOR);
            hintShowing = true;
        }

        private void write(String text, Color color) {
            updating = true;
            try {
                field.setForeground(color);
                field.setText(text);
            } finally {
                updating = false;
            }
        }
    }

    // ----- Small data holders -----

    private enum SkillFilter {
        ALL("All skills"),
        SELECTED("Selected"),
        UNSELECTED("Unselected"),
        CUSTOM("Custom");

        private final String label;

        SkillFilter(String label) {
            this.label = label;
        }
    }

    private static class SkillOption {
        private final Skill skill;
        private final JToggleButton button;
        private final boolean addedAtRuntime;

        SkillOption(Skill skill, JToggleButton button, boolean addedAtRuntime) {
            this.skill = skill;
            this.button = button;
            this.addedAtRuntime = addedAtRuntime;
        }
    }

    private static class PageData {
        /** Why nothing was read, or null. */
        private String refusal;
        private SkillsAvailability selections;
        private List<Skill> predefinedSkills = new ArrayList<>();
        private List<AvailabilityOption> days = new ArrayList<>();
        private List<AvailabilityOption> times = new ArrayList<>();
    }

    private static class UnreadCount {
        /** Why the signed-in user may not read this, or null. */
        private String accessRefusal;
        /** Null when the number could not be read. */
        private Integer count;
    }

    private static class SaveResult {
        private boolean saved;
        /** Why the page must be locked, or null. The changes can still have been saved. */
        private String refusal;
        private SkillsAvailability reloaded;
    }
}
