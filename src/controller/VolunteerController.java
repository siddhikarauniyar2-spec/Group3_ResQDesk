package controller;

import dao.SkillsAvailabilityDao;
import dao.VolunteerAssignmentDao;
import dao.VolunteerDao;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.LayoutManager2;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRootPane;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.MenuSelectionManager;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import javax.swing.border.AbstractBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.plaf.ButtonUI;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.TextUI;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicLabelUI;
import javax.swing.plaf.basic.BasicPopupMenuUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSeparatorUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;
import model.AvailabilityOption;
import model.Skill;
import model.SkillsAvailability;
import model.UserAccount;
import model.Volunteer;
import model.VolunteerAssignment;
import org.netbeans.lib.awtextra.AbsoluteConstraints;

/**
 * Coordinator screen: registers volunteer profiles, shows what each volunteer saved, and
 * assigns tasks through the Task column.
 *
 * coordinatorUserId is the signed-in coordinator. The volunteer being registered is always
 * found through the email field, never through coordinatorUserId.
 *
 * Every database call runs in one of the SwingWorker classes near the end of this file:
 * doInBackground() uses only the DAOs, and done() runs on the EDT and uses only Swing.
 */
public class VolunteerController {

    private static final Logger LOGGER
            = Logger.getLogger(VolunteerController.class.getName());

    // One part of the name before the @, and one part of the domain between its dots.
    private static final String EMAIL_NAME_PART = "[^\\s@.,:;<>()\\[\\]\\\\\"]+";
    private static final String EMAIL_DOMAIN_PART
            = "[\\p{L}\\p{N}](?:[\\p{L}\\p{N}-]*[\\p{L}\\p{N}])?";
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            EMAIL_NAME_PART + "(?:\\." + EMAIL_NAME_PART + ")*"
            + "@(?:" + EMAIL_DOMAIN_PART + "\\.)+\\p{L}[\\p{L}\\p{N}-]*[\\p{L}\\p{N}]");
    private static final Pattern NEPAL_MOBILE_PATTERN
            = Pattern.compile("^(?:\\+?977)?9[78]\\d{8}$");
    private static final int MAX_EMAIL_LENGTH = 150;
    private static final int MAX_LOCATION_LENGTH = 255;

    private static final String[] TABLE_COLUMNS
            = {"Name", "Skill", "Availability", "Task", "Status"};
    private static final int[] TABLE_COLUMN_WIDTHS = {122, 108, 170, 140, 114};
    private static final int NAME_COLUMN = 0;
    private static final int SKILL_COLUMN = 1;
    private static final int AVAILABILITY_COLUMN = 2;
    private static final int TASK_COLUMN = 3;
    private static final int STATUS_COLUMN = 4;
    private static final int NO_ROW = -1;
    private static final int NO_USER = 0;
    private static final int NO_VOLUNTEER = 0;

    /** Status labels that are worked out here. They are not stored in the database. */
    private static final String AVAILABLE_LABEL = "Available";
    private static final String NO_AVAILABILITY_LABEL = "No availability";
    private static final String ASSIGN_ACTION = "Assign";
    private static final String VIEW_ACTION = "View";

    private static final String CHOOSE_TASK = "Choose a task";
    private static final String CHOOSE_TIME = "Choose a time";
    private static final String OTHER_TASK = "Other";
    private static final String[] TASK_TYPES = {CHOOSE_TASK, "Food Distribution",
        "Shelter Support", "Supply Delivery", "Evacuation", "First Aid Support",
        "Logistics Support", OTHER_TASK};
    private static final int MAX_TASK_LENGTH = 150;
    /** With these limits the whole notification stays below 255 characters. */
    private static final int NOTIFIED_TASK_LENGTH = 90;
    private static final int NOTIFIED_LOCATION_LENGTH = 110;
    private static final int MAX_DESCRIPTION_LENGTH = 5000;
    private static final String NO_AVAILABILITY_MESSAGE
            = "No task can be assigned yet, because this volunteer has not saved both days "
            + "and times.";
    private static final String TIME_REMOVED_MESSAGE
            = "The chosen time of day no longer exists. Choose another one.";
    /** The last year that a DATE column of MySQL can hold. */
    private static final int MAX_TASK_YEAR = 9999;
    private static final int DIALOG_MESSAGE_WIDTH = 360;
    /** A longer task name is cut when a number such as "+1" must stay visible behind it. */
    private static final int TASK_CELL_LENGTH = 18;
    /** STRICT refuses dates that do not exist, for example 2027-02-30. */
    private static final DateTimeFormatter INPUT_DATE_FORMAT
            = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                    .withResolverStyle(ResolverStyle.STRICT);

    /** The key of the "nothing saved" choice in the skill, day and time filters. */
    private static final String NONE_KEY = "";
    private static final int FILTER_LIST_HEIGHT = 220;
    private static final int FILTER_ROW_HEIGHT = 24;
    private static final int FILTER_NAME_LENGTH = 22;

    private static final String NAME_HINT = "Enter full name";
    private static final String PHONE_HINT = "Enter phone number (e.g., 98XXXXXXXX)";
    private static final String EMAIL_HINT = "name@gmail.com";
    private static final String LOCATION_HINT = "Enter location";
    private static final String SEARCH_HINT = "Search...";

    private static final String CONTROLLER_PROPERTY = "resqdesk.controller";
    private static final int MESSAGE_WIDTH = 245;
    private static final int TOOLTIP_WIDTH = 220;
    private static final int MESSAGE_NAME_LENGTH = 30;
    private static final int POPUP_MAX_ROWS = 8;
    private static final int POPUP_ROW_HEIGHT = 28;
    /** The space for text on a details button, left of its arrow. */
    private static final int DETAILS_TEXT_WIDTH = 240;

    private static final Color TEXT_COLOR = new Color(33, 33, 33);
    private static final Color HINT_COLOR = new Color(130, 140, 135);
    private static final Color INFO_COLOR = new Color(50, 60, 55);
    private static final Color MUTED_COLOR = new Color(110, 120, 115);
    private static final Color SUCCESS_COLOR = new Color(27, 99, 56);
    private static final Color ERROR_COLOR = new Color(185, 28, 28);
    private static final Color BORDER_COLOR = new Color(209, 213, 219);
    private static final Color FILTERS_COLOR = new Color(50, 60, 55);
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
    private static final Color CELL_TEXT_COLOR = new Color(0x2F6B4B);
    private static final Color HEADER_COLOR = new Color(0xF4F7F1);
    private static final Color SELECTED_ROW_COLOR = new Color(0xE3EFE1);
    private static final Color READ_ONLY_COLOR = new Color(0xF1F4F1);
    private static final int PILL_HEIGHT = 24;

    private static final String VOLUNTEER_SUPPLIED_MESSAGE
            = "Not needed for registration. The volunteer adds this on their own "
            + "Skills & Availability page.";
    private static final String NOT_A_VOLUNTEER_MESSAGE
            = "This is not a Volunteer account, so it cannot be registered here.";
    private static final String ROLE_CHANGED_MESSAGE
            = "This account no longer has the Volunteer role, so its details cannot be "
            + "shown and it cannot be registered.";
    private static final String PROFILE_REMOVED_MESSAGE
            = "This person is no longer registered. Click Register to look up the account, "
            + "check it, then click Register again.";
    private static final String DATABASE_ERROR_MESSAGE
            = "A database error occurred. Please try again.";
    private static final String LIST_FAILED_MESSAGE
            = "The volunteer list could not be loaded. Close this page and open it again.";
    private static final String REGISTERED_TEXT = "The volunteer was registered";
    private static final String ASSIGNED_TEXT = "The task was assigned";
    private static final String LIST_REFRESH_FAILED_TEXT
            = ", but the list could not be refreshed. Close this page and open it again.";

    private final int coordinatorUserId;
    private final view.Volunteer volunteerView;
    private final VolunteerDao volunteerDAO;
    private final SkillsAvailabilityDao skillsDAO;
    private final VolunteerAssignmentDao assignmentDAO;
    /** The connection to the other modules, or null while they are not merged. */
    private final ScreenLinks screenLinks;

    /** Created by this controller at runtime. They are not in the NetBeans design. */
    private final JButton btnClearForm;
    private final JLabel lblVolunteersEmpty;

    private final DefaultTableModel tableModel = new VolunteerTableModel();
    private final FieldPlaceholder nameText;
    private final FieldPlaceholder phoneText;
    private final FieldPlaceholder emailText;
    private final FieldPlaceholder locationText;
    private final FieldPlaceholder searchText;

    private List<Volunteer> allVolunteers = new ArrayList<>();
    private final Map<Integer, SkillsAvailability> selectionsByVolunteerId = new HashMap<>();
    private final Map<Integer, List<VolunteerAssignment>> assignmentsByVolunteerId
            = new HashMap<>();
    /** The volunteer behind each table row, in table model order. */
    private final List<Volunteer> displayedVolunteers = new ArrayList<>();
    private boolean volunteerListLoaded;
    private boolean changingTableSelection;

    private final FilterCategory skillFilter = new FilterCategory("Skills", 150);
    private final FilterCategory dayFilter = new FilterCategory("Days", 134);
    private final FilterCategory timeFilter = new FilterCategory("Times", 138);
    private final FilterCategory locationFilter = new FilterCategory("Location", 124);
    private final FilterCategory statusFilter = new FilterCategory("Status", 128);
    private final List<FilterCategory> filterCategories = Arrays.asList(
            skillFilter, dayFilter, timeFilter, locationFilter, statusFilter);
    /** The check boxes of the open Filters popup. */
    private final List<JCheckBox> filterBoxes = new ArrayList<>();

    /** The open assignment dialog, or null. */
    private AssignmentDialog assignmentDialog;

    /** The account confirmed for the email in the form, or null. */
    private VolunteerDetails target;
    /** The account that the phone and location in the form belong to, or NO_USER. */
    private int contactUserId = NO_USER;
    /** Phone and location put aside when the email changed, or null. */
    private ContactDraft contactDraft;

    /** A worker's answer is used only while its number is still the current one. */
    private int screenSession;
    private int listRequest;
    private int targetRequest;
    private int assignmentRequest;
    private int badgeRequest;

    private boolean opening;
    private boolean lookingUp;
    private boolean registering;
    private boolean assigning;
    private boolean refreshingAssignment;
    /** True after the database said that the signed-in user is no longer a Coordinator. */
    private boolean accessRefused;
    /** The result of a save that finished after its screen was closed, or null. */
    private String lateMessage;
    private Color lateColor;

    /** For use without the other modules: hidden badge, no notifications, no navigation. */
    public VolunteerController(int coordinatorUserId, view.Volunteer volunteerView,
                               VolunteerDao volunteerDAO, SkillsAvailabilityDao skillsDAO,
                               VolunteerAssignmentDao assignmentDAO) {
        this(coordinatorUserId, volunteerView, volunteerDAO, skillsDAO, assignmentDAO, null);
    }

    /**
     * Creates the runtime components first and then connects every listener once. It must
     * run on the EDT because it changes Swing components. It does not use the database.
     */
    public VolunteerController(int coordinatorUserId, view.Volunteer volunteerView,
                               VolunteerDao volunteerDAO, SkillsAvailabilityDao skillsDAO,
                               VolunteerAssignmentDao assignmentDAO,
                               ScreenLinks screenLinks) {
        // Step 1: check everything before the View is changed.
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException(
                    "Create this controller on the Event Dispatch Thread.");
        }
        if (coordinatorUserId <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be a positive number, but was: " + coordinatorUserId);
        }
        this.coordinatorUserId = coordinatorUserId;
        this.volunteerView = Objects.requireNonNull(volunteerView, "volunteerView");
        this.volunteerDAO = Objects.requireNonNull(volunteerDAO, "volunteerDAO");
        this.skillsDAO = Objects.requireNonNull(skillsDAO, "skillsDAO");
        this.assignmentDAO = Objects.requireNonNull(assignmentDAO, "assignmentDAO");
        this.screenLinks = screenLinks;
        claimView();

        // Step 2: create and prepare everything the listeners use.
        styleTopBar();
        styleSidebar(volunteerView.getVolunteersNavigationButton());
        btnClearForm = createClearFormButton();
        lblVolunteersEmpty = createVolunteersEmptyLabel();
        nameText = new FieldPlaceholder(volunteerView.getFullNameField(), NAME_HINT);
        phoneText = new FieldPlaceholder(volunteerView.getPhoneField(), PHONE_HINT);
        emailText = new FieldPlaceholder(volunteerView.getEmailField(), EMAIL_HINT);
        locationText = new FieldPlaceholder(volunteerView.getLocationField(), LOCATION_HINT);
        searchText = new FieldPlaceholder(volunteerView.getSearchField(), SEARCH_HINT);
        prepareDesignedComponents();
        prepareTable();
        styleCards();

        // Step 3: connect one named listener to each button and field.
        volunteerView.addRegisterListener(new RegisterListener());
        btnClearForm.addActionListener(new ClearFormListener());
        volunteerView.addViewSkillsListener(new ViewSkillsListener());
        volunteerView.addViewDaysListener(new ViewDaysListener());
        volunteerView.addViewTimesListener(new ViewTimesListener());
        volunteerView.addFilterListener(new FilterListener());
        volunteerView.addFiltersIconListener(new FiltersIconListener());
        volunteerView.addSkillsArrowListener(new SkillsArrowListener());
        volunteerView.addDaysArrowListener(new DaysArrowListener());
        volunteerView.addTimesArrowListener(new TimesArrowListener());

        volunteerView.addEmailEnterListener(new EmailEnterListener());
        volunteerView.addEmailChangeListener(new EmailChangeListener());
        volunteerView.addEmailFocusListener(emailText);
        volunteerView.addEmailFocusListener(new EmailFocusListener());
        volunteerView.addPhoneFocusListener(phoneText);
        volunteerView.addLocationFocusListener(locationText);

        volunteerView.addSearchListener(new SearchListener());
        volunteerView.addSearchEnterListener(new SearchEnterListener());
        volunteerView.addSearchFocusListener(searchText);
        volunteerView.addSearchIconListener(new SearchIconListener());
        volunteerView.addVolunteerSelectionListener(new VolunteerSelectionListener());

        volunteerView.addBellListener(new BellListener());
        volunteerView.addDashboardListener(new DashboardListener());
        volunteerView.addIncidentListener(new IncidentListener());
        volunteerView.addAidRequestListener(new AidRequestListener());
        volunteerView.addInventoryListener(new InventoryListener());
        volunteerView.addAllocationListener(new AllocationListener());
        volunteerView.addSheltersListener(new SheltersListener());
        volunteerView.addDonationsListener(new DonationsListener());
        volunteerView.addReportsListener(new ReportsListener());
        volunteerView.addProfileSettingsListener(new ProfileSettingsListener());
        volunteerView.addLogOutListener(new LogOutListener());
        volunteerView.addVolunteersNavigationListener(new VolunteersNavigationListener());

        TaskCellListener taskCellListener = new TaskCellListener();
        volunteerView.addTableMouseListener(taskCellListener);
        volunteerView.addTableMouseMotionListener(taskCellListener);
        volunteerView.addTableKeyListener(new TaskKeyListener());
        volunteerView.addWindowListener(new CloseWindowListener());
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
        if (volunteerView.isVisible()) {
            volunteerView.toFront();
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
        closeAssignmentDialog();
        volunteerView.setVisible(false);
        disposeIfIdle();
    }

    /** Makes every answer that is still on its way too old to change the screen. */
    private void ignorePendingAnswers() {
        screenSession++;
        listRequest++;
        targetRequest++;
        assignmentRequest++;
        badgeRequest++;
        opening = false;
        lookingUp = false;
    }

    /** Waits for a running save, because Java may exit when the last window is gone. */
    private void disposeIfIdle() {
        if (!registering && !assigning && !volunteerView.isVisible()) {
            volunteerView.dispose();
        }
    }

    private void showScreen(UserAccount coordinator) {
        volunteerView.setAvatarText(DisplayText.initials(coordinator.getFullName()));
        volunteerView.setUserName(coordinator.getFullName());
        volunteerView.setUserRole(coordinator.getRole());
        volunteerView.getUserNameLabel().setToolTipText(
                DisplayText.wrapped(coordinator.getFullName(), TOOLTIP_WIDTH));

        accessRefused = false;
        hideUnreadCount();
        refreshUnreadCount();
        clearForm();
        clearVolunteerList();
        clearFilters();
        if (registering) {
            showMessage("The last registration is still being saved...", INFO_COLOR);
        } else if (assigning) {
            showMessage("The last assignment is still being saved...", INFO_COLOR);
        } else {
            showLateMessage();
        }

        volunteerView.setLocationRelativeTo(null);
        volunteerView.setVisible(true);
        clearFirstFocus();
        loadVolunteerList(null);
    }

    /**
     * Removes every volunteer's data from the screen and locks it. Opening the screen again
     * checks the role again.
     */
    private void refuseAccess(String message) {
        listRequest++;
        assignmentRequest++;
        accessRefused = true;
        hideUnreadCount();
        MenuSelectionManager.defaultManager().clearSelectedPath();
        closeAssignmentDialog();
        clearForm();
        clearVolunteerList();
        clearFilters();
        showVolunteersEmptyMessage("The volunteer list is not available.");
        showMessage(message, ERROR_COLOR);
    }

    /** Frees the window that was never shown, otherwise Java would keep running unseen. */
    private void showOpenError(String message) {
        disposeIfIdle();
        JOptionPane.showMessageDialog(null, message, "ResQDesk", JOptionPane.ERROR_MESSAGE);
    }

    // ----- Styling: top bar, sidebar and cards -----

    private void styleTopBar() {
        JPanel topBar = volunteerView.getTopBarPanel();
        styleField(volunteerView.getSearchField(), new Insets(6, 36, 6, 10));

        JButton filtersButton = volunteerView.getFiltersButton();
        place(topBar, filtersButton, 374, 14, 94, 36);
        styleButton(filtersButton, Color.WHITE, LINE_COLOR, new Insets(0, 34, 0, 8));
        for (Component component : topBar.getComponents()) {
            // The icon has no name of its own here: it is the label inside the button.
            if (component instanceof JLabel
                    && filtersButton.getBounds().contains(component.getBounds())) {
                place(topBar, component, 386, 23, 18, 18);
            }
        }

        JButton bell = volunteerView.getNotificationsButton();
        styleButton(bell, Color.WHITE, null, new Insets(0, 0, 0, 0));
        bell.setToolTipText("Notifications");

        JLabel avatar = volunteerView.getAvatarLabel();
        avatar.setUI(new RoundedLabelUI(GREEN_LINE));
        avatar.setOpaque(false);
        avatar.setBackground(LIGHT_GREEN);
        avatar.setForeground(PRIMARY_COLOR);

        JLabel badge = volunteerView.getBadgeCountLabel();
        badge.setUI(new RoundedLabelUI(null));
        badge.setOpaque(false);
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.setVisible(false);

        place(topBar, volunteerView.getUserNameLabel(), 930, 14, 124, 18);
        place(topBar, volunteerView.getUserRoleLabel(), 930, 32, 124, 16);
    }

    /** The active item belongs to this screen. It does not depend on the last click. */
    private void styleSidebar(JToggleButton activeItem) {
        JPanel sidebar = volunteerView.getSidebarPanel();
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
        volunteerView.getRootPane().setFocusable(true);
        volunteerView.getRootPane().requestFocusInWindow();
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
        if (accessRefused) {
            return;
        }

        if (screenLinks == null) {
            showUnreadCount(DEMONSTRATION_COUNT);
            // The tooltip must not claim that these are real unread notifications.
            volunteerView.getNotificationsButton().setToolTipText("Notifications");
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
        JLabel badge = volunteerView.getBadgeCountLabel();
        String text = count == null ? "?"
                : count > MAX_SHOWN_COUNT ? MAX_SHOWN_COUNT + "+" : String.valueOf(count);
        int textWidth = badge.getFontMetrics(badge.getFont()).stringWidth(text);
        int width = Math.max(BADGE_HEIGHT, textWidth + 10);
        if (text.length() == 1) {
            width = BADGE_HEIGHT;
        }

        badge.setText(text);
        badge.setBackground(count == null ? DISABLED_TEXT_COLOR : BADGE_COLOR);
        volunteerView.getNotificationsButton().setToolTipText(count == null
                ? "The number of unread notifications could not be read."
                : "Notifications: " + count + " unread");
        place(volunteerView.getTopBarPanel(), badge,
                Math.min(BADGE_LEFT, BADGE_RIGHT_LIMIT - width),
                BADGE_TOP, width, BADGE_HEIGHT);
        badge.setVisible(count == null || count > 0);
    }

    /** Without a number and without a claim. An answer that is still on its way is ignored. */
    private void hideUnreadCount() {
        badgeRequest++;
        volunteerView.getBadgeCountLabel().setVisible(false);
        volunteerView.getNotificationsButton().setToolTipText("Notifications");
    }

    /** A destination that is not available yet does nothing. This screen simply stays open. */
    private void openScreen(ScreenLinks.Screen screen) {
        styleSidebarSelection();
        if (screenLinks != null) {
            screenLinks.openScreen(
                    screen, coordinatorUserId, new ReturnCallback(screenSession));
        }
    }

    /** A click on a sidebar item selects it. Only the item of this screen stays selected. */
    private void styleSidebarSelection() {
        for (Component component : volunteerView.getSidebarPanel().getComponents()) {
            if (component instanceof JToggleButton) {
                ((JToggleButton) component).setSelected(
                        component == volunteerView.getVolunteersNavigationButton());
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
            } else if (session == screenSession && volunteerView.isVisible()) {
                refreshUnreadCount();
            }
        }
    }

    // ----- Styling: this screen -----

    private void styleCards() {
        JPanel volunteersCard = volunteerView.getVolunteersCardPanel();
        JPanel registerCard = volunteerView.getRegisterCardPanel();
        styleCard(volunteersCard);
        styleCard(registerCard);
        styleCardLabels(volunteersCard);
        styleCardLabels(registerCard);
        arrangeRegisterCard(registerCard);

        for (JTextField field : Arrays.asList(volunteerView.getFullNameField(),
                volunteerView.getPhoneField(), volunteerView.getEmailField(),
                volunteerView.getLocationField())) {
            styleField(field, new Insets(4, 12, 4, 12));
        }
        for (JButton button : Arrays.asList(volunteerView.getViewSkillsButton(),
                volunteerView.getViewDaysButton(), volunteerView.getViewTimesButton())) {
            styleButton(button, READ_ONLY_COLOR, LINE_COLOR, new Insets(0, 12, 0, 36));
            button.setForeground(INFO_COLOR);
        }
        stylePrimaryButton(volunteerView.getRegisterButton());
        styleButton(btnClearForm, Color.WHITE, null, new Insets(0, 4, 0, 4));
        updateFormState();
    }

    private void styleCardLabels(JPanel card) {
        for (Component component : card.getComponents()) {
            if (component instanceof JLabel) {
                Font font = component.getFont();
                component.setFont(new Font(FONT_NAME, font.getStyle(), font.getSize()));
            }
        }
    }

    /**
     * The design puts the title at the very top of the card. This gives the title some space
     * and moves the seven fields a little closer together. Nothing is added or removed.
     */
    private void arrangeRegisterCard(JPanel card) {
        int designedTop = 32;
        int designedStep = 66;
        int top = 48;
        int step = 62;

        for (Component component : card.getComponents()) {
            Rectangle bounds = component.getBounds();
            if (component == btnClearForm) {
                place(card, component, 240, 16, 78, 24);
            } else if (component == volunteerView.getRegisterButton()) {
                place(card, component, bounds.x, 494, bounds.width, bounds.height);
            } else if (bounds.y < designedTop) {
                // The title ends before "Clear form" begins.
                place(card, component, bounds.x, 15, 212, bounds.height);
            } else {
                int row = (bounds.y - designedTop) / designedStep;
                int inRow = bounds.y - designedTop - row * designedStep;
                place(card, component, bounds.x, top + row * step + inRow,
                        bounds.width, bounds.height);
            }
        }
    }

    /** White: can be changed. Grey: only for reading, or locked at the moment. */
    private static void styleFieldState(JTextField field) {
        field.setBackground(!field.isEnabled() ? DISABLED_COLOR
                : field.isEditable() ? Color.WHITE : READ_ONLY_COLOR);
    }

    // ----- Runtime components -----

    /**
     * A second controller for the same View would connect every listener twice. The mark is
     * only a flag, because this controller is not complete yet while its constructor runs.
     */
    private void claimView() {
        JRootPane rootPane = volunteerView.getRootPane();
        if (rootPane.getClientProperty(CONTROLLER_PROPERTY) != null) {
            throw new IllegalStateException("This View already has a controller.");
        }
        rootPane.putClientProperty(CONTROLLER_PROPERTY, Boolean.TRUE);
    }

    private JButton createClearFormButton() {
        JButton button = new JButton("Clear form");
        button.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        button.setForeground(SUCCESS_COLOR);
        button.setHorizontalAlignment(SwingConstants.RIGHT);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setContentAreaFilled(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JPanel registerCard = volunteerView.getRegisterCardPanel();
        registerCard.add(button, new AbsoluteConstraints(246, 3, 70, 22));
        registerCard.revalidate();
        registerCard.repaint();
        return button;
    }

    private JLabel createVolunteersEmptyLabel() {
        JLabel label = new JLabel();
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        label.setForeground(MUTED_COLOR);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setVisible(false);

        JPanel volunteersCard = volunteerView.getVolunteersCardPanel();
        volunteersCard.add(label, new AbsoluteConstraints(24, 270, 608, 30), 0);
        volunteersCard.revalidate();
        volunteersCard.repaint();
        return label;
    }

    private void prepareDesignedComponents() {
        // The window's X button goes through close(), like every other way of closing.
        volunteerView.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        volunteerView.getFullNameField().setEditable(false);

        showAsPlainText(volunteerView.getUserNameLabel());
        showAsPlainText(volunteerView.getViewSkillsButton());
        showAsPlainText(volunteerView.getViewDaysButton());
        showAsPlainText(volunteerView.getViewTimesButton());

        String tooltip = DisplayText.wrapped(VOLUNTEER_SUPPLIED_MESSAGE, TOOLTIP_WIDTH);
        volunteerView.getSkillsLabel().setToolTipText(tooltip);
        volunteerView.getAvailabilityLabel().setToolTipText(tooltip);
        volunteerView.getAvailableTimeLabel().setToolTipText(tooltip);
    }

    /** Swing would format text that starts with "<html>". Database text is never formatted. */
    private static void showAsPlainText(JComponent component) {
        component.putClientProperty("html.disable", Boolean.TRUE);
    }

    private void prepareTable() {
        volunteerView.setVolunteerTableModel(tableModel);

        JTable table = volunteerView.getVolunteersTable();
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(Object.class, new PlainTextCellRenderer());
        table.setFont(new Font(FONT_NAME, Font.PLAIN, 13));
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(SELECTED_ROW_COLOR);
        table.setSelectionForeground(TEXT_COLOR);

        JTableHeader header = table.getTableHeader();
        header.setDefaultRenderer(new HeaderRenderer());
        header.setPreferredSize(new Dimension(0, 40));
        header.setBackground(HEADER_COLOR);

        JScrollPane scrollPane = (JScrollPane) SwingUtilities.getAncestorOfClass(
                JScrollPane.class, table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        styleScrollBar(scrollPane);
        place(volunteerView.getVolunteersCardPanel(), scrollPane, 1, 60, 654, 482);

        table.getColumnModel().getColumn(STATUS_COLUMN)
                .setCellRenderer(new StatusCellRenderer());
        table.getColumnModel().getColumn(TASK_COLUMN).setCellRenderer(new TaskCellRenderer());
        for (int column = 0; column < TABLE_COLUMN_WIDTHS.length; column++) {
            table.getColumnModel().getColumn(column)
                    .setPreferredWidth(TABLE_COLUMN_WIDTHS[column]);
        }
    }

    // ----- Volunteers list -----

    /** savedText: what was saved just before, so that every message still says it, or null. */
    private void loadVolunteerList(String savedText) {
        listRequest++;
        if (!volunteerListLoaded) {
            showVolunteersEmptyMessage("Loading volunteers...");
        }
        new LoadListTask(listRequest, savedText).execute();
    }

    private void clearVolunteerList() {
        allVolunteers = new ArrayList<>();
        selectionsByVolunteerId.clear();
        assignmentsByVolunteerId.clear();
        for (FilterCategory category : filterCategories) {
            category.options.clear();
        }
        volunteerListLoaded = false;
        showRows(new ArrayList<Volunteer>());
        volunteerView.setVolunteerCount("");
    }

    private void showVolunteerList(VolunteerListData data) {
        allVolunteers = data.volunteers;
        selectionsByVolunteerId.clear();
        for (SkillsAvailability selections : data.selections) {
            selectionsByVolunteerId.put(selections.getVolunteerId(), selections);
        }
        assignmentsByVolunteerId.clear();
        for (VolunteerAssignment assignment : data.assignments) {
            int volunteerId = assignment.getVolunteerId();
            assignmentsByVolunteerId.putIfAbsent(
                    volunteerId, new ArrayList<VolunteerAssignment>());
            assignmentsByVolunteerId.get(volunteerId).add(assignment);
        }
        updateFilterOptions(data);
        volunteerListLoaded = true;
        if (accessRefused) {
            accessRefused = false;
            refreshUnreadCount();
        }
        updateFormState();
        applySearchAndFilters();
    }

    private void showListError(String message) {
        if (!volunteerListLoaded) {
            showVolunteersEmptyMessage("The volunteer list could not be loaded.");
        }
        showMessage(message, ERROR_COLOR);
    }

    /** Shows the volunteers that match the search text and every filter category in use. */
    private void applySearchAndFilters() {
        updateFiltersButton();
        if (!volunteerListLoaded) {
            return;
        }

        String query = toKey(searchText.getValue());
        List<Volunteer> matches = new ArrayList<>();
        for (Volunteer volunteer : allVolunteers) {
            if (matchesSearch(volunteer, query) && matchesFilters(volunteer)) {
                matches.add(volunteer);
            }
        }

        showRows(matches);
        volunteerView.setVolunteerCount(formatVolunteerCount(matches.size()));
        showVolunteersEmptyMessage(getEmptyMessage());
    }

    /** Looks in the complete saved data, not in the short text of the table cells. */
    private boolean matchesSearch(Volunteer volunteer, String query) {
        if (query.isEmpty()) {
            return true;
        }

        SkillsAvailability selections = getSelections(volunteer);
        List<String> texts = new ArrayList<>();
        texts.add(volunteer.getFullName());
        texts.add(volunteer.getLocation());
        texts.addAll(DisplayText.skillNames(selections.getSkills()));
        texts.addAll(DisplayText.optionNames(selections.getDays()));
        texts.add(DisplayText.daysSummary(selections.getDays()));
        texts.addAll(DisplayText.optionNames(selections.getTimes()));
        texts.addAll(getStatusLabels(volunteer));
        for (VolunteerAssignment assignment : getAssignments(volunteer)) {
            texts.add(assignment.getTaskName());
        }

        for (String text : texts) {
            if (toKey(text).contains(query)) {
                return true;
            }
        }
        return false;
    }

    /** Letter case and extra spaces do not matter in a search or a filter. */
    private static String toKey(String text) {
        return text == null
                ? "" : text.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private void focusSearchField() {
        volunteerView.getSearchField().requestFocusInWindow();
    }

    /** Changes the rows and the list behind them together, without reporting a selection. */
    private void showRows(List<Volunteer> volunteers) {
        changingTableSelection = true;
        try {
            displayedVolunteers.clear();
            tableModel.setRowCount(0);
            for (Volunteer volunteer : volunteers) {
                displayedVolunteers.add(volunteer);
                tableModel.addRow(createRow(volunteer));
            }
            selectTargetRow();
        } finally {
            changingTableSelection = false;
        }
    }

    private Object[] createRow(Volunteer volunteer) {
        SkillsAvailability selections = getSelections(volunteer);
        List<String> skills = DisplayText.skillNames(selections.getSkills());

        return new Object[]{
            volunteer.getFullName() == null ? "" : volunteer.getFullName(),
            skills.isEmpty() ? "Not provided" : DisplayText.shortList(skills, 1),
            formatAvailability(selections),
            formatTask(volunteer),
            getStatusLabel(volunteer)
        };
    }

    private String formatAvailability(SkillsAvailability selections) {
        String days = DisplayText.daysSummary(selections.getDays());
        String times = DisplayText.shortList(
                DisplayText.optionNames(selections.getTimes()), 1);

        if (days.isEmpty() && times.isEmpty()) {
            return "Not provided";
        }
        if (days.isEmpty()) {
            return times + " (no days)";
        }
        if (times.isEmpty()) {
            return days + " (no times)";
        }
        return days + ", " + times;
    }

    private SkillsAvailability getSelections(Volunteer volunteer) {
        SkillsAvailability selections
                = selectionsByVolunteerId.get(volunteer.getVolunteerId());
        return selections == null ? new SkillsAvailability() : selections;
    }

    private String getEmptyMessage() {
        if (!displayedVolunteers.isEmpty()) {
            return "";
        }
        return allVolunteers.isEmpty()
                ? "No volunteers are registered yet."
                : "No volunteers match your search or filters.";
    }

    private void showVolunteersEmptyMessage(String message) {
        lblVolunteersEmpty.setText(message);
        lblVolunteersEmpty.setVisible(!message.isEmpty());
    }

    private String formatVolunteerCount(int count) {
        return count == 1 ? "1 Volunteer" : count + " Volunteers";
    }

    // ----- Task and Status columns -----

    private List<VolunteerAssignment> getAssignments(Volunteer volunteer) {
        List<VolunteerAssignment> assignments
                = assignmentsByVolunteerId.get(volunteer.getVolunteerId());
        return assignments == null ? new ArrayList<VolunteerAssignment>() : assignments;
    }

    /**
     * Chooses the one assignment that the table shows: the earliest one in progress,
     * otherwise the earliest assigned one, otherwise the one completed last today. "Earliest"
     * goes by task date, then time of day, then ID, which is the order of the DAO.
     */
    private VolunteerAssignment getShownAssignment(Volunteer volunteer) {
        VolunteerAssignment assigned = null;
        VolunteerAssignment completed = null;

        for (VolunteerAssignment assignment : getAssignments(volunteer)) {
            if (hasStatus(assignment, VolunteerAssignmentDao.STATUS_IN_PROGRESS)) {
                return assignment;
            }
            if (hasStatus(assignment, VolunteerAssignmentDao.STATUS_ASSIGNED)) {
                assigned = assigned == null ? assignment : assigned;
            } else if (completed == null || completed.getCompletedAt() == null
                    || (assignment.getCompletedAt() != null && !assignment.getCompletedAt()
                            .isBefore(completed.getCompletedAt()))) {
                completed = assignment;
            }
        }
        return assigned != null ? assigned : completed;
    }

    private static boolean hasStatus(VolunteerAssignment assignment, String status) {
        return status.equals(assignment.getStatus());
    }

    private static boolean isActive(VolunteerAssignment assignment) {
        return hasStatus(assignment, VolunteerAssignmentDao.STATUS_ASSIGNED)
                || hasStatus(assignment, VolunteerAssignmentDao.STATUS_IN_PROGRESS);
    }

    /** Example: "Evacuation +1", or "Assign" when there is no task to show. */
    private String formatTask(Volunteer volunteer) {
        VolunteerAssignment shown = getShownAssignment(volunteer);
        if (shown == null) {
            return getTaskAction(volunteer);
        }

        int otherTasks = 0;
        for (VolunteerAssignment assignment : getAssignments(volunteer)) {
            if (assignment != shown && isActive(assignment)) {
                otherTasks++;
            }
        }
        return otherTasks == 0 ? shown.getTaskName()
                : DisplayText.shorten(shown.getTaskName(), TASK_CELL_LENGTH) + " +" + otherTasks;
    }

    /** Without saved days and times nothing can be assigned, so the link only says View. */
    private String getTaskAction(Volunteer volunteer) {
        return hasAvailability(getSelections(volunteer)) ? ASSIGN_ACTION : VIEW_ACTION;
    }

    private static boolean hasAvailability(SkillsAvailability selections) {
        return !selections.getDays().isEmpty() && !selections.getTimes().isEmpty();
    }

    private String getStatusLabel(Volunteer volunteer) {
        VolunteerAssignment shown = getShownAssignment(volunteer);
        if (shown != null) {
            return DisplayText.assignmentStatus(shown.getStatus());
        }
        return hasAvailability(getSelections(volunteer))
                ? AVAILABLE_LABEL : NO_AVAILABILITY_LABEL;
    }

    /**
     * The label in the table first, then the labels of the other current assignments, which
     * the table has no room for. Current means active or completed today, as in the DAO.
     */
    private Set<String> getStatusLabels(Volunteer volunteer) {
        Set<String> labels = new LinkedHashSet<>();
        labels.add(getStatusLabel(volunteer));
        for (VolunteerAssignment assignment : getAssignments(volunteer)) {
            labels.add(DisplayText.assignmentStatus(assignment.getStatus()));
        }
        return labels;
    }

    private String getTaskTooltip(Volunteer volunteer) {
        List<String> lines = new ArrayList<>();
        for (VolunteerAssignment assignment : getAssignments(volunteer)) {
            lines.add(formatAssignment(assignment));
        }
        lines.add(hasAvailability(getSelections(volunteer))
                ? "Click to see all tasks or assign a new one."
                : "Click to see all tasks. A task can be assigned after the volunteer has "
                + "saved days and times.");
        return String.join("; ", lines);
    }

    private static String formatAssignment(VolunteerAssignment assignment) {
        return DisplayText.date(assignment.getTaskDate()) + ", " + assignment.getTimeName()
                + " | " + assignment.getTaskName()
                + " | " + DisplayText.assignmentStatus(assignment.getStatus())
                + " | " + assignment.getLocation();
    }

    // ----- Filters -----

    /**
     * The choices come from the database: the standard skills, days and times, and the
     * custom skills and locations of the volunteers in the list.
     */
    private void updateFilterOptions(VolunteerListData data) {
        for (FilterCategory category : filterCategories) {
            category.options.clear();
        }
        for (Skill skill : data.predefinedSkills) {
            skillFilter.addOption(toKey(skill.getSkillName()), skill.getSkillName());
        }

        Map<String, String> customSkills = new TreeMap<>();
        Map<String, String> locations = new TreeMap<>();
        for (Volunteer volunteer : data.volunteers) {
            for (Skill skill : getSelections(volunteer).getSkills()) {
                customSkills.putIfAbsent(toKey(skill.getSkillName()), skill.getSkillName());
            }
            locations.putIfAbsent(toKey(volunteer.getLocation()), volunteer.getLocation());
        }
        for (Map.Entry<String, String> skill : customSkills.entrySet()) {
            skillFilter.addOption(skill.getKey(), skill.getValue());
        }
        for (Map.Entry<String, String> location : locations.entrySet()) {
            locationFilter.addOption(location.getKey(), location.getValue());
        }
        for (AvailabilityOption day : data.days) {
            dayFilter.addOption(toKey(day.getOptionName()), day.getOptionName());
        }
        for (AvailabilityOption time : data.times) {
            timeFilter.addOption(toKey(time.getOptionName()), time.getOptionName());
        }
        for (String status : Arrays.asList(AVAILABLE_LABEL,
                DisplayText.assignmentStatus(VolunteerAssignmentDao.STATUS_ASSIGNED),
                DisplayText.assignmentStatus(VolunteerAssignmentDao.STATUS_IN_PROGRESS),
                DisplayText.assignmentStatus(VolunteerAssignmentDao.STATUS_COMPLETED),
                NO_AVAILABILITY_LABEL)) {
            statusFilter.addOption(toKey(status), status);
        }
        skillFilter.addOption(NONE_KEY, "No skills saved");
        dayFilter.addOption(NONE_KEY, "No days selected");
        timeFilter.addOption(NONE_KEY, "No times selected");
    }

    /** One match inside a category is enough, but every category in use must match. */
    private boolean matchesFilters(Volunteer volunteer) {
        SkillsAvailability selections = getSelections(volunteer);
        return skillFilter.matches(DisplayText.skillNames(selections.getSkills()))
                && dayFilter.matches(DisplayText.optionNames(selections.getDays()))
                && timeFilter.matches(DisplayText.optionNames(selections.getTimes()))
                && locationFilter.matches(Arrays.asList(volunteer.getLocation()))
                && statusFilter.matches(getStatusLabels(volunteer));
    }

    private void filterToggled(FilterCategory category, String key, String label) {
        if (category.selected.remove(key) == null) {
            category.selected.put(key, label);
        }
        applySearchAndFilters();
    }

    private void clearFilters() {
        for (FilterCategory category : filterCategories) {
            category.selected.clear();
        }
        for (JCheckBox box : filterBoxes) {
            box.setSelected(false);
        }
        applySearchAndFilters();
    }

    private void updateFiltersButton() {
        int count = 0;
        for (FilterCategory category : filterCategories) {
            count += category.selected.size();
        }

        JButton button = volunteerView.getFiltersButton();
        button.setForeground(count == 0 ? FILTERS_COLOR : SUCCESS_COLOR);
        button.setBackground(count == 0 ? Color.WHITE : LIGHT_GREEN);
        button.setToolTipText(count == 0 ? null
                : count == 1 ? "1 filter is active" : count + " filters are active");
    }

    private void showFiltersPopup() {
        if (accessRefused || !volunteerListLoaded) {
            return;
        }

        JPanel columns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        columns.setBackground(Color.WHITE);
        filterBoxes.clear();
        for (FilterCategory category : filterCategories) {
            columns.add(createFilterColumn(category));
        }

        JButton btnClearFilters = new JButton("Clear all");
        btnClearFilters.addActionListener(new ClearFiltersListener());
        styleSecondaryButton(btnClearFilters);
        JButton btnCloseFilters = new JButton("Done");
        btnCloseFilters.addActionListener(new CloseFiltersListener());
        stylePrimaryButton(btnCloseFilters);
        btnCloseFilters.setFont(new Font(FONT_NAME, Font.BOLD, 13));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        buttons.setBackground(Color.WHITE);
        buttons.add(btnClearFilters);
        buttons.add(btnCloseFilters);

        JPopupMenu popup = new JPopupMenu();
        popup.setLayout(new BorderLayout());
        stylePopup(popup);
        popup.add(columns, BorderLayout.CENTER);
        popup.add(buttons, BorderLayout.SOUTH);
        JButton anchor = volunteerView.getFiltersButton();
        // The popup is wide, so it starts further left when it would leave the window.
        int space = volunteerView.getContentPane().getWidth() - SwingUtilities.convertPoint(
                anchor, 0, 0, volunteerView.getContentPane()).x - 8;
        popup.show(anchor, Math.min(0, space - popup.getPreferredSize().width),
                anchor.getHeight() + 2);
    }

    private JPanel createFilterColumn(FilterCategory category) {
        // A chosen value stays in the list even when no volunteer has it any more.
        Map<String, String> choices = new LinkedHashMap<>(category.options);
        for (Map.Entry<String, String> chosen : category.selected.entrySet()) {
            choices.putIfAbsent(chosen.getKey(), chosen.getValue());
        }

        JPanel boxes = new JPanel(new GridLayout(0, 1));
        boxes.setBackground(Color.WHITE);
        for (Map.Entry<String, String> choice : choices.entrySet()) {
            JCheckBox box = new JCheckBox();
            showAsPlainText(box);
            box.setText(DisplayText.shorten(choice.getValue(), FILTER_NAME_LENGTH));
            box.setToolTipText(DisplayText.wrapped(choice.getValue(), TOOLTIP_WIDTH));
            box.setBackground(Color.WHITE);
            box.setFont(new Font(FONT_NAME, Font.PLAIN, 12));
            box.setForeground(TEXT_COLOR);
            box.setIcon(new CheckBoxIcon());
            box.setIconTextGap(6);
            box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            box.setSelected(category.selected.containsKey(choice.getKey()));
            box.addActionListener(new FilterToggleListener(
                    category, choice.getKey(), choice.getValue()));
            boxes.add(box);
            filterBoxes.add(box);
        }
        boxes.setPreferredSize(new Dimension(
                category.width - 14, choices.size() * FILTER_ROW_HEIGHT));

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Color.WHITE);
        top.add(boxes, BorderLayout.NORTH);
        JScrollPane scrollPane = new JScrollPane(top,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(FILTER_ROW_HEIGHT);
        styleScrollBar(scrollPane);
        scrollPane.setPreferredSize(new Dimension(category.width, FILTER_LIST_HEIGHT));

        JLabel title = new JLabel(category.title);
        title.setFont(new Font(FONT_NAME, Font.BOLD, 13));
        title.setForeground(SUCCESS_COLOR);
        title.setBorder(BorderFactory.createEmptyBorder(2, 4, 4, 0));
        JPanel column = new JPanel(new BorderLayout(0, 4));
        column.setBackground(Color.WHITE);
        column.add(title, BorderLayout.NORTH);
        column.add(scrollPane, BorderLayout.CENTER);
        return column;
    }

    // ----- Table rows -----

    /** Returns the volunteer in a visible table row, or null when there is no such row. */
    private Volunteer getVolunteerAt(int viewRow) {
        int modelRow = toModelRow(viewRow);
        return modelRow >= 0 && modelRow < displayedVolunteers.size()
                ? displayedVolunteers.get(modelRow) : null;
    }

    private int toModelRow(int viewRow) {
        JTable table = volunteerView.getVolunteersTable();
        return viewRow >= 0 && viewRow < table.getRowCount()
                ? table.convertRowIndexToModel(viewRow) : NO_ROW;
    }

    private String getCellTooltip(int viewRow, int viewColumn) {
        JTable table = volunteerView.getVolunteersTable();
        Volunteer volunteer = getVolunteerAt(viewRow);
        if (volunteer == null || viewColumn < 0 || viewColumn >= table.getColumnCount()) {
            return null;
        }

        SkillsAvailability selections = getSelections(volunteer);
        String days = String.join(", ", DisplayText.optionNames(selections.getDays()));
        String times = String.join(", ", DisplayText.optionNames(selections.getTimes()));
        String text = null;

        switch (table.convertColumnIndexToModel(viewColumn)) {
            case NAME_COLUMN:
                text = volunteer.getFullName();
                break;
            case SKILL_COLUMN:
                text = String.join(", ", DisplayText.skillNames(selections.getSkills()));
                break;
            case AVAILABILITY_COLUMN:
                text = days.isEmpty() || times.isEmpty() ? days + times : days + " | " + times;
                break;
            case TASK_COLUMN:
                text = getTaskTooltip(volunteer);
                break;
            case STATUS_COLUMN:
                text = String.join(", ", getStatusLabels(volunteer));
                break;
            default:
                break;
        }
        return DisplayText.wrapped(text, TOOLTIP_WIDTH);
    }

    /** Keeps the row of the volunteer in the form highlighted after the rows change. */
    private void selectTargetRow() {
        JTable table = volunteerView.getVolunteersTable();
        table.clearSelection();

        if (target == null || target.profile == null) {
            return;
        }
        for (int row = 0; row < table.getRowCount(); row++) {
            Volunteer volunteer = getVolunteerAt(row);
            if (volunteer != null
                    && volunteer.getVolunteerId() == target.profile.getVolunteerId()) {
                table.setRowSelectionInterval(row, row);
                return;
            }
        }
    }

    private void clearTableSelection() {
        changingTableSelection = true;
        try {
            volunteerView.getVolunteersTable().clearSelection();
        } finally {
            changingTableSelection = false;
        }
    }

    private void showSelectedVolunteer() {
        Volunteer volunteer
                = getVolunteerAt(volunteerView.getVolunteersTable().getSelectedRow());
        if (volunteer == null || registering) {
            return;
        }

        putContactDetailsAside();
        forgetTarget();
        emailText.setValue(volunteer.getEmail());
        startLookup(volunteer.getUserId(), volunteer.getEmail());
    }

    // ----- Finding the volunteer account -----

    private void lookUpEmail() {
        String email = emailText.getValue();
        if (!isEmailValid(email)) {
            return;
        }

        forgetTarget();
        clearTableSelection();
        startLookup(NO_USER, email);
    }

    private void startLookup(int userId, String email) {
        lookingUp = true;
        showMessage("Looking up the account...", INFO_COLOR);
        new LookupTask(targetRequest, userId, email).execute();
    }

    /** Only an account that is a Volunteer at this moment becomes the target of the form. */
    private void showLookupResult(VolunteerDetails details) {
        if (details.accessRefusal != null) {
            refuseAccess(details.accessRefusal);
            return;
        }

        showCurrentEmail(details);
        if (details.account == null) {
            showNoTarget(details.fromList, details.fromList
                    ? "This account no longer exists."
                    : "No account uses this email. The person must first sign up as a "
                    + "Volunteer.");
        } else if (!AccessControl.hasRole(details.account, AccessControl.VOLUNTEER_ROLE)) {
            showNoTarget(details.fromList,
                    details.fromList ? ROLE_CHANGED_MESSAGE : NOT_A_VOLUNTEER_MESSAGE);
        } else if (details.fromList && details.profile == null) {
            showNoTarget(true, PROFILE_REMOVED_MESSAGE);
        } else {
            showTarget(details);
        }
    }

    /** A table row can hold an old email, so the form shows the one in the database now. */
    private void showCurrentEmail(VolunteerDetails details) {
        String email = emailText.getValue();
        if (details.account != null) {
            email = toFormText(details.account.getEmail());
        } else if (details.fromList) {
            email = "";
        }
        if (!email.equals(emailText.getValue())) {
            emailText.setValue(email);
        }
    }

    /** Nothing can be registered now. A table row that is out of date is loaded again. */
    private void showNoTarget(boolean staleRow, String message) {
        clearTableSelection();
        showMessage(message, ERROR_COLOR);
        if (staleRow) {
            loadVolunteerList(null);
        }
    }

    private boolean isTargetEmailShown() {
        return emailText.getValue().equals(toFormText(target.account.getEmail()));
    }

    /** The text that a form field returns for a value from the database. */
    private static String toFormText(String value) {
        return value == null ? "" : value.trim();
    }

    private void showTarget(VolunteerDetails details) {
        int userId = details.account.getUserId();
        target = details;
        nameText.setValue(details.account.getFullName());

        if (details.profile != null) {
            phoneText.setValue(details.profile.getPhone());
            locationText.setValue(details.profile.getLocation());
            showMessage("This volunteer is already registered.", INFO_COLOR);
        } else {
            restoreContactDetails(userId);
            showMessage(phoneText.getValue().isEmpty() || locationText.getValue().isEmpty()
                    ? "Account found. Enter the phone number and location, then click Register."
                    : "Account found. Check the details, then click Register.", INFO_COLOR);
        }

        contactUserId = userId;
        contactDraft = null;
        updateFormState();
    }

    /** The user changed the email, so the details in the form no longer belong to it. */
    private void emailEdited() {
        putContactDetailsAside();
        forgetTarget();
        clearTableSelection();
        showMessage("", INFO_COLOR);
    }

    /** Removes the confirmed account and ignores a lookup that is still running. */
    private void forgetTarget() {
        targetRequest++;
        lookingUp = false;
        target = null;
        nameText.setValue("");
        updateFormState();
    }

    /**
     * Takes phone and location out of the form when they belong to a confirmed account.
     * Details typed before any account was confirmed stay, because the form asks for the
     * phone number above the email.
     */
    private void putContactDetailsAside() {
        if (contactUserId == NO_USER) {
            return;
        }
        contactDraft = new ContactDraft(
                contactUserId, phoneText.getValue(), locationText.getValue());
        contactUserId = NO_USER;
        phoneText.setValue("");
        locationText.setValue("");
    }

    /** Gives an account only its own details back, and never replaces newer input. */
    private void restoreContactDetails(int userId) {
        if (contactUserId != NO_USER && contactUserId != userId) {
            phoneText.setValue("");
            locationText.setValue("");
        }
        if (contactDraft != null && contactDraft.userId == userId) {
            if (phoneText.getValue().isEmpty()) {
                phoneText.setValue(contactDraft.phone);
            }
            if (locationText.getValue().isEmpty()) {
                locationText.setValue(contactDraft.location);
            }
        }
    }

    private void clearForm() {
        forgetTarget();
        clearTableSelection();
        contactUserId = NO_USER;
        contactDraft = null;
        emailText.setValue("");
        phoneText.setValue("");
        locationText.setValue("");
        showMessage("", INFO_COLOR);
    }

    // ----- Registration -----

    private void registerVolunteer() {
        if (registering) {
            return;
        }
        if (lookingUp) {
            showMessage("Still looking up the account. Check the name, "
                    + "then click Register again.", INFO_COLOR);
            return;
        }
        if (target == null || !isTargetEmailShown()) {
            // The account is only looked up now. Registering it needs another click.
            lookUpEmail();
            return;
        }

        String phone = phoneText.getValue();
        String location = locationText.getValue();
        if (target.profile != null || !isContactValid(phone, location)) {
            return;
        }

        Volunteer volunteer = new Volunteer(
                target.account.getUserId(), target.account.getFullName(),
                phone, target.account.getEmail(), location);

        registering = true;
        updateFormState();
        showMessage("Registering...", INFO_COLOR);
        new RegisterTask(screenSession, volunteer).execute();
    }

    /** Success: clear the form, show the message and reload the table. Failure: keep the form. */
    private void showRegistrationResult(boolean registered, String message) {
        if (registered) {
            clearForm();
            loadVolunteerList(REGISTERED_TEXT);
        } else {
            updateFormState();
        }
        showMessage(message, registered ? SUCCESS_COLOR : ERROR_COLOR);
    }

    /** The screen was closed while a save was running. Its result is not lost. */
    private void keepLateResult(String savedText, String message) {
        lateMessage = lateMessage == null ? message : lateMessage + " " + message;
        lateColor = savedText != null ? SUCCESS_COLOR : ERROR_COLOR;

        if (volunteerView.isVisible()) {
            updateFormState();
            showLateMessage();
            loadVolunteerList(savedText);
        } else {
            disposeIfIdle();
        }
    }

    private void showLateMessage() {
        if (lateMessage != null) {
            showMessage(lateMessage, lateColor);
            lateMessage = null;
        }
    }

    /** Runs in the background. Returns null while the signed-in user is a Coordinator. */
    private String findAccessRefusal() throws SQLException {
        UserAccount coordinator = volunteerDAO.findAccountById(coordinatorUserId);
        return AccessControl.hasRole(coordinator, AccessControl.COORDINATOR_ROLE)
                ? null : AccessControl.explainRefusal(
                        coordinator, AccessControl.COORDINATOR_ROLE);
    }

    /** Runs in the background after the DAO refused to save, only to find the reason. */
    private String explainRefusedRegistration(Volunteer volunteer) throws SQLException {
        UserAccount account = volunteerDAO.findAccountById(volunteer.getUserId());
        if (account == null) {
            return "This account no longer exists.";
        }
        if (!AccessControl.hasRole(account, AccessControl.VOLUNTEER_ROLE)) {
            return NOT_A_VOLUNTEER_MESSAGE;
        }
        if (volunteerDAO.volunteerProfileExists(account.getUserId())) {
            return "This volunteer is already registered. Look up the email again to see "
                    + "the profile.";
        }
        return "The account was changed after you looked it up. Look up the email again.";
    }

    // ----- Assigning a task -----

    /** Returns the volunteer of the Task cell at this point, or NO_VOLUNTEER. */
    private int getTaskCellVolunteerId(Point point) {
        JTable table = volunteerView.getVolunteersTable();
        int viewColumn = table.columnAtPoint(point);
        Volunteer volunteer = getVolunteerAt(table.rowAtPoint(point));
        return table.isEnabled() && volunteer != null && isTaskColumn(viewColumn)
                ? volunteer.getVolunteerId() : NO_VOLUNTEER;
    }

    private boolean isTaskColumn(int viewColumn) {
        JTable table = volunteerView.getVolunteersTable();
        return viewColumn >= 0 && viewColumn < table.getColumnCount()
                && table.convertColumnIndexToModel(viewColumn) == TASK_COLUMN;
    }

    /** Returns the volunteer of the Task cell that has the keyboard focus, or NO_VOLUNTEER. */
    private int getFocusedTaskVolunteerId() {
        JTable table = volunteerView.getVolunteersTable();
        Volunteer volunteer = getVolunteerAt(table.getSelectedRow());
        int viewColumn = table.getColumnModel().getSelectionModel().getLeadSelectionIndex();
        return table.isEnabled() && volunteer != null && isTaskColumn(viewColumn)
                ? volunteer.getVolunteerId() : NO_VOLUNTEER;
    }

    /** Reads everything again first. The dialog opens when the answer is there. */
    private void openAssignment(int volunteerId) {
        if (accessRefused || registering || assignmentDialog != null) {
            return;
        }
        if (assigning) {
            showMessage("The last assignment is still being saved...", INFO_COLOR);
            return;
        }

        for (Volunteer volunteer : allVolunteers) {
            if (volunteer.getVolunteerId() == volunteerId) {
                assignmentRequest++;
                new AssignmentDetailsTask(
                        assignmentRequest, volunteer.getUserId(), volunteerId).execute();
                return;
            }
        }
    }

    private void showAssignmentDetails(AssignmentDetails details) {
        if (details.accessRefusal != null) {
            refuseAccess(details.accessRefusal);
        } else if (details.volunteer == null) {
            showVolunteerGone(details.userId, details.refusal);
        } else if (assignmentDialog == null && !registering) {
            assignmentDialog = new AssignmentDialog(details);
            // A modal dialog waits, so it must not open inside a SwingWorker's done().
            SwingUtilities.invokeLater(this::showAssignmentDialog);
        }
    }

    /** The person is not an active volunteer any more, so the form must not show them. */
    private void showVolunteerGone(int userId, String message) {
        if (target != null && target.account.getUserId() == userId) {
            clearForm();
        }
        showNoTarget(true, message);
    }

    private void showAssignmentDialog() {
        if (assignmentDialog != null) {
            assignmentDialog.window.setVisible(true);
        }
    }

    /** The new number makes a refresh that is still running too old for the next dialog. */
    private void closeAssignmentDialog() {
        assignmentRequest++;
        refreshingAssignment = false;
        if (assignmentDialog != null) {
            assignmentDialog.window.dispose();
            assignmentDialog = null;
        }
    }

    /** Cancel, Escape and the X button. While a save is running its answer must be awaited. */
    private void cancelAssignment() {
        if (!assigning) {
            closeAssignmentDialog();
        }
    }

    /** Reads the volunteer's data again for the open dialog. What was typed stays. */
    private void refreshAssignment() {
        if (assigning || refreshingAssignment || assignmentDialog == null) {
            return;
        }

        refreshingAssignment = true;
        assignmentDialog.updateControls();
        assignmentDialog.showMessage("Refreshing...", INFO_COLOR);
        assignmentRequest++;
        Volunteer volunteer = assignmentDialog.details.volunteer;
        new RefreshAssignmentTask(assignmentRequest, volunteer.getUserId(),
                volunteer.getVolunteerId()).execute();
    }

    /** details is null when the database call failed. */
    private void showRefreshedDetails(AssignmentDetails details) {
        if (details == null) {
            assignmentDialog.updateControls();
            assignmentDialog.showMessage("The data could not be refreshed. "
                    + DATABASE_ERROR_MESSAGE, ERROR_COLOR);
        } else if (details.accessRefusal != null) {
            refuseAccess(details.accessRefusal);
        } else if (details.volunteer == null) {
            closeAssignmentDialog();
            showVolunteerGone(details.userId, details.refusal);
        } else {
            String timeChange = assignmentDialog.showDetails(details);
            boolean available = hasAvailability(details.selections);
            assignmentDialog.showMessage(
                    (available ? "Availability and tasks are up to date."
                            : NO_AVAILABILITY_MESSAGE)
                    + (timeChange == null ? "" : " " + timeChange),
                    available && timeChange == null ? SUCCESS_COLOR : ERROR_COLOR);
        }
    }

    /**
     * Checks only what was typed and then starts the save. Whether the task fits the
     * volunteer's schedule is decided by the DAO with the data of that moment, because the
     * data in the dialog may be old. An error keeps everything typed.
     */
    private void assignTask() {
        if (assigning || refreshingAssignment || assignmentDialog == null) {
            return;
        }

        AssignmentDialog dialog = assignmentDialog;
        String taskName = dialog.getTaskName();
        String location = dialog.txtLocation.getText().trim();
        String dateText = dialog.txtDate.getText().trim();
        AvailabilityOption time = dialog.getTime();
        String description = dialog.txtDescription.getText().trim();

        String problem = explainMissingInput(dialog.isOtherTask(), taskName, location,
                dateText, time);
        if (problem == null) {
            problem = explainWrongInput(taskName, location, dateText, description);
        }
        if (problem != null) {
            dialog.showMessage(problem, ERROR_COLOR);
            return;
        }

        VolunteerAssignment assignment = new VolunteerAssignment(
                dialog.details.volunteer.getVolunteerId(), coordinatorUserId, taskName,
                description.isEmpty() ? null : description, location,
                readDate(dateText), time.getOptionId());
        assignment.setTimeName(time.getOptionName());

        assigning = true;
        dialog.updateControls();
        dialog.showMessage("Assigning...", INFO_COLOR);
        new AssignTask(screenSession, dialog.details.volunteer, assignment).execute();
    }

    private String explainMissingInput(boolean otherTask, String taskName, String location,
                                       String dateText, AvailabilityOption time) {
        if (taskName.isEmpty()) {
            return otherTask ? "Enter the name of the other task." : "Choose a task.";
        }
        if (location.isEmpty()) {
            return "Location is required.";
        }
        if (dateText.isEmpty()) {
            return "Task date is required.";
        }
        return time == null ? "Choose a time of day." : null;
    }

    private String explainWrongInput(String taskName, String location, String dateText,
                                     String description) {
        if (taskName.codePointCount(0, taskName.length()) > MAX_TASK_LENGTH) {
            return "Task name can have at most " + MAX_TASK_LENGTH + " characters.";
        }
        if (location.codePointCount(0, location.length()) > MAX_LOCATION_LENGTH) {
            return "Location can have at most " + MAX_LOCATION_LENGTH + " characters.";
        }
        LocalDate date = readDate(dateText);
        if (date == null) {
            return "Enter an existing date as year-month-day, for example "
                    + LocalDate.now() + ".";
        }
        if (date.getYear() > MAX_TASK_YEAR) {
            return "The year of the task date can be at most " + MAX_TASK_YEAR + ".";
        }
        if (date.isBefore(LocalDate.now())) {
            return "The task date is in the past.";
        }
        if (description.codePointCount(0, description.length()) > MAX_DESCRIPTION_LENGTH) {
            return "Description can have at most " + MAX_DESCRIPTION_LENGTH + " characters.";
        }
        return null;
    }

    /** Returns null when the text is not an existing date. */
    private static LocalDate readDate(String text) {
        try {
            return LocalDate.parse(text, INPUT_DATE_FORMAT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * Returns why the task does not fit the fresh details, or null when it does. It runs in
     * the background after the DAO refused to save, so it uses no Swing.
     */
    private String explainSchedule(AssignmentDetails details, LocalDate date,
                                   AvailabilityOption time) {
        if (!containsOption(details.times, time.getOptionId())) {
            return TIME_REMOVED_MESSAGE;
        }
        String name = DisplayText.shorten(
                details.volunteer.getFullName(), MESSAGE_NAME_LENGTH);
        if (date.isBefore(LocalDate.now())) {
            return "The task date is in the past.";
        }
        if (!hasAvailability(details.selections)) {
            return name + " has not saved both days and times yet, so no task can be "
                    + "assigned.";
        }
        if (!containsOption(details.selections.getDays(), date.getDayOfWeek().getValue())) {
            return name + " is not available on " + getWeekday(date) + "s.";
        }
        if (!containsOption(details.selections.getTimes(), time.getOptionId())) {
            return name + " is not available in this time of day: "
                    + time.getOptionName() + ".";
        }
        for (VolunteerAssignment assignment : details.assignments) {
            if (isActive(assignment) && assignment.getTimeId() == time.getOptionId()
                    && date.equals(assignment.getTaskDate())) {
                return name + " already has a task on " + DisplayText.date(date) + ", "
                        + time.getOptionName() + ": "
                        + DisplayText.shorten(assignment.getTaskName(), MESSAGE_NAME_LENGTH)
                        + ".";
            }
        }
        return null;
    }

    /** The days in the database have the IDs 1 (Monday) to 7 (Sunday). */
    private static boolean containsOption(List<AvailabilityOption> options, int optionId) {
        for (AvailabilityOption option : options) {
            if (option.getOptionId() == optionId) {
                return true;
            }
        }
        return false;
    }

    private static String getWeekday(LocalDate date) {
        return date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    private void showAssignmentResult(AssignmentResult result, String message) {
        if (result.assigned) {
            closeAssignmentDialog();
            showMessage(message, SUCCESS_COLOR);
            loadVolunteerList(ASSIGNED_TEXT);
        } else if (result.details != null && result.details.accessRefusal != null) {
            refuseAccess(message);
        } else if (result.details != null && result.details.volunteer == null) {
            closeAssignmentDialog();
            showVolunteerGone(result.details.userId, message);
        } else if (assignmentDialog != null) {
            String timeChange = result.details == null
                    ? null : assignmentDialog.showDetails(result.details);
            assignmentDialog.updateControls();
            assignmentDialog.showMessage(timeChange == null || message.contains(timeChange)
                    ? message : message + " " + timeChange, ERROR_COLOR);
        } else {
            // A refusal closed the dialog while the task was being saved.
            showMessage(message, ERROR_COLOR);
        }
    }

    /**
     * Runs in the background. It reads the account, the profile, the availability and the
     * assignments again, so nothing in the dialog comes from the table.
     */
    private AssignmentDetails readAssignmentDetails(int userId, int volunteerId)
            throws SQLException {
        AssignmentDetails details = new AssignmentDetails();
        details.userId = userId;
        details.accessRefusal = findAccessRefusal();
        if (details.accessRefusal != null) {
            return details;
        }

        UserAccount account = volunteerDAO.findAccountById(userId);
        if (!AccessControl.hasRole(account, AccessControl.VOLUNTEER_ROLE)) {
            details.refusal = account == null
                    ? "This account no longer exists." : ROLE_CHANGED_MESSAGE;
            return details;
        }

        Volunteer volunteer = volunteerDAO.findVolunteerDetailsByUserId(userId);
        SkillsAvailability selections = skillsDAO.findByUserId(userId);
        if (volunteer == null || selections == null
                || volunteer.getVolunteerId() != volunteerId) {
            details.refusal = "This person is no longer registered as a volunteer.";
            return details;
        }

        details.volunteer = volunteer;
        details.selections = selections;
        details.times = skillsDAO.findAllTimes();
        details.assignments = assignmentDAO.findByVolunteerId(volunteerId);
        return details;
    }

    /** Runs in the background after the DAO refused to save, only to find the reason. */
    private String explainRefusedAssignment(AssignmentDetails details,
                                            VolunteerAssignment assignment)
            throws SQLException {
        if (details.volunteer == null) {
            return details.accessRefusal == null ? details.refusal : details.accessRefusal;
        }

        AvailabilityOption time = new AvailabilityOption(
                assignment.getTimeId(), assignment.getTimeName());
        String reason = explainSchedule(details, assignment.getTaskDate(), time);
        if (reason != null) {
            return reason;
        }
        return assignmentDAO.hasConflict(assignment.getVolunteerId(),
                assignment.getTaskDate(), assignment.getTimeId())
                ? "Another task was just assigned for the same date and time."
                : "Something changed while saving. Please try again.";
    }

    // ----- Input checks -----

    private boolean isEmailValid(String email) {
        if (email.isEmpty()) {
            showMessage("Enter the volunteer's registered email.", ERROR_COLOR);
            return false;
        }
        if (email.codePointCount(0, email.length()) > MAX_EMAIL_LENGTH) {
            showMessage("An email can have at most " + MAX_EMAIL_LENGTH + " characters.",
                    ERROR_COLOR);
            return false;
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            showMessage("Enter a valid email address, for example name@gmail.com.",
                    ERROR_COLOR);
            return false;
        }
        return true;
    }

    private boolean isContactValid(String phone, String location) {
        if (phone.isEmpty()) {
            showMessage("Phone number is required.", ERROR_COLOR);
            return false;
        }
        if (location.isEmpty()) {
            showMessage("Location is required.", ERROR_COLOR);
            return false;
        }
        if (!NEPAL_MOBILE_PATTERN.matcher(phone).matches()) {
            showMessage("Enter a valid Nepal mobile number, for example 98XXXXXXXX "
                    + "(optional +977 or 977 prefix).", ERROR_COLOR);
            return false;
        }
        if (location.codePointCount(0, location.length()) > MAX_LOCATION_LENGTH) {
            showMessage("Location can have at most " + MAX_LOCATION_LENGTH + " characters.",
                    ERROR_COLOR);
            return false;
        }
        return true;
    }

    // ----- Read-only details -----

    private void showSkillsPopup() {
        showListPopup(volunteerView.getViewSkillsButton(), getTargetSkills(),
                "This volunteer has not added any skills yet.");
    }

    private void showDaysPopup() {
        showListPopup(volunteerView.getViewDaysButton(), getTargetDays(),
                "This volunteer has not chosen any days yet.");
    }

    private void showTimesPopup() {
        showListPopup(volunteerView.getViewTimesButton(), getTargetTimes(),
                "This volunteer has not chosen any times yet.");
    }

    /** The one popup used by all three buttons and arrows. Nothing in it can be edited. */
    private void showListPopup(Component anchor, List<String> values, String emptyMessage) {
        if (accessRefused) {
            return;
        }

        JPopupMenu popup = new JPopupMenu();
        popup.setLayout(new BorderLayout());
        stylePopup(popup);
        popup.add(values.isEmpty()
                ? createPopupMessage(emptyMessage, anchor.getWidth() - 14)
                : createPopupList(values, anchor.getWidth() - 14));
        popup.show(anchor, 0, anchor.getHeight() + 2);
    }

    private JPanel createPopupMessage(String emptyMessage, int width) {
        String message = target == null
                ? "Select a volunteer from the list or look one up by email first."
                : emptyMessage + " They add this on their Skills & Availability page.";

        JLabel label = new JLabel(DisplayText.wrapped(message, 200));
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        label.setForeground(MUTED_COLOR);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        panel.add(label);
        panel.setPreferredSize(new Dimension(width, 76));
        return panel;
    }

    private JScrollPane createPopupList(List<String> values, int width) {
        JList<String> list = new PopupList(values);
        list.setCellRenderer(new PopupRowRenderer());
        list.setFixedCellHeight(POPUP_ROW_HEIGHT);
        list.setBackground(Color.WHITE);
        list.setFocusable(false);

        int visibleRows = Math.min(values.size(), POPUP_MAX_ROWS);
        JScrollPane scrollPane = new JScrollPane(list);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        styleScrollBar(scrollPane);
        scrollPane.setBackground(Color.WHITE);
        scrollPane.setPreferredSize(
                new Dimension(width, visibleRows * POPUP_ROW_HEIGHT + 8));
        return scrollPane;
    }

    private boolean hasSelections() {
        return target != null && target.selections != null;
    }

    private List<String> getTargetSkills() {
        return hasSelections() ? DisplayText.skillNames(target.selections.getSkills())
                : new ArrayList<String>();
    }

    private List<String> getTargetDays() {
        return hasSelections() ? DisplayText.optionNames(target.selections.getDays())
                : new ArrayList<String>();
    }

    private List<String> getTargetTimes() {
        return hasSelections() ? DisplayText.optionNames(target.selections.getTimes())
                : new ArrayList<String>();
    }

    // ----- Form display -----

    private void updateFormState() {
        boolean registered = target != null && target.profile != null;
        boolean enabled = !registering && !accessRefused;

        volunteerView.getEmailField().setEnabled(enabled);
        volunteerView.getPhoneField().setEnabled(enabled);
        volunteerView.getLocationField().setEnabled(enabled);
        volunteerView.getPhoneField().setEditable(!registered);
        volunteerView.getLocationField().setEditable(!registered);
        volunteerView.getVolunteersTable().setEnabled(enabled);
        styleFieldState(volunteerView.getEmailField());
        styleFieldState(volunteerView.getPhoneField());
        styleFieldState(volunteerView.getLocationField());
        styleFieldState(volunteerView.getFullNameField());
        btnClearForm.setEnabled(enabled);
        volunteerView.getSearchField().setEnabled(!accessRefused);
        volunteerView.getFiltersButton().setEnabled(!accessRefused);
        volunteerView.getViewSkillsButton().setEnabled(!accessRefused);
        volunteerView.getViewDaysButton().setEnabled(!accessRefused);
        volunteerView.getViewTimesButton().setEnabled(!accessRefused);

        volunteerView.getRegisterButton().setEnabled(enabled && !registered);
        volunteerView.getRegisterButton().setText(
                registered ? "Already Registered" : "Register");

        updateDetailsButton(volunteerView.getViewSkillsButton(), "View Skills",
                "No skills added yet", getTargetSkills(), summarizeSkills());
        updateDetailsButton(volunteerView.getViewDaysButton(), "View Days",
                "No days chosen yet", getTargetDays(),
                hasSelections() ? DisplayText.daysSummary(target.selections.getDays()) : "");
        updateDetailsButton(volunteerView.getViewTimesButton(), "View Times",
                "No times chosen yet", getTargetTimes(),
                String.join(", ", getTargetTimes()));
    }

    /** Shows two skills when they fit beside the arrow, otherwise one. */
    private String summarizeSkills() {
        JButton button = volunteerView.getViewSkillsButton();
        String twoSkills = DisplayText.shortList(getTargetSkills(), 2);
        int textWidth = button.getFontMetrics(button.getFont()).stringWidth(twoSkills);
        return textWidth <= DETAILS_TEXT_WIDTH
                ? twoSkills : DisplayText.shortList(getTargetSkills(), 1);
    }

    private void updateDetailsButton(JButton button, String defaultText, String emptyText,
                                     List<String> values, String summary) {
        if (!hasSelections()) {
            button.setText(defaultText);
        } else {
            button.setText(values.isEmpty() ? emptyText : summary);
        }
        button.setToolTipText(DisplayText.wrapped(values.isEmpty()
                ? VOLUNTEER_SUPPLIED_MESSAGE : String.join(", ", values), TOOLTIP_WIDTH));
    }

    private static void styleSecondaryButton(JButton button) {
        styleButton(button, Color.WHITE, LINE_COLOR, new Insets(8, 16, 8, 16));
        button.setFont(new Font(FONT_NAME, Font.PLAIN, 13));
        button.setForeground(INFO_COLOR);
    }

    private void showMessage(String message, Color color) {
        volunteerView.setStatusColor(color);
        volunteerView.setStatusMessage(DisplayText.wrapped(message, MESSAGE_WIDTH));
    }

    // ----- Button listeners: one named class for each button -----

    private class RegisterListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            registerVolunteer();
        }
    }

    private class ClearFormListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            clearForm();
        }
    }

    private class ViewSkillsListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            showSkillsPopup();
        }
    }

    private class ViewDaysListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            showDaysPopup();
        }
    }

    private class ViewTimesListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            showTimesPopup();
        }
    }

    private class FilterListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            showFiltersPopup();
        }
    }

    private class AssignListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            assignTask();
        }
    }

    private class RefreshAssignmentListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            refreshAssignment();
        }
    }

    private class CancelAssignmentListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            cancelAssignment();
        }
    }

    private class ClearFiltersListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            clearFilters();
        }
    }

    private class CloseFiltersListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            MenuSelectionManager.defaultManager().clearSelectedPath();
        }
    }

    /** For one check box in the Filters popup. */
    private class FilterToggleListener implements ActionListener {

        private final FilterCategory category;
        private final String key;
        private final String label;

        FilterToggleListener(FilterCategory category, String key, String label) {
            this.category = category;
            this.key = key;
            this.label = label;
        }

        @Override
        public void actionPerformed(ActionEvent event) {
            filterToggled(category, key, label);
        }
    }

    // Navigation

    private class BellListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.NOTIFICATIONS);
        }
    }

    private class DashboardListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.DASHBOARD);
        }
    }

    private class IncidentListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.INCIDENT);
        }
    }

    private class AidRequestListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.AID_REQUEST);
        }
    }

    private class InventoryListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.INVENTORY);
        }
    }

    private class AllocationListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.ALLOCATION);
        }
    }

    private class SheltersListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.SHELTERS);
        }
    }

    private class DonationsListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.DONATIONS);
        }
    }

    private class ReportsListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.REPORTS);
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
    private class VolunteersNavigationListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            styleSidebarSelection();
        }
    }

    // ----- Other listeners -----

    /** Choosing a task in the assignment dialog. */
    private class TaskTypeListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            if (assignmentDialog != null) {
                assignmentDialog.updateControls();
            }
        }
    }

    /** Shows the weekday while the date is typed. */
    private class TaskDateListener implements DocumentListener {
        @Override
        public void insertUpdate(DocumentEvent event) {
            dateChanged();
        }

        @Override
        public void removeUpdate(DocumentEvent event) {
            dateChanged();
        }

        @Override
        public void changedUpdate(DocumentEvent event) {
            dateChanged();
        }

        private void dateChanged() {
            if (assignmentDialog != null) {
                assignmentDialog.showWeekday();
            }
        }
    }

    private class CloseAssignmentListener extends WindowAdapter {
        @Override
        public void windowClosing(WindowEvent event) {
            cancelAssignment();
        }
    }

    /** Opens the dialog when the mouse is pressed and released on the same volunteer's cell. */
    private class TaskCellListener extends MouseAdapter {

        private int pressedVolunteerId = NO_VOLUNTEER;

        @Override
        public void mousePressed(MouseEvent event) {
            pressedVolunteerId = SwingUtilities.isLeftMouseButton(event)
                    ? getTaskCellVolunteerId(event.getPoint()) : NO_VOLUNTEER;
        }

        @Override
        public void mouseReleased(MouseEvent event) {
            int volunteerId = pressedVolunteerId;
            pressedVolunteerId = NO_VOLUNTEER;
            if (volunteerId != NO_VOLUNTEER
                    && volunteerId == getTaskCellVolunteerId(event.getPoint())) {
                openAssignment(volunteerId);
            }
        }

        @Override
        public void mouseMoved(MouseEvent event) {
            boolean link = getTaskCellVolunteerId(event.getPoint()) != NO_VOLUNTEER;
            volunteerView.getVolunteersTable().setCursor(Cursor.getPredefinedCursor(
                    link ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        }
    }

    /** Enter or Space on a focused Task cell does the same as a click. */
    private class TaskKeyListener extends KeyAdapter {
        @Override
        public void keyPressed(KeyEvent event) {
            int volunteerId = getFocusedTaskVolunteerId();
            if (volunteerId != NO_VOLUNTEER && (event.getKeyCode() == KeyEvent.VK_ENTER
                    || event.getKeyCode() == KeyEvent.VK_SPACE)) {
                event.consume();
                openAssignment(volunteerId);
            }
        }
    }

    /** Pressing Enter in the search field. */
    private class SearchEnterListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            applySearchAndFilters();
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

    /** Pressing Enter in the email field. */
    private class EmailEnterListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            lookUpEmail();
        }
    }

    /** Leaving the email field looks up an email that was not confirmed yet. */
    private class EmailFocusListener extends FocusAdapter {
        @Override
        public void focusLost(FocusEvent event) {
            if (!event.isTemporary() && volunteerView.isVisible()
                    && target == null && !lookingUp && !registering
                    && !emailText.getValue().isEmpty()
                    && event.getOppositeComponent() != btnClearForm) {
                lookUpEmail();
            }
        }
    }

    private class EmailChangeListener implements DocumentListener {
        @Override
        public void insertUpdate(DocumentEvent event) {
            emailChanged();
        }

        @Override
        public void removeUpdate(DocumentEvent event) {
            emailChanged();
        }

        @Override
        public void changedUpdate(DocumentEvent event) {
            emailChanged();
        }

        private void emailChanged() {
            if (!emailText.isUpdating()) {
                emailEdited();
            }
        }
    }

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
                applySearchAndFilters();
            }
        }
    }

    private class VolunteerSelectionListener implements ListSelectionListener {
        @Override
        public void valueChanged(ListSelectionEvent event) {
            if (!event.getValueIsAdjusting() && !changingTableSelection) {
                showSelectedVolunteer();
            }
        }
    }

    private class SkillsArrowListener extends MouseAdapter {
        @Override
        public void mouseReleased(MouseEvent event) {
            if (SwingUtilities.isLeftMouseButton(event)) {
                showSkillsPopup();
            }
        }
    }

    private class DaysArrowListener extends MouseAdapter {
        @Override
        public void mouseReleased(MouseEvent event) {
            if (SwingUtilities.isLeftMouseButton(event)) {
                showDaysPopup();
            }
        }
    }

    private class TimesArrowListener extends MouseAdapter {
        @Override
        public void mouseReleased(MouseEvent event) {
            if (SwingUtilities.isLeftMouseButton(event)) {
                showTimesPopup();
            }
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
            return volunteerDAO.findAccountById(coordinatorUserId);
        }

        @Override
        protected void done() {
            if (session != screenSession) {
                return;
            }
            opening = false;

            try {
                UserAccount account = get();
                if (AccessControl.hasRole(account, AccessControl.COORDINATOR_ROLE)) {
                    showScreen(account);
                } else {
                    showOpenError(AccessControl.explainRefusal(
                            account, AccessControl.COORDINATOR_ROLE));
                }
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not open Volunteer Management.", e);
                showOpenError("Volunteer Management could not be opened because of a "
                        + "database error.");
            }
        }
    }

    /** Checks the role again before it reads anything, because the screen may be open long. */
    private class LoadListTask extends SwingWorker<VolunteerListData, Void> {

        private final int request;
        private final String savedText;

        LoadListTask(int request, String savedText) {
            this.request = request;
            this.savedText = savedText;
        }

        @Override
        protected VolunteerListData doInBackground() throws SQLException {
            VolunteerListData data = new VolunteerListData();
            data.accessRefusal = findAccessRefusal();
            if (data.accessRefusal != null) {
                return data;
            }

            data.volunteers = volunteerDAO.findAllVolunteerDetails(
                    AccessControl.VOLUNTEER_ROLE);
            data.selections = skillsDAO.findForAllVolunteers(AccessControl.VOLUNTEER_ROLE);
            data.assignments = assignmentDAO.findCurrentForAllVolunteers(
                    AccessControl.VOLUNTEER_ROLE);
            data.predefinedSkills = skillsDAO.findPredefinedSkills();
            data.days = skillsDAO.findAllDays();
            data.times = skillsDAO.findAllTimes();
            return data;
        }

        @Override
        protected void done() {
            if (request != listRequest) {
                return;
            }

            try {
                VolunteerListData data = get();
                if (data.accessRefusal == null) {
                    showVolunteerList(data);
                } else {
                    refuseAccess(savedText == null
                            ? data.accessRefusal : savedText + ". " + data.accessRefusal);
                }
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not load the volunteer list.", e);
                showListError(savedText == null
                        ? LIST_FAILED_MESSAGE : savedText + LIST_REFRESH_FAILED_TEXT);
            }
        }
    }

    /**
     * Finds one account: by ID for a table row, otherwise by the email in the form. The
     * signed-in user must still be a Coordinator, and the profile is read only when the
     * account that was found is still a Volunteer.
     */
    private class LookupTask extends SwingWorker<VolunteerDetails, Void> {

        private final int request;
        private final int userId;
        private final String email;

        LookupTask(int request, int userId, String email) {
            this.request = request;
            this.userId = userId;
            this.email = email;
        }

        @Override
        protected VolunteerDetails doInBackground() throws SQLException {
            VolunteerDetails details = new VolunteerDetails();
            details.accessRefusal = findAccessRefusal();
            if (details.accessRefusal != null) {
                return details;
            }

            details.fromList = userId != NO_USER;
            details.account = details.fromList
                    ? volunteerDAO.findAccountById(userId)
                    : volunteerDAO.findAccountByEmail(email);

            if (AccessControl.hasRole(details.account, AccessControl.VOLUNTEER_ROLE)) {
                details.profile = volunteerDAO.findVolunteerDetailsByUserId(
                        details.account.getUserId());
            }
            if (details.profile != null) {
                details.selections = skillsDAO.findByUserId(details.account.getUserId());
            }
            return details;
        }

        @Override
        protected void done() {
            if (request != targetRequest) {
                return;
            }
            lookingUp = false;

            try {
                showLookupResult(get());
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not look up the account.", e);
                showMessage("Could not look up the account. " + DATABASE_ERROR_MESSAGE,
                        ERROR_COLOR);
            }
        }
    }

    private class RegisterTask extends SwingWorker<RegistrationResult, Void> {

        private final int session;
        private final Volunteer volunteer;

        RegisterTask(int session, Volunteer volunteer) {
            this.session = session;
            this.volunteer = volunteer;
        }

        @Override
        protected RegistrationResult doInBackground() throws SQLException {
            RegistrationResult result = new RegistrationResult();
            result.registered = volunteerDAO.registerVolunteer(
                    coordinatorUserId, AccessControl.COORDINATOR_ROLE,
                    volunteer, AccessControl.VOLUNTEER_ROLE);

            if (!result.registered) {
                result.refusal = findAccessRefusal();
                result.accessRefused = result.refusal != null;
                if (!result.accessRefused) {
                    result.refusal = explainRefusedRegistration(volunteer);
                }
            }
            return result;
        }

        @Override
        protected void done() {
            registering = false;
            String name = DisplayText.shorten(volunteer.getFullName(), MESSAGE_NAME_LENGTH);
            RegistrationResult result = new RegistrationResult();
            String message;

            try {
                result = get();
                message = result.registered
                        ? name + " was registered. They can now add their skills and "
                        + "availability."
                        : name + " was not registered. " + result.refusal;
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not register the volunteer.", e);
                message = name + " could not be registered. " + DATABASE_ERROR_MESSAGE;
            }

            if (session != screenSession) {
                keepLateResult(result.registered ? REGISTERED_TEXT : null, message);
            } else if (result.accessRefused) {
                refuseAccess(message);
            } else {
                showRegistrationResult(result.registered, message);
            }
        }
    }

    /** Reads what the assignment dialog shows. */
    private class AssignmentDetailsTask extends SwingWorker<AssignmentDetails, Void> {

        private final int request;
        private final int userId;
        private final int volunteerId;

        AssignmentDetailsTask(int request, int userId, int volunteerId) {
            this.request = request;
            this.userId = userId;
            this.volunteerId = volunteerId;
        }

        @Override
        protected AssignmentDetails doInBackground() throws SQLException {
            return readAssignmentDetails(userId, volunteerId);
        }

        @Override
        protected void done() {
            if (request != assignmentRequest) {
                return;
            }

            try {
                showAssignmentDetails(get());
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not read the assignment details.", e);
                showMessage("The tasks could not be loaded. " + DATABASE_ERROR_MESSAGE,
                        ERROR_COLOR);
            }
        }
    }

    /** Reads the same data again for the dialog that is open. */
    private class RefreshAssignmentTask extends SwingWorker<AssignmentDetails, Void> {

        private final int request;
        private final int userId;
        private final int volunteerId;

        RefreshAssignmentTask(int request, int userId, int volunteerId) {
            this.request = request;
            this.userId = userId;
            this.volunteerId = volunteerId;
        }

        @Override
        protected AssignmentDetails doInBackground() throws SQLException {
            return readAssignmentDetails(userId, volunteerId);
        }

        @Override
        protected void done() {
            if (request != assignmentRequest || assignmentDialog == null) {
                return;
            }
            refreshingAssignment = false;
            AssignmentDetails details = null;

            try {
                details = get();
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not refresh the assignment details.", e);
            }
            showRefreshedDetails(details);
        }
    }

    private class AssignTask extends SwingWorker<AssignmentResult, Void> {

        private final int session;
        private final Volunteer volunteer;
        private final VolunteerAssignment assignment;

        AssignTask(int session, Volunteer volunteer, VolunteerAssignment assignment) {
            this.session = session;
            this.volunteer = volunteer;
            this.assignment = assignment;
        }

        @Override
        protected AssignmentResult doInBackground() throws SQLException {
            AssignmentResult result = new AssignmentResult();
            result.assigned = assignmentDAO.createAssignment(assignment,
                    AccessControl.COORDINATOR_ROLE, AccessControl.VOLUNTEER_ROLE);

            if (!result.assigned) {
                result.details = readAssignmentDetails(
                        volunteer.getUserId(), volunteer.getVolunteerId());
                result.refusal = explainRefusedAssignment(result.details, assignment);
            }
            if (result.assigned && screenLinks != null) {
                result.notificationFailed = !notifyVolunteer();
            }
            return result;
        }

        /**
         * The assignment is already saved, so a notification error must never look like a
         * failed assignment. It is logged and nothing is repeated.
         */
        private boolean notifyVolunteer() {
            String text = DisplayText.shorten(assignment.getTaskName(), NOTIFIED_TASK_LENGTH)
                    + " on " + DisplayText.date(assignment.getTaskDate()) + ", "
                    + assignment.getTimeName() + ", at " + DisplayText.shorten(
                            assignment.getLocation(), NOTIFIED_LOCATION_LENGTH) + ".";
            try {
                return screenLinks.notifyVolunteer(
                        volunteer.getUserId(), "New task assigned", text);
            } catch (SQLException | RuntimeException e) {
                LOGGER.log(Level.WARNING, "Assigned, but the notification failed.", e);
                return false;
            }
        }

        @Override
        protected void done() {
            assigning = false;
            AssignmentResult result = new AssignmentResult();
            String name = DisplayText.shorten(volunteer.getFullName(), MESSAGE_NAME_LENGTH);
            String task = DisplayText.shorten(assignment.getTaskName(), MESSAGE_NAME_LENGTH);
            String message;

            try {
                result = get();
                message = result.assigned
                        ? task + " was assigned to " + name + " for "
                        + DisplayText.date(assignment.getTaskDate()) + ", "
                        + assignment.getTimeName() + "." + (result.notificationFailed
                                ? " The volunteer could not be notified." : "")
                        : "The task was not assigned. " + result.refusal;
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not assign the task.", e);
                message = "The task could not be assigned. " + DATABASE_ERROR_MESSAGE;
            }

            if (session != screenSession) {
                keepLateResult(result.assigned ? ASSIGNED_TEXT : null, message);
            } else {
                showAssignmentResult(result, message);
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
            result.accessRefusal = findAccessRefusal();
            if (result.accessRefusal != null) {
                return result;
            }

            try {
                result.count = screenLinks.getUnreadCount(coordinatorUserId);
            } catch (SQLException | RuntimeException e) {
                LOGGER.log(Level.WARNING, "Could not read the unread count.", e);
            }
            result.accessRefusal = findAccessRefusal();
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
                    refuseAccess(result.accessRefusal);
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

    // ----- Swing classes used only by this controller -----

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
            if (hintShowing && field.isEditable()) {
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
            String text = value == null ? "" : value;

            if (text.isEmpty() && !(field.isFocusOwner() && field.isEditable())) {
                showHint();
            } else {
                write(text, TEXT_COLOR);
                hintShowing = false;
                field.setCaretPosition(0);
            }
        }

        /** True while this class, not the user, is changing the text. */
        boolean isUpdating() {
            return updating;
        }

        private void showHint() {
            write(hint, HINT_COLOR);
            hintShowing = true;
            field.setCaretPosition(0);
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

    private static class VolunteerTableModel extends DefaultTableModel {

        private static final long serialVersionUID = 1L;

        VolunteerTableModel() {
            super(TABLE_COLUMNS, 0);
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }

    /** Shows database text as it is and gives each cell a tooltip with the full value. */
    private class PlainTextCellRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        PlainTextCellRenderer() {
            showAsPlainText(this);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            boolean firstColumn = table.convertColumnIndexToModel(column) == NAME_COLUMN;
            setBackground(selected ? SELECTED_ROW_COLOR : Color.WHITE);
            setForeground(firstColumn || selected ? TEXT_COLOR : CELL_TEXT_COLOR);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_LINE_COLOR),
                    BorderFactory.createEmptyBorder(0, firstColumn ? 23 : 8, 0, 6)));
            setToolTipText(getCellTooltip(row, column));
            return this;
        }
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setFont(new Font(FONT_NAME, Font.BOLD, 13));
            setBackground(HEADER_COLOR);
            setForeground(MUTED_COLOR);
            setBorder(BorderFactory.createEmptyBorder(0,
                    table.convertColumnIndexToModel(column) == NAME_COLUMN ? 23 : 8, 0, 6));
            return this;
        }
    }

    /** Draws the status as a small rounded pill that is only as wide as its text. */
    private class StatusCellRenderer extends PlainTextCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        protected void paintComponent(Graphics graphics) {
            graphics.setColor(getBackground());
            graphics.fillRect(0, 0, getWidth(), getHeight());

            Graphics2D g = createSmoothGraphics(graphics);
            g.setFont(new Font(FONT_NAME, Font.BOLD, 11));
            FontMetrics metrics = g.getFontMetrics();
            Insets insets = getInsets();
            int width = metrics.stringWidth(getText()) + 18;
            int y = (getHeight() - PILL_HEIGHT) / 2;
            Color[] colors = getPillColors(getText());
            g.setColor(colors[0]);
            g.fillRoundRect(insets.left, y, width, PILL_HEIGHT, PILL_HEIGHT, PILL_HEIGHT);
            g.setColor(colors[1]);
            g.drawRoundRect(insets.left, y, width, PILL_HEIGHT, PILL_HEIGHT, PILL_HEIGHT);
            g.setColor(colors[2]);
            g.drawString(getText(), insets.left + 9,
                    y + (PILL_HEIGHT - metrics.getHeight()) / 2 + metrics.getAscent());
            g.dispose();
        }
    }

    /** Background, line and text. The line keeps the pill visible on a selected row. */
    private static Color[] getPillColors(String status) {
        if (status.equals(DisplayText.assignmentStatus(
                VolunteerAssignmentDao.STATUS_ASSIGNED))) {
            return new Color[]{new Color(0xE8F0FB), new Color(0xC3D6F2), new Color(0x1E4E9E)};
        }
        if (status.equals(DisplayText.assignmentStatus(
                VolunteerAssignmentDao.STATUS_IN_PROGRESS))) {
            return new Color[]{new Color(0xFDEFC8), new Color(0xF0D58C), new Color(0x8A5200)};
        }
        if (status.equals(AVAILABLE_LABEL) || status.equals(DisplayText.assignmentStatus(
                VolunteerAssignmentDao.STATUS_COMPLETED))) {
            return new Color[]{LIGHT_GREEN, new Color(0xB9DBB1), PRIMARY_COLOR};
        }
        return new Color[]{new Color(0xEEF0EF), new Color(0xD5DAD7), new Color(0x5B665F)};
    }

    /** A check box in the colors of the design. */
    private static class CheckBoxIcon implements Icon {

        private static final int SIZE = 16;

        @Override
        public int getIconWidth() {
            return SIZE;
        }

        @Override
        public int getIconHeight() {
            return SIZE;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            AbstractButton box = (AbstractButton) component;
            Graphics2D g = createSmoothGraphics(graphics);
            g.setColor(box.isSelected() ? PRIMARY_COLOR
                    : box.getModel().isRollover() ? HOVER_COLOR : Color.WHITE);
            g.fillRoundRect(x, y, SIZE - 1, SIZE - 1, 5, 5);
            g.setColor(box.isSelected() || box.isFocusOwner()
                    ? PRIMARY_COLOR : mix(LINE_COLOR, MUTED_COLOR, 0.4));
            g.drawRoundRect(x, y, SIZE - 1, SIZE - 1, 5, 5);
            if (box.isSelected()) {
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawPolyline(new int[]{x + 4, x + 7, x + 12},
                        new int[]{y + 8, y + 11, y + 5}, 3);
            }
            g.dispose();
        }
    }

    /** A flat combo box with a simple arrow. The list uses the colors of the design. */
    private static class RoundedComboUI extends BasicComboBoxUI {

        @Override
        protected JButton createArrowButton() {
            JButton arrow = new JButton();
            arrow.setUI(new BasicButtonUI());
            arrow.setIcon(new ArrowIcon());
            arrow.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 8));
            arrow.setContentAreaFilled(false);
            arrow.setOpaque(false);
            arrow.setFocusable(false);
            return arrow;
        }

        @Override
        public void paint(Graphics graphics, JComponent component) {
            Graphics2D g = createSmoothGraphics(graphics);
            g.setColor(component.isEnabled() ? component.getBackground() : DISABLED_COLOR);
            g.fill(new RoundRectangle2D.Double(0.5, 0.5, component.getWidth() - 1.0,
                    component.getHeight() - 1.0, CONTROL_ARC, CONTROL_ARC));

            Object value = comboBox.getSelectedItem();
            Rectangle area = rectangleForCurrentValue();
            g.setFont(component.getFont());
            FontMetrics metrics = g.getFontMetrics();
            g.setColor(component.isEnabled() ? component.getForeground() : DISABLED_TEXT_COLOR);
            g.drawString(SwingUtilities.layoutCompoundLabel(component, metrics,
                    value == null ? "" : value.toString(), null, SwingConstants.CENTER,
                    SwingConstants.LEFT, SwingConstants.CENTER, SwingConstants.TRAILING, area,
                    new Rectangle(), new Rectangle(), 0), area.x,
                    (component.getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            g.dispose();
        }
    }

    private static class ArrowIcon implements Icon {

        @Override
        public int getIconWidth() {
            return 10;
        }

        @Override
        public int getIconHeight() {
            return 6;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = createSmoothGraphics(graphics);
            g.setColor(component.isEnabled() ? INFO_COLOR : DISABLED_TEXT_COLOR);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawPolyline(new int[]{x + 1, x + 5, x + 9}, new int[]{y + 1, y + 5, y + 1}, 3);
            g.dispose();
        }
    }

    /** Shows the task and below it the green link that opens the assignment dialog. */
    private class TaskCellRenderer extends PlainTextCellRenderer {

        private static final long serialVersionUID = 1L;

        private final JPanel cell = new JPanel(new GridLayout(0, 1));
        private final JLabel lblTask = new JLabel();
        private final JLabel lblAction = new JLabel();

        TaskCellRenderer() {
            showAsPlainText(lblTask);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            Volunteer volunteer = getVolunteerAt(row);
            if (volunteer == null) {
                return this;
            }

            cell.removeAll();
            if (getShownAssignment(volunteer) != null) {
                lblTask.setFont(table.getFont());
                lblTask.setForeground(getForeground());
                lblTask.setText(String.valueOf(value));
                cell.add(lblTask);
            }
            lblAction.setFont(table.getFont().deriveFont(Font.BOLD));
            lblAction.setForeground(getTaskAction(volunteer).equals(ASSIGN_ACTION)
                    ? SUCCESS_COLOR : MUTED_COLOR);
            lblAction.setText(getTaskAction(volunteer));
            cell.add(lblAction);
            cell.setBackground(getBackground());
            cell.setBorder(BorderFactory.createCompoundBorder(focused
                    ? BorderFactory.createLineBorder(GREEN_LINE) : getBorder(),
                    BorderFactory.createEmptyBorder(9, focused ? 7 : 0, 9, focused ? 5 : 0)));
            cell.setToolTipText(getToolTipText());
            return cell;
        }
    }

    /** Its rows are never wider than the popup, so a long name ends in "...". */
    private static class PopupList extends JList<String> {

        private static final long serialVersionUID = 1L;

        PopupList(List<String> values) {
            super(values.toArray(new String[0]));
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }
    }

    private static class PopupRowRenderer extends DefaultListCellRenderer {

        private static final long serialVersionUID = 1L;

        PopupRowRenderer() {
            showAsPlainText(this);
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean selected, boolean focused) {
            super.getListCellRendererComponent(list, value, index, false, false);
            setFont(new Font("Segoe UI", Font.PLAIN, 13));
            setForeground(TEXT_COLOR);
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            setToolTipText(DisplayText.wrapped(String.valueOf(value), TOOLTIP_WIDTH));
            return this;
        }
    }

    /** Draws the line of a field again when the keyboard focus comes or goes. */
    private static class RepaintListener extends FocusAdapter {
        @Override
        public void focusGained(FocusEvent event) {
            event.getComponent().repaint();
        }

        @Override
        public void focusLost(FocusEvent event) {
            event.getComponent().repaint();
        }
    }

    private static class ComboRowRenderer extends DefaultListCellRenderer {

        private static final long serialVersionUID = 1L;

        ComboRowRenderer() {
            showAsPlainText(this);
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean selected, boolean focused) {
            super.getListCellRendererComponent(list, value, index, selected, focused);
            setFont(new Font(FONT_NAME, Font.PLAIN, 13));
            setForeground(selected ? PRIMARY_COLOR : TEXT_COLOR);
            setBackground(selected ? LIGHT_GREEN : Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            return this;
        }
    }

    /** The components of the modal dialog. Every decision is made by the controller. */
    private class AssignmentDialog {

        private final JDialog window = new JDialog(volunteerView, "Assign a task", true);
        private final JTextArea txtVolunteer = new JTextArea(6, 30);
        private final JLabel lblAssignments = new JLabel();
        private final PopupList assignmentList = new PopupList(new ArrayList<String>());
        private final JComboBox<String> cmbTask = new JComboBox<>(TASK_TYPES);
        private final JTextField txtOtherTask = new JTextField();
        private final JTextField txtLocation = new JTextField();
        private final JTextField txtDate = new JTextField(10);
        private final JLabel lblWeekday = new JLabel();
        private final JComboBox<String> cmbTime = new JComboBox<>();
        private final JTextArea txtDescription = new JTextArea(3, 30);
        private final JLabel lblMessage = new JLabel();
        private final JButton btnRefresh = new JButton("Refresh");
        private final JButton btnAssign = new JButton("Assign");
        private final JButton btnCancel = new JButton("Cancel");
        /** The option behind each row of cmbTime after the first row, in the same order. */
        private final List<AvailabilityOption> timeOptions = new ArrayList<>();
        private AssignmentDetails details;

        AssignmentDialog(AssignmentDetails details) {
            prepareComponents();
            window.setContentPane(createContent());
            connectListeners();

            showDetails(details);
            if (!hasAvailability(details.selections)) {
                showMessage(NO_AVAILABILITY_MESSAGE, ERROR_COLOR);
            }
            window.pack();
            window.setResizable(false);
            window.setLocationRelativeTo(volunteerView);
        }

        private void prepareComponents() {
            window.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            txtVolunteer.setEditable(false);
            prepareTextArea(txtVolunteer);
            prepareTextArea(txtDescription);
            assignmentList.setCellRenderer(new PopupRowRenderer());
            styleField(txtOtherTask, new Insets(4, 12, 4, 12));
            styleField(txtLocation, new Insets(4, 12, 4, 12));
            styleField(txtDate, new Insets(4, 12, 4, 12));
            for (JTextField field : Arrays.asList(txtOtherTask, txtLocation, txtDate)) {
                field.setFont(new Font(FONT_NAME, Font.PLAIN, 13));
                field.setForeground(TEXT_COLOR);
                field.addFocusListener(new RepaintListener());
            }
            styleComboBox(cmbTask);
            styleComboBox(cmbTime);
            stylePrimaryButton(btnAssign);
            btnAssign.setFont(new Font(FONT_NAME, Font.BOLD, 13));
            styleSecondaryButton(btnRefresh);
            styleSecondaryButton(btnCancel);
            lblWeekday.setFont(new Font(FONT_NAME, Font.PLAIN, 13));
            lblMessage.setFont(new Font(FONT_NAME, Font.PLAIN, 12));
            assignmentList.setFixedCellHeight(FILTER_ROW_HEIGHT);
            txtOtherTask.setToolTipText("The task name, used only when Other is chosen");
            txtDate.setToolTipText("Year-month-day, for example " + LocalDate.now());
            lblMessage.setVerticalAlignment(SwingConstants.TOP);
            lblMessage.setPreferredSize(new Dimension(500, 50));
        }

        /** The Tab key moves to the next field, as it does in the other fields. */
        private void prepareTextArea(JTextArea area) {
            area.setFont(new Font(FONT_NAME, Font.PLAIN, 13));
            area.setForeground(TEXT_COLOR);
            area.setOpaque(false);
            area.setBorder(BorderFactory.createEmptyBorder());
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, null);
            area.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, null);
        }

        private void styleComboBox(JComboBox<String> box) {
            box.setUI(new RoundedComboUI());
            box.setFont(new Font(FONT_NAME, Font.PLAIN, 13));
            box.setForeground(TEXT_COLOR);
            box.setBackground(FIELD_COLOR);
            box.setOpaque(false);
            box.setBorder(new RoundedBorder(LINE_COLOR, CONTROL_ARC, new Insets(4, 12, 4, 2)));
            box.setRenderer(new ComboRowRenderer());
            box.setMaximumRowCount(TASK_TYPES.length);
            box.addFocusListener(new RepaintListener());
            if (box.getAccessibleContext().getAccessibleChild(0) instanceof JPopupMenu) {
                ((JPopupMenu) box.getAccessibleContext().getAccessibleChild(0))
                        .setBorder(BorderFactory.createLineBorder(LINE_COLOR));
            }
        }

        private JScrollPane createRoundedPane(JComponent content, Color background) {
            JScrollPane pane = new JScrollPane(content);
            styleScrollBar(pane);
            pane.setBackground(background);
            pane.getViewport().setBackground(background);
            pane.setBorder(new RoundedBorder(LINE_COLOR, CONTROL_ARC, new Insets(6, 10, 6, 4)));
            return pane;
        }

        private JLabel createLabel(String text) {
            JLabel label = new JLabel(text);
            styleLabel(label);
            return label;
        }

        private void styleLabel(JLabel label) {
            label.setFont(new Font(FONT_NAME, Font.BOLD, 12));
            label.setForeground(INFO_COLOR);
            label.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 8));
        }

        private JPanel createContent() {
            JLabel title = new JLabel("Assign a task");
            title.setFont(new Font(FONT_NAME, Font.BOLD, 18));
            title.setForeground(SUCCESS_COLOR);
            JScrollPane volunteerPane = createRoundedPane(txtVolunteer, READ_ONLY_COLOR);
            volunteerPane.setPreferredSize(new Dimension(380, 124));
            JScrollPane assignmentsPane = createRoundedPane(assignmentList, Color.WHITE);
            assignmentsPane.setPreferredSize(new Dimension(380, 80));
            JScrollPane descriptionPane = createRoundedPane(txtDescription, FIELD_COLOR);
            descriptionPane.setPreferredSize(new Dimension(380, 66));
            styleLabel(lblAssignments);

            for (JComponent field : Arrays.asList(
                    txtOtherTask, txtLocation, cmbTask, cmbTime)) {
                field.setPreferredSize(new Dimension(380, 34));
            }
            txtDate.setPreferredSize(new Dimension(130, 34));

            JPanel datePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            datePanel.setBackground(Color.WHITE);
            datePanel.add(txtDate);
            datePanel.add(lblWeekday);
            lblWeekday.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));

            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            buttons.setBackground(Color.WHITE);
            buttons.add(btnRefresh);
            buttons.add(btnCancel);
            buttons.add(btnAssign);

            JPanel content = new JPanel(new GridBagLayout());
            content.setBackground(Color.WHITE);
            content.setBorder(BorderFactory.createEmptyBorder(16, 22, 18, 22));
            addRow(content, 0, null, title);
            addRow(content, 1, createLabel("Volunteer"), volunteerPane);
            addRow(content, 2, lblAssignments, assignmentsPane);
            addRow(content, 3, createLabel("Task*"), cmbTask);
            addRow(content, 4, createLabel("Other task name"), txtOtherTask);
            addRow(content, 5, createLabel("Location*"), txtLocation);
            addRow(content, 6, createLabel("Date* (YYYY-MM-DD)"), datePanel);
            addRow(content, 7, createLabel("Time of day*"), cmbTime);
            addRow(content, 8, createLabel("Description"), descriptionPane);
            addRow(content, 9, null, lblMessage);
            addRow(content, 10, null, buttons);
            return content;
        }

        /** A row without a label uses the whole width. */
        private void addRow(JPanel content, int row, JLabel label, JComponent field) {
            // A fixed size, because a scroll bar that appears later must not move the rows.
            Dimension size = field.getPreferredSize();
            field.setPreferredSize(size);
            field.setMinimumSize(size);

            GridBagConstraints position = new GridBagConstraints();
            position.gridy = row;
            position.insets = new Insets(4, 0, 4, 10);
            position.anchor = GridBagConstraints.NORTHWEST;
            if (label != null) {
                content.add(label, position);
                label.setLabelFor(field);
            }

            position.gridx = label == null ? 0 : 1;
            position.gridwidth = label == null ? 2 : 1;
            position.weightx = 1;
            position.fill = GridBagConstraints.HORIZONTAL;
            position.insets = new Insets(4, 0, 4, 0);
            content.add(field, position);
        }

        private void connectListeners() {
            btnRefresh.setToolTipText("Reads the volunteer's availability and tasks again");
            btnRefresh.addActionListener(new RefreshAssignmentListener());
            btnAssign.addActionListener(new AssignListener());
            btnCancel.addActionListener(new CancelAssignmentListener());
            cmbTask.addActionListener(new TaskTypeListener());
            txtDate.getDocument().addDocumentListener(new TaskDateListener());
            window.addWindowListener(new CloseAssignmentListener());
            window.getRootPane().registerKeyboardAction(new CancelAssignmentListener(),
                    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW);
        }

        /**
         * Shows fresh data about the volunteer. What the Coordinator typed stays. Returns a
         * sentence when the chosen time was removed or renamed, otherwise null.
         */
        private String showDetails(AssignmentDetails newDetails) {
            details = newDetails;
            String timeChange = showTimes(details.times);
            SkillsAvailability selections = details.selections;
            txtVolunteer.setText(details.volunteer.getFullName()
                    + "\nEmail: " + details.volunteer.getEmail()
                    + "\nLocation: " + details.volunteer.getLocation()
                    + "\nSkills: " + join(DisplayText.skillNames(selections.getSkills()))
                    + "\nDays: " + join(DisplayText.optionNames(selections.getDays()))
                    + "\nTimes: " + join(DisplayText.optionNames(selections.getTimes())));
            txtVolunteer.setCaretPosition(0);

            // Active tasks first, then the finished ones with the latest at the top.
            List<String> rows = new ArrayList<>();
            int activeTasks = 0;
            for (VolunteerAssignment assignment : details.assignments) {
                rows.add(activeTasks, formatAssignment(assignment));
                activeTasks += isActive(assignment) ? 1 : 0;
            }
            lblAssignments.setText("Tasks (" + activeTasks + " active)");
            assignmentList.setListData(rows.isEmpty()
                    ? new String[]{"No tasks yet."} : rows.toArray(new String[0]));
            showWeekday();
            updateControls();
            return timeChange;
        }

        /**
         * Fills the list of times again and chooses the same time_id as before. A time that
         * is gone leaves no choice, so another time is never used instead of it.
         */
        private String showTimes(List<AvailabilityOption> times) {
            AvailabilityOption chosen = getTime();
            timeOptions.clear();
            timeOptions.addAll(times);
            cmbTime.removeAllItems();
            cmbTime.addItem(CHOOSE_TIME);
            for (AvailabilityOption time : timeOptions) {
                cmbTime.addItem(time.getOptionName());
            }
            cmbTime.setSelectedIndex(0);
            if (chosen == null) {
                return null;
            }

            for (int i = 0; i < timeOptions.size(); i++) {
                AvailabilityOption time = timeOptions.get(i);
                if (time.getOptionId() == chosen.getOptionId()) {
                    cmbTime.setSelectedIndex(i + 1);
                    return time.getOptionName().equals(chosen.getOptionName()) ? null
                            : "The chosen time of day is now called "
                            + time.getOptionName() + ".";
                }
            }
            return TIME_REMOVED_MESSAGE;
        }

        private String join(List<String> names) {
            return names.isEmpty() ? "None saved" : String.join(", ", names);
        }

        private boolean isOtherTask() {
            return OTHER_TASK.equals(cmbTask.getSelectedItem());
        }

        /** Returns an empty text when no task is chosen or typed. */
        private String getTaskName() {
            if (isOtherTask()) {
                return txtOtherTask.getText().trim();
            }
            return cmbTask.getSelectedIndex() <= 0
                    ? "" : String.valueOf(cmbTask.getSelectedItem());
        }

        /** Returns null when no time is chosen. */
        private AvailabilityOption getTime() {
            int index = cmbTime.getSelectedIndex() - 1;
            return index >= 0 && index < timeOptions.size() ? timeOptions.get(index) : null;
        }

        private void showWeekday() {
            LocalDate date = readDate(txtDate.getText().trim());
            if (date == null) {
                lblWeekday.setText("");
                return;
            }
            boolean available = containsOption(
                    details.selections.getDays(), date.getDayOfWeek().getValue());
            lblWeekday.setText(getWeekday(date) + (available ? "" : " (not available)"));
            lblWeekday.setForeground(available ? SUCCESS_COLOR : ERROR_COLOR);
        }

        private void updateControls() {
            boolean enabled = !assigning && hasAvailability(details.selections);
            cmbTask.setEnabled(enabled);
            txtOtherTask.setEnabled(enabled && isOtherTask());
            txtLocation.setEnabled(enabled);
            txtDate.setEnabled(enabled);
            for (JTextField field : Arrays.asList(txtOtherTask, txtLocation, txtDate)) {
                field.setBackground(field.isEnabled() ? FIELD_COLOR : DISABLED_COLOR);
            }
            cmbTime.setEnabled(enabled);
            txtDescription.setEnabled(enabled);
            btnAssign.setEnabled(enabled && !refreshingAssignment);
            btnRefresh.setEnabled(!assigning && !refreshingAssignment);
            btnCancel.setEnabled(!assigning);
        }

        private void showMessage(String message, Color color) {
            lblMessage.setForeground(color);
            lblMessage.setText(DisplayText.wrapped(message, DIALOG_MESSAGE_WIDTH));
        }
    }

    // ----- Small data holders -----

    /** One column of the Filters popup. The keys ignore letter case, the labels are shown. */
    private static class FilterCategory {
        private final String title;
        private final int width;
        private final Map<String, String> options = new LinkedHashMap<>();
        private final Map<String, String> selected = new LinkedHashMap<>();

        FilterCategory(String title, int width) {
            this.title = title;
            this.width = width;
        }

        void addOption(String key, String label) {
            options.putIfAbsent(key, label);
        }

        /** An unused category matches everybody. Otherwise one of the values must be chosen. */
        boolean matches(Iterable<String> values) {
            if (selected.isEmpty()) {
                return true;
            }
            boolean anyValue = false;
            for (String value : values) {
                anyValue = true;
                if (selected.containsKey(toKey(value))) {
                    return true;
                }
            }
            return !anyValue && selected.containsKey(NONE_KEY);
        }
    }

    private static class VolunteerDetails {
        /** Why the signed-in user may not read this, or null. */
        private String accessRefusal;
        private boolean fromList;
        private UserAccount account;
        private Volunteer profile;
        private SkillsAvailability selections;
    }

    private static class VolunteerListData {
        /** Why the signed-in user may not read this, or null. */
        private String accessRefusal;
        private List<Volunteer> volunteers;
        private List<SkillsAvailability> selections;
        private List<VolunteerAssignment> assignments;
        private List<Skill> predefinedSkills;
        private List<AvailabilityOption> days;
        private List<AvailabilityOption> times;
    }

    private static class UnreadCount {
        /** Why the signed-in user may not read this, or null. */
        private String accessRefusal;
        /** Null when the number could not be read. */
        private Integer count;
    }

    private static class AssignmentDetails {
        private int userId;
        /** Why the signed-in user may not read this, or null. */
        private String accessRefusal;
        /** Why nothing can be assigned to this person, or null. Then volunteer is null too. */
        private String refusal;
        private Volunteer volunteer;
        private SkillsAvailability selections;
        private List<AvailabilityOption> times;
        private List<VolunteerAssignment> assignments;
    }

    private static class AssignmentResult {
        private boolean assigned;
        private boolean notificationFailed;
        private String refusal;
        /** Fresh data that was read because the DAO refused to save, or null. */
        private AssignmentDetails details;
    }

    private static class RegistrationResult {
        private boolean registered;
        /** True when the signed-in user, not the volunteer, was the reason. */
        private boolean accessRefused;
        private String refusal;
    }

    private static class ContactDraft {
        private final int userId;
        private final String phone;
        private final String location;

        ContactDraft(int userId, String phone, String location) {
            this.userId = userId;
            this.phone = phone;
            this.location = location;
        }
    }
}
