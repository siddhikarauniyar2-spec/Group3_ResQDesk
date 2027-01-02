package controller;

import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.formdev.flatlaf.util.HiDPIUtils;
import dao.SkillsAvailabilityDao;
import dao.VolunteerDao;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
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
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BaseMultiResolutionImage;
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
import javax.swing.plaf.basic.BasicScrollPaneUI;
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
    private static final String WINDOW_TITLE
            = "ResQDesk - Disaster Relief Resource Management";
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

    private static final String IMAGE_FOLDER = "/images/";
    private static final String SVG_FOLDER = "/images/svg/";
    /** The logo of the Design View with two and three times as many pixels. */
    private static final String[] LARGER_LOGOS
            = {"ResQDesk_White_320x294.png", "ResQDesk_White_480x441.png"};

    private static final Color TEXT_COLOR = new Color(33, 33, 33);
    private static final Color FILTERS_COLOR = new Color(50, 60, 55);
    private static final Color HINT_COLOR = new Color(130, 140, 135);
    private static final Color INFO_COLOR = new Color(110, 120, 115);
    /** The grey of the icons in the design, also for the small descriptions on the cards. */
    private static final Color MUTED_COLOR = new Color(0x647069);
    private static final Color SUCCESS_COLOR = new Color(27, 99, 56);
    private static final Color ERROR_COLOR = new Color(185, 28, 28);

    private static final Color PRIMARY_COLOR = new Color(0x195B40);
    private static final Color LIGHT_GREEN = new Color(0xDEF3D6);
    /** The text of a selected skill, day or time. The tick in the design has this color. */
    private static final Color SELECTED_TEXT_COLOR = new Color(0x1E692D);
    private static final Color GREEN_LINE = new Color(0x6D9E72);
    private static final Color LINE_COLOR = new Color(0xD1D5DB);
    private static final Color CARD_LINE_COLOR = new Color(0xD2DCD4);
    private static final Color FIELD_COLOR = new Color(0xFAFCF9);
    private static final Color HOVER_COLOR = new Color(0xEDF4EC);
    private static final Color DISABLED_COLOR = new Color(0xEEF1EE);
    private static final Color DISABLED_TEXT_COLOR = new Color(0x7A857E);
    private static final Color DISABLED_ICON_COLOR = new Color(0xA9B2AC);
    private static final Color SCROLL_COLOR = new Color(0xC9D2CB);
    private static final Color SCROLL_HOVER_COLOR = new Color(0x9FACA3);
    private static final Color AVATAR_COLOR = new Color(0xE8F4DE);
    private static final Color AVATAR_LINE_COLOR = new Color(0x5CAE42);
    private static final Color BADGE_COLOR = new Color(0xEA2E2E);
    private static final String FONT_NAME = "Segoe UI";
    private static final int CARD_ARC = 24;
    private static final int CONTROL_ARC = 16;
    private static final int SCROLL_BAR_WIDTH = 10;
    /** For the sidebar, the search field and the Filters button. */
    private static final int SMALL_ICON_SIZE = 18;
    private static final int BELL_ICON_SIZE = 22;
    private static final int CONTROL_ICON_INSET = 11;
    private static final int ICON_TEXT_GAP = 5;
    private static final int SIDEBAR_ICON_INSET = 12;
    private static final int SIDEBAR_TEXT_INSET = 42;
    private static final int AVATAR_SIZE = 34;
    private static final int BADGE_HEIGHT = 16;
    /** From the middle of the bell to the middle of the badge, to the right and up. */
    private static final int BADGE_OFFSET = 11;
    private static final int BADGE_AVATAR_GAP = 2;
    private static final int MAX_SHOWN_COUNT = 99;
    /**
     * DEMONSTRATION VALUE ONLY, not a real number of unread notifications. It is shown only
     * while this screen runs alone, without ScreenLinks. With ScreenLinks it is never used,
     * not even when reading the real count fails.
     */
    private static final int DEMONSTRATION_COUNT = 3;
    private static final String TICK_SVG = "tickicon.svg";
    private static final String TICK_PNG = "Tick-Vector.png";
    private static final int TICK_WIDTH = 10;
    private static final int PILL_ARC = 30;

    private static final String INCOMPLETE_PROFILE_MESSAGE
            = "Please save a valid Nepal mobile number and your location in Profile & Settings "
            + "before saving your skills and availability.";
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

    /** Loaded once for all toggles and for the Filters popup, never while they are painted. */
    private final BoxIcon tickIcon = createTickIcon();
    private final BoxIcon disabledTickIcon = tickIcon.inColor(DISABLED_TEXT_COLOR);
    private final List<SidebarEntry> sidebarEntries = new ArrayList<>();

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
    /** False while the options are locked: nothing is loaded, or the profile is incomplete. */
    private boolean profileReady;
    /** The account is valid, but not its phone or location. Only saving is locked. */
    private boolean profileIncomplete;
    private boolean saving;
    /** Why this account may not use the page at all, or null. */
    private String pageRefusal;
    /** The result of a save that finished after its screen was closed, or null. */
    private String lateMessage;
    private Color lateColor;

    /**
     * For use without the other modules: a demonstration badge, and a warning instead of every
     * other screen.
     */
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
        view.setTitle(WINDOW_TITLE);
        styleFonts(view.getContentPane());
        styleLogo();
        collectDesignedButtons();
        lblSkillsEmpty = createSkillsEmptyLabel();
        pnlSkillsFlow = createSkillsArea();
        lblStatusMessage = createStatusMessageLabel();
        otherSkillText = new FieldPlaceholder(view.getOtherSkillField(), OTHER_SKILL_HINT);
        searchText = new FieldPlaceholder(view.getSearchField(), SEARCH_HINT);
        // The window's X button goes through close(), like every other way of closing.
        view.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        styleTopBar();
        styleSidebar();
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

    // ----- Styling: fonts, top bar, sidebar and cards -----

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
     * distance between them. With 125 percent scaling, size 13 is 16.25 pixels: the letters
     * would be drawn with 16 and stand too far apart. The nearest whole size prevents that.
     * Without scaling, nothing changes.
     */
    private Font createFont(int style, int size) {
        Font font = new Font(FONT_NAME, style, size);
        double scale = view.getGraphicsConfiguration()
                .getDefaultTransform().getScaleY();
        long pixels = Math.round(size * scale);
        // A very small addition, because Java cuts off the decimals.
        return pixels == size * scale
                ? font : font.deriveFont((float) ((pixels + 0.01) / scale));
    }

    private void styleTopBar() {
        JPanel topBar = view.getTopBarPanel();
        JTextField searchField = view.getSearchField();
        styleField(searchField, new Insets(6, 36, 6, 10));
        styleControlIcon(view.getSearchIconLabel(), "searchicon.svg", searchField);

        JButton filtersButton = view.getFiltersButton();
        place(topBar, filtersButton, 374, 14, 94, 36);
        styleButton(filtersButton, Color.WHITE, LINE_COLOR, new Insets(0, 32, 0, 6));
        styleControlIcon(view.getFiltersIconLabel(), "filters.svg", filtersButton);

        JButton bell = view.getNotificationsButton();
        bell.setIcon(createIcon("iconamoon_notification.svg", bell.getIcon(), BELL_ICON_SIZE));
        styleButton(bell, Color.WHITE, null, new Insets(0, 0, 0, 0));
        bell.setToolTipText("Notifications");

        JLabel avatar = view.getAvatarLabel();
        avatar.setUI(new RoundedLabelUI(AVATAR_LINE_COLOR));
        avatar.setOpaque(false);
        avatar.setBackground(AVATAR_COLOR);
        avatar.setForeground(PRIMARY_COLOR);
        placeInMiddle(topBar, avatar, avatar.getBounds(), AVATAR_SIZE);

        JLabel badge = view.getBadgeCountLabel();
        badge.setUI(new RoundedLabelUI(null));
        badge.setOpaque(false);
        badge.setVisible(false);

        view.getUserNameLabel().setUI(new FittedLabelUI());
        place(topBar, view.getUserNameLabel(), 930, 14, 124, 18);
        place(topBar, view.getUserRoleLabel(), 930, 32, 124, 16);
    }

    /** Puts an icon into the left end of a control, in the middle of its height. */
    private void styleControlIcon(JLabel iconLabel, String svgFile, JComponent control) {
        styleIconLabel(iconLabel, createIcon(svgFile, iconLabel.getIcon(), SMALL_ICON_SIZE));
        placeInMiddle(view.getTopBarPanel(), iconLabel, new Rectangle(
                control.getX() + CONTROL_ICON_INSET, control.getY(),
                SMALL_ICON_SIZE, control.getHeight()), SMALL_ICON_SIZE);
    }

    private static void styleIconLabel(JLabel iconLabel, BoxIcon icon) {
        iconLabel.setText(null);
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setIcon(icon);
        iconLabel.setDisabledIcon(icon.inColor(DISABLED_ICON_COLOR));
    }

    private void styleSidebar() {
        for (Component component : view.getSidebarPanel().getComponents()) {
            if (component instanceof JSeparator) {
                ((JSeparator) component).setUI(new LineUI());
                component.setForeground(CARD_LINE_COLOR);
            }
        }

        addSidebarEntry(view.getHomeNavigationButton(), "home.svg");
        addSidebarEntry(view.getSkillsNavigationButton(), "skills-availability.svg");
        addSidebarEntry(view.getNotificationsNavigationButton(), "iconamoon_notification.svg");
        addSidebarEntry(view.getProfileSettingsNavigationButton(), "profilensettings.svg");
        addSidebarEntry(view.getLogOutNavigationButton(), "logout.svg");
        showActiveEntry();
    }

    /** The button keeps its designed place. Its icon goes into the same column as all others. */
    private void addSidebarEntry(JToggleButton button, String svgFile) {
        button.setHorizontalAlignment(SwingConstants.LEFT);
        styleButton(button, Color.WHITE, null, new Insets(0, SIDEBAR_TEXT_INSET, 0, 6));

        JLabel iconLabel = findSidebarIcon(button);
        BoxIcon icon = createIcon(
                svgFile, iconLabel == null ? null : iconLabel.getIcon(), SMALL_ICON_SIZE);
        if (iconLabel != null) {
            styleIconLabel(iconLabel, icon);
            placeInMiddle(view.getSidebarPanel(), iconLabel, new Rectangle(
                    button.getX() + SIDEBAR_ICON_INSET, button.getY(),
                    SMALL_ICON_SIZE, button.getHeight()), SMALL_ICON_SIZE);
        }
        sidebarEntries.add(new SidebarEntry(button, iconLabel,
                icon.inColor(MUTED_COLOR), icon.inColor(Color.WHITE)));
    }

    /** The icon of a button is the label that lies on it. The logo is never an icon. */
    private JLabel findSidebarIcon(JToggleButton button) {
        for (Component component : view.getSidebarPanel().getComponents()) {
            Rectangle bounds = component.getBounds();
            if (component instanceof JLabel && component != view.getLogoLabel()
                    && button.getBounds().contains(bounds.getCenterX(), bounds.getCenterY())) {
                return (JLabel) component;
            }
        }
        return null;
    }

    /** The card itself is not opaque, so its corners show the page behind it. */
    private static void styleCard(JPanel card) {
        card.setOpaque(false);
        card.setBackground(Color.WHITE);
        card.setBorder(new RoundedBorder(
                true, CARD_LINE_COLOR, CARD_ARC, new Insets(0, 0, 0, 0)));
    }

    /** Without its own UI, Nimbus would paint a grey edge around the white popup. */
    private static void stylePopup(JPopupMenu popup) {
        popup.setUI(new BasicPopupMenuUI());
        popup.setBackground(Color.WHITE);
        popup.setBorder(new RoundedBorder(false, LINE_COLOR, 0, new Insets(7, 7, 7, 7)));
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
        field.setBorder(new RoundedBorder(false, LINE_COLOR, CONTROL_ARC, padding));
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

    /** Places a square component in the middle of the area. */
    private static void placeInMiddle(JPanel panel, Component component, Rectangle area,
                                      int size) {
        place(panel, component, area.x + (area.width - size) / 2,
                area.y + (area.height - size) / 2, size, size);
    }

    // ----- Icons and logo -----

    /**
     * Loads the SVG. When it is missing or damaged, the PNG of the Design View is shown
     * instead, and without a PNG a neutral symbol. pngIcon can be null.
     */
    private static BoxIcon createIcon(String svgFile, Icon pngIcon, int size) {
        Icon source = loadSvg(svgFile);
        if (source == null) {
            LOGGER.log(Level.WARNING, "SVG icon missing or damaged: {0}{1}",
                    new Object[]{SVG_FOLDER, svgFile});
            source = isUsable(pngIcon) ? pngIcon : new NeutralIcon();
        }
        return new BoxIcon(source, size, null);
    }

    /** Null when the file cannot be used. FlatLaf itself would paint a red box then. */
    private static FlatSVGIcon loadSvg(String fileName) {
        URL url = SkillsAvailabilityController.class.getResource(SVG_FOLDER + fileName);
        if (url == null) {
            return null;
        }
        try {
            FlatSVGIcon icon = new FlatSVGIcon(url);
            return icon.hasFound() && isUsable(icon) ? icon : null;
        } catch (RuntimeException | LinkageError e) {
            // A LinkageError means that a library is missing in the folder lib.
            LOGGER.log(Level.WARNING, "Could not read the SVG icon " + fileName, e);
            return null;
        }
    }

    /** Null when the file does not exist. */
    private static ImageIcon loadPng(String fileName) {
        URL url = SkillsAvailabilityController.class.getResource(IMAGE_FOLDER + fileName);
        return url == null ? null : new ImageIcon(url);
    }

    private static boolean isUsable(Icon icon) {
        return icon != null && icon.getIconWidth() > 0 && icon.getIconHeight() > 0;
    }

    /** The label keeps its place and size. The small logo stays in use without larger ones. */
    private void styleLogo() {
        JLabel logo = view.getLogoLabel();
        List<Image> pictures = new ArrayList<>();
        if (logo.getIcon() instanceof ImageIcon && isUsable(logo.getIcon())) {
            pictures.add(((ImageIcon) logo.getIcon()).getImage());
        }
        for (String fileName : LARGER_LOGOS) {
            ImageIcon larger = loadPng(fileName);
            if (isUsable(larger)) {
                pictures.add(larger.getImage());
            } else {
                LOGGER.log(Level.WARNING, "Logo missing or damaged: {0}{1}",
                        new Object[]{IMAGE_FOLDER, fileName});
            }
        }
        if (!pictures.isEmpty()) {
            logo.setIcon(new LogoIcon(
                    new BaseMultiResolutionImage(pictures.toArray(new Image[0])),
                    logo.getWidth(), logo.getHeight()));
        }
    }

    /** The tick is smaller than the space it has on a button, so its vector is enlarged. */
    private static BoxIcon createTickIcon() {
        FlatSVGIcon tick = loadSvg(TICK_SVG);
        return tick == null ? createIcon(TICK_SVG, loadPng(TICK_PNG), TICK_WIDTH)
                : new BoxIcon(tick.derive((float) TICK_WIDTH / tick.getIconWidth()),
                        TICK_WIDTH, null);
    }

    // ----- Notification badge -----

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
        // One digit gives a circle. A wider badge grows to the left, never into the avatar.
        int width = text.length() == 1 ? BADGE_HEIGHT : Math.max(BADGE_HEIGHT, textWidth + 8);
        Rectangle bell = view.getNotificationsButton().getBounds();
        int left = bell.x + bell.width / 2 + BADGE_OFFSET - BADGE_HEIGHT / 2;
        int top = bell.y + bell.height / 2 - BADGE_OFFSET - BADGE_HEIGHT / 2;
        int rightLimit = view.getAvatarLabel().getX() - BADGE_AVATAR_GAP;

        badge.setText(text);
        badge.setBackground(count == null ? DISABLED_TEXT_COLOR : BADGE_COLOR);
        view.getNotificationsButton().setToolTipText(count == null
                ? "The number of unread notifications could not be read."
                : "Notifications: " + count + " unread");
        place(view.getTopBarPanel(), badge,
                Math.min(left, rightLimit - width), top, width, BADGE_HEIGHT);
        badge.setVisible(count == null || count > 0);
    }

    /** Without a number and without a claim. An answer that is still on its way is ignored. */
    private void hideUnreadCount() {
        badgeRequest++;
        view.getBadgeCountLabel().setVisible(false);
        view.getNotificationsButton().setToolTipText("Notifications");
    }

    // ----- Navigation -----

    /**
     * Makes exactly one entry of the sidebar dark green with white text and a white icon, and
     * gives all others their normal look.
     */
    private void selectEntry(JToggleButton active) {
        for (SidebarEntry entry : sidebarEntries) {
            boolean selected = entry.button == active;
            entry.button.setSelected(selected);
            entry.button.setBackground(selected ? PRIMARY_COLOR : Color.WHITE);
            entry.button.setForeground(selected ? Color.WHITE : TEXT_COLOR);
            entry.button.setFont(createFont(selected ? Font.BOLD : Font.PLAIN, 13));
            if (entry.iconLabel != null) {
                entry.iconLabel.setIcon(selected ? entry.activeIcon : entry.icon);
            }
        }
    }

    /** The active entry belongs to this screen. It does not depend on the last click. */
    private void showActiveEntry() {
        selectEntry(view.getSkillsNavigationButton());
    }

    /** clicked is null for the bell, because the bell is not an entry of the sidebar. */
    private void openScreen(ScreenLinks.Screen screen, JToggleButton clicked) {
        int session = screenSession;
        if (clicked != null) {
            selectEntry(clicked);
        }
        NavigationProblem problem = requestScreen(screen);

        // The clicked entry stays green while the warning is open. After OK, or when the
        // other screen is open, the entry of this screen is the active one again.
        if (problem != null && session == screenSession && view.isVisible()) {
            showNavigationProblem(problem, getScreenName(screen, clicked));
        }
        showActiveEntry();
    }

    /** Returns null when the screen was opened, otherwise the reason why it was not. */
    private NavigationProblem requestScreen(ScreenLinks.Screen screen) {
        if (screenLinks == null) {
            return NavigationProblem.NOT_CONFIGURED;
        }

        showRequest();
        try {
            if (screenLinks.openScreen(
                    screen, volunteerUserId, new ReturnCallback(screenSession))) {
                return null;
            }
            // When this account has lost its role, a missing connection is not the known
            // reason. Logging out needs no role.
            return pageRefusal != null && screen != ScreenLinks.Screen.LOG_OUT
                    ? NavigationProblem.ACCESS_DENIED : NavigationProblem.NOT_CONNECTED;
        } catch (SecurityException e) {
            LOGGER.log(Level.WARNING, "The navigation service refused " + screen, e);
            return NavigationProblem.ACCESS_DENIED;
        } catch (RuntimeException | LinkageError e) {
            LOGGER.log(Level.SEVERE, "Could not open " + screen, e);
            return NavigationProblem.FAILED;
        } finally {
            view.getRootPane().setCursor(null);
        }
    }

    /**
     * The request runs in this click event, so the sidebar is painted at once. Otherwise the
     * change would only be painted when the request is already finished.
     */
    private void showRequest() {
        view.getRootPane().setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        JPanel sidebar = view.getSidebarPanel();
        sidebar.paintImmediately(0, 0, sidebar.getWidth(), sidebar.getHeight());
    }

    private static String getScreenName(ScreenLinks.Screen screen, JToggleButton clicked) {
        if (screen == ScreenLinks.Screen.LOG_OUT) {
            return "Log Out";
        }
        return "The " + (clicked == null ? "Notifications" : clicked.getText().trim())
                + " screen";
    }

    private void showNavigationProblem(NavigationProblem problem, String screenName) {
        LOGGER.log(Level.INFO, "{0} was not opened: {1}", new Object[]{screenName, problem});
        // The spaces keep the last letter of a line complete, also with Windows scaling.
        String text = String.format(problem.message, screenName).replace("\n", " \n") + " ";
        JOptionPane.showMessageDialog(view, text, problem.title, JOptionPane.WARNING_MESSAGE);
    }

    /** Why another screen was not opened. %s is for example "The Home screen". */
    private enum NavigationProblem {

        NOT_CONFIGURED("Integration Required",
                "%s cannot be opened, because Skills & Availability\n"
                + "is running without the application navigation service."),
        NOT_CONNECTED("Integration Required",
                "%s is not connected to Skills & Availability yet.\n"
                + "Connect its Controller through the application navigation service."),
        ACCESS_DENIED("Access Denied",
                "%s was not opened, because your account does not have\n"
                + "permission or your session has ended. Please log in again."),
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
                showActiveEntry();
                refreshUnreadCount();
                if (profileIncomplete) {
                    // The user may have completed it in Profile & Settings just now.
                    loadSelections();
                }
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

    /**
     * Some designed texts start with a tab, which would move them to the right. The texts that
     * are not bold are descriptions. As in the design, all of them look the same.
     */
    private void styleCardLabels(JPanel card) {
        for (Component component : card.getComponents()) {
            if (component instanceof JLabel) {
                JLabel label = (JLabel) component;
                label.setText(label.getText() == null ? "" : label.getText().trim());
                if (!label.getFont().isBold()) {
                    label.setFont(createFont(Font.PLAIN, 12));
                    label.setForeground(MUTED_COLOR);
                }
            }
        }
    }

    /** The look follows the selection of the button, so it can never be out of date. */
    private void styleToggle(JToggleButton button) {
        button.setFont(createFont(Font.PLAIN, 13));
        changeUI(button, new ToggleUI(tickIcon, disabledTickIcon));
        button.setBackground(Color.WHITE);
        button.setForeground(TEXT_COLOR);
        button.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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
        scrollPane.getVerticalScrollBar().setUnitIncrement(SKILLS_ROW_HEIGHT);
        styleScrollPane(scrollPane);

        JPanel skillsCard = view.getMySkillsPanel();
        skillsCard.add(scrollPane, new AbsoluteConstraints(20, 100, 448, 218));
        skillsCard.revalidate();
        skillsCard.repaint();
        return flowPanel;
    }

    /** Lies above the empty skills area, so the Other Skills field below stays usable. */
    private JLabel createSkillsEmptyLabel() {
        JLabel label = new JLabel();
        label.setFont(createFont(Font.PLAIN, 13));
        label.setForeground(INFO_COLOR);
        label.setVisible(false);

        JPanel skillsCard = view.getMySkillsPanel();
        skillsCard.add(label, new AbsoluteConstraints(20, 100, 430, 30));
        return label;
    }

    private JLabel createStatusMessageLabel() {
        JLabel label = new JLabel();
        label.setFont(createFont(Font.PLAIN, 12));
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
        // A long name must not reach the round ends.
        button.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

        // Measured on the card, because the new button does not know the screen scaling yet.
        int textWidth = view.getMySkillsPanel().getFontMetrics(button.getFont())
                .stringWidth(name);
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
        profileIncomplete = false;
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

    /**
     * Locks only the skills and the availability. The account is valid, so the bell, the unread
     * count and every navigation entry keep working, above all Profile & Settings.
     */
    private void askForProfile() {
        loadRequest++;
        clearPage();
        profileIncomplete = true;
        showMessage(lateMessage == null || lateMessage.contains(INCOMPLETE_PROFILE_MESSAGE)
                ? INCOMPLETE_PROFILE_MESSAGE
                : lateMessage + " " + INCOMPLETE_PROFILE_MESSAGE, ERROR_COLOR);
        lateMessage = null;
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
        if (pageRefusal != null) {
            pageRefusal = null;
            refreshUnreadCount();
        }
        if (data.profileIncomplete) {
            askForProfile();
            return;
        }

        for (Skill skill : data.predefinedSkills) {
            addSkillOption(skill);
        }
        matchOptions(data.days, dayButtons, dayOptions);
        matchOptions(data.times, timeButtons, timeOptions);

        profileReady = true;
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
            item.setFont(createFont(Font.PLAIN, 13));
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
        } else if (result.profileIncomplete && pageRefusal == null) {
            askForProfile();
        } else if (pageRefusal != null) {
            // The page was locked while the changes were being saved, so nothing is shown.
            showMessage(result.saved
                    ? SAVED_MESSAGE + " " + pageRefusal : pageRefusal, ERROR_COLOR);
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
            lateMessage = result.profileIncomplete
                    ? INCOMPLETE_PROFILE_MESSAGE : result.refusal;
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
        view.getSearchIconLabel().setEnabled(profileReady);
        view.getFiltersIconLabel().setEnabled(profileReady);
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
            openScreen(ScreenLinks.Screen.NOTIFICATIONS, null);
        }
    }

    private class HomeListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.HOME,
                    view.getHomeNavigationButton());
        }
    }

    private class NotificationsListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.NOTIFICATIONS,
                    view.getNotificationsNavigationButton());
        }
    }

    private class ProfileSettingsListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.PROFILE_SETTINGS,
                    view.getProfileSettingsNavigationButton());
        }
    }

    private class LogOutListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.LOG_OUT,
                    view.getLogOutNavigationButton());
        }
    }

    /** This screen is already open, so its own item only stays active. */
    private class SkillsNavigationListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            showActiveEntry();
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

            // Pending and approved volunteers can both save. Only the contact profile counts.
            data.selections = skillsDAO.findByUserId(volunteerUserId);
            data.profileIncomplete = data.selections == null || RegistrationState.of(
                    volunteerDAO.findVolunteerDetailsByUserId(volunteerUserId))
                    == RegistrationState.INCOMPLETE_PROFILE;
            if (data.profileIncomplete) {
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
                result.refusal = findRoleRefusal();
                result.profileIncomplete = result.refusal == null;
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
        smooth.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        return smooth;
    }

    /** A line has a whole number of pixels: 1 up to 199 percent scaling, then 2. */
    private static int getLineThickness(double scale) {
        return Math.max(1, (int) scale);
    }

    /**
     * Paints a rounded area and its line in the real pixels of the screen. With a Windows
     * scaling of 125 or 150 percent, one unit of Swing is not a whole number of pixels, and
     * lines would look thick in one place and thin in another. fill and line can be null.
     */
    private static void paintShape(Graphics graphics, Rectangle area, int arc, Color fill,
                                   Color line) {
        Graphics2D smooth = createSmoothGraphics(graphics);
        HiDPIUtils.paintAtScale1x(smooth, area.x, area.y, area.width, area.height,
                (g, x, y, width, height, scale) -> {
            // The middle of the line is half a line inside the area.
            int thickness = line == null ? 0 : getLineThickness(scale);
            double edge = thickness / 2.0;
            double pixelArc = Math.max(0, arc * scale - thickness);
            // A square can be one pixel wider than high. A circle must stay round.
            int pixelWidth = area.width == area.height ? Math.min(width, height) : width;
            int pixelHeight = area.width == area.height ? pixelWidth : height;
            RoundRectangle2D shape = new RoundRectangle2D.Double(x + edge, y + edge,
                    pixelWidth - thickness, pixelHeight - thickness, pixelArc, pixelArc);
            if (fill != null) {
                g.setColor(fill);
                g.fill(shape);
            }
            if (line != null) {
                g.setColor(line);
                g.setStroke(new BasicStroke(thickness));
                g.draw(shape);
            }
        });
        smooth.dispose();
    }

    /**
     * The height at which the letters of the sample lie exactly in the middle. Swing centers
     * the whole line instead, and then capital letters and numbers lie a little too low.
     */
    private static float getCenteredBaseline(Graphics2D g, String sample, int height) {
        Rectangle2D letters = g.getFont()
                .createGlyphVector(g.getFontRenderContext(), sample).getVisualBounds();
        return (float) ((height - letters.getHeight()) / 2 - letters.getY());
    }

    /**
     * Cuts a text that is too long and ends it with "...". Swing would add up rounded letter
     * widths for that. With Windows scaling, its result can be wider than the space.
     */
    private static String fitText(FontMetrics metrics, String text, int width) {
        if (metrics.stringWidth(text) <= width) {
            return text;
        }
        int end = text.length();
        while (end > 0 && metrics.stringWidth(text.substring(0, end) + "...") > width) {
            end = text.offsetByCodePoints(end, -1);
        }
        return text.substring(0, end) + "...";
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
            Color fill = getFill(button);
            Color edge = getLine(button);
            Color textColor = getTextColor(button);
            boolean primary = fill.equals(PRIMARY_COLOR);
            // The active entry of the sidebar always has the same green, also under the mouse.
            boolean activeEntry = primary && button.isSelected();

            if (!button.isEnabled()) {
                // A white button without a line only gets grey text.
                fill = fill.equals(LIGHT_GREEN) ? mix(fill, Color.WHITE, 0.5)
                        : edge == null && fill.equals(Color.WHITE) ? fill : DISABLED_COLOR;
                edge = edge == null ? null : mix(edge, Color.WHITE, 0.4);
                textColor = DISABLED_TEXT_COLOR;
            } else if (!activeEntry && button.getModel().isArmed()
                    && button.getModel().isPressed()) {
                fill = mix(fill, PRIMARY_COLOR, 0.2);
            } else if (!activeEntry && button.getModel().isRollover()) {
                fill = primary ? mix(fill, Color.WHITE, 0.12) : mix(fill, PRIMARY_COLOR, 0.07);
            }

            Rectangle area = new Rectangle(button.getSize());
            paintShape(graphics, area, arc, fill, edge);
            if (button.isFocusOwner()) {
                // The usual line would be hard to see on the dark green button Save Changes.
                area.grow(-2, -2);
                paintShape(graphics, area, arc - 4, null,
                        primary && !activeEntry ? LIGHT_GREEN : GREEN_LINE);
            }
            Graphics2D g = createSmoothGraphics(graphics);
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
            int gap = icon == null || text.isEmpty() ? 0 : ICON_TEXT_GAP;
            int iconWidth = icon == null ? 0 : icon.getIconWidth();
            String shown = fitText(metrics, text, area.width - iconWidth - gap);
            SwingUtilities.layoutCompoundLabel(button, metrics, shown, icon,
                    SwingConstants.CENTER, button.getHorizontalAlignment(),
                    SwingConstants.CENTER, SwingConstants.TRAILING,
                    area, iconArea, textArea, gap);

            if (icon != null) {
                icon.paintIcon(button, g, iconArea.x, iconArea.y);
            }
            g.setColor(textColor);
            g.drawString(shown, textArea.x, getCenteredBaseline(g, "H", button.getHeight()));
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
            paintShape(graphics, new Rectangle(component.getSize()), component.getHeight(),
                    component.getBackground(), line);
            super.paint(graphics, component);
        }

        /** Centers what is visible of the letters, not their line. */
        @Override
        protected void paintEnabledText(JLabel label, Graphics graphics, String text,
                                        int x, int y) {
            if (text.isEmpty()) {
                return;
            }
            Graphics2D g = createSmoothGraphics(graphics);
            g.setFont(label.getFont());
            g.setColor(label.getForeground());
            Rectangle2D letters = g.getFont()
                    .createGlyphVector(g.getFontRenderContext(), text).getVisualBounds();
            g.drawString(text,
                    (float) ((label.getWidth() - letters.getWidth()) / 2 - letters.getX()),
                    getCenteredBaseline(g, text, label.getHeight()));
            g.dispose();
        }
    }

    /** A label that never draws a long text over its own edge. */
    private static class FittedLabelUI extends BasicLabelUI {

        @Override
        protected String layoutCL(JLabel label, FontMetrics metrics, String text, Icon icon,
                                  Rectangle area, Rectangle iconArea, Rectangle textArea) {
            return super.layoutCL(label, metrics, fitText(metrics, text, area.width), icon,
                    area, iconArea, textArea);
        }
    }

    /** Paints the rounded background itself. The field is not opaque, so an icon can lie on it. */
    private static class RoundedFieldUI extends BasicTextFieldUI {

        @Override
        protected void paintSafely(Graphics graphics) {
            JTextComponent field = getComponent();
            paintShape(graphics, new Rectangle(field.getSize()), CONTROL_ARC,
                    field.getBackground(), null);
            super.paintSafely(graphics);
        }
    }

    /**
     * A rounded line. A filled border also paints the background of the component inside the
     * line. The component must not be opaque, so its corners show the panel behind it.
     */
    private static class RoundedBorder extends AbstractBorder {

        private static final long serialVersionUID = 1L;

        private final boolean filled;
        private final Color line;
        private final int arc;
        private final Insets padding;

        RoundedBorder(boolean filled, Color line, int arc, Insets padding) {
            this.filled = filled;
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
            paintShape(graphics, new Rectangle(x, y, width, height), arc,
                    filled ? component.getBackground() : null,
                    component.isFocusOwner() ? GREEN_LINE : line);
        }
    }

    /** A line that has the same thickness everywhere, also with Windows scaling. */
    private static class LineUI extends BasicSeparatorUI {

        @Override
        public void paint(Graphics graphics, JComponent component) {
            HiDPIUtils.paintAtScale1x((Graphics2D) graphics, component,
                    (g, x, y, width, height, scale) -> {
                g.setColor(component.getForeground());
                g.fillRect(x, y, width, getLineThickness(scale));
            });
        }
    }

    /** A thin scroll bar without arrow buttons. Mouse wheel and dragging work as usual. */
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
        protected Dimension getMinimumThumbSize() {
            return new Dimension(SCROLL_BAR_WIDTH, 24);
        }

        /** Nothing. What lies behind the scroll bar stays visible. */
        @Override
        protected void paintTrack(Graphics graphics, JComponent component, Rectangle area) {
        }

        @Override
        protected void paintThumb(Graphics graphics, JComponent component, Rectangle area) {
            Rectangle thumb = new Rectangle(
                    area.x + 2, area.y + 2, area.width - 4, area.height - 4);
            paintShape(graphics, thumb, thumb.width,
                    isDragging || isThumbRollover() ? SCROLL_HOVER_COLOR : SCROLL_COLOR, null);
        }
    }

    /** Without the simple UI, Nimbus would draw a frame of its own around the content. */
    private static void styleScrollPane(JScrollPane scrollPane) {
        scrollPane.setUI(new BasicScrollPaneUI());
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setBackground(Color.WHITE);
        JScrollBar bar = scrollPane.getVerticalScrollBar();
        bar.setUI(new ThinScrollBarUI());
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(SCROLL_BAR_WIDTH, 0));
    }

    /**
     * An icon in the middle of a square box, with its own proportions and never enlarged. An
     * SVG stays a vector graphic: it is drawn in the real pixels of the screen.
     */
    private static class BoxIcon implements Icon {

        private final Icon source;
        private final int size;
        /** One color for everything that is visible. Null keeps the colors of the file. */
        private final Color color;
        /** The icon in that color. It is drawn again only when another size is needed. */
        private BufferedImage coloredImage;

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
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            HiDPIUtils.paintAtScale1x(
                    (Graphics2D) graphics, x, y, size, size, this::paintPixels);
        }

        private void paintPixels(Graphics2D g, int x, int y, int width, int height,
                                 double scale) {
            if (color == null) {
                paintSource(g, x, y, width, height, scale);
                return;
            }
            if (coloredImage == null || coloredImage.getWidth() != width
                    || coloredImage.getHeight() != height) {
                coloredImage = createColoredImage(width, height, scale);
            }
            g.drawImage(coloredImage, x, y, null);
        }

        /**
         * The finished drawing gets the color, not the SVG, because FlatLaf cannot change the
         * color of parts that lie behind a mask. SrcIn keeps the transparency of every pixel.
         */
        private BufferedImage createColoredImage(int width, int height, double scale) {
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            paintSource(g, 0, 0, width, height, scale);
            g.setComposite(AlphaComposite.SrcIn);
            g.setColor(color);
            g.fillRect(0, 0, width, height);
            g.dispose();
            return image;
        }

        private void paintSource(Graphics2D graphics, int x, int y, int width, int height,
                                 double scale) {
            double factor = Math.min(scale, Math.min(
                    (double) width / source.getIconWidth(),
                    (double) height / source.getIconHeight()));
            Graphics2D g = createSmoothGraphics(graphics);
            g.translate(x + Math.round((width - source.getIconWidth() * factor) / 2),
                    y + Math.round((height - source.getIconHeight() * factor) / 2));
            g.scale(factor, factor);
            source.paintIcon(null, g, 0, 0);
            g.dispose();
        }
    }

    /** A circle with a dot, for an icon that has neither an SVG nor a PNG. */
    private static class NeutralIcon implements Icon {

        @Override
        public int getIconWidth() {
            return SMALL_ICON_SIZE;
        }

        @Override
        public int getIconHeight() {
            return SMALL_ICON_SIZE;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = createSmoothGraphics(graphics);
            g.setColor(MUTED_COLOR);
            g.setStroke(new BasicStroke(1.5f));
            g.draw(new Ellipse2D.Double(x + 3, y + 3, 12, 12));
            g.fill(new Ellipse2D.Double(x + 6.5, y + 6.5, 5, 5));
            g.dispose();
        }
    }

    /**
     * The logo in the resolution of the screen. When one of the pictures has exactly the right
     * size, for example with 200 percent, its pixels are not changed. Otherwise the largest
     * one is reduced once. That is smoother than what Swing does by itself.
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
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = createSmoothGraphics(graphics);
            HiDPIUtils.paintAtScale1x(g, x, y, width, height, this::paintPixels);
            g.dispose();
        }

        private void paintPixels(Graphics2D g, int x, int y, int pixelWidth, int pixelHeight,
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
                    pixelWidth, pixelHeight, Image.SCALE_SMOOTH);
            return new ImageIcon(reduced).getImage(); // Waits until it is calculated.
        }

        private static boolean hasSize(Image image, int width, int height) {
            return image.getWidth(null) == width && image.getHeight(null) == height;
        }
    }

    /** Selected: light green with a tick before the text. Not selected: white, no tick. */
    private static class ToggleUI extends RoundedButtonUI {

        private final Icon tick;
        private final Icon disabledTick;

        ToggleUI(Icon tick, Icon disabledTick) {
            super(LINE_COLOR, PILL_ARC);
            this.tick = tick;
            this.disabledTick = disabledTick;
        }

        @Override
        Color getFill(AbstractButton button) {
            return button.isSelected() ? LIGHT_GREEN : button.getBackground();
        }

        @Override
        Color getLine(AbstractButton button) {
            return button.isSelected() ? PRIMARY_COLOR : LINE_COLOR;
        }

        @Override
        Color getTextColor(AbstractButton button) {
            return button.isSelected() ? SELECTED_TEXT_COLOR : button.getForeground();
        }

        @Override
        Icon getShownIcon(AbstractButton button) {
            if (!button.isSelected()) {
                return null;
            }
            return button.isEnabled() ? tick : disabledTick;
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
                paintShape(g, new Rectangle(0, 1, item.getWidth(), item.getHeight() - 2), 10,
                        item.isSelected() ? LIGHT_GREEN : HOVER_COLOR, null);
            }
            if (item.isSelected()) {
                tick.paintIcon(item, g, 10, (item.getHeight() - tick.getIconHeight()) / 2);
            }
            g.setFont(item.getFont());
            g.setColor(item.isSelected() ? SELECTED_TEXT_COLOR : TEXT_COLOR);
            g.drawString(item.getText(), 28, getCenteredBaseline(g, "H", item.getHeight()));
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

    /** One button of the sidebar and its icon in both colors, so that neither gets lost. */
    private static class SidebarEntry {

        private final JToggleButton button;
        /** Null when no icon lies on the button. */
        private final JLabel iconLabel;
        private final Icon icon;
        private final Icon activeIcon;

        SidebarEntry(JToggleButton button, JLabel iconLabel, Icon icon, Icon activeIcon) {
            this.button = button;
            this.iconLabel = iconLabel;
            this.icon = icon;
            this.activeIcon = activeIcon;
        }
    }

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
        /** Why this account may not use the page, or null. */
        private String refusal;
        /** True when phone or location is missing or not valid. Then the rest is empty. */
        private boolean profileIncomplete;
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
        /** True when nothing was saved, because there is no contact profile. */
        private boolean profileIncomplete;
        private SkillsAvailability reloaded;
    }
}
