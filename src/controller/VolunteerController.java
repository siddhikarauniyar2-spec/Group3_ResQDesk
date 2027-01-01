package controller;

import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.formdev.flatlaf.util.HiDPIUtils;
import dao.ContactPolicy;
import dao.SkillsAvailabilityDao;
import dao.VolunteerAssignmentDao;
import dao.VolunteerDao;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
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
import java.awt.Image;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.LayoutManager2;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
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
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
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
import javax.swing.Timer;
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
import javax.swing.plaf.basic.BasicScrollPaneUI;
import javax.swing.plaf.basic.BasicSeparatorUI;
import javax.swing.plaf.basic.BasicTextAreaUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;
import model.AvailabilityOption;
import model.EmailMessage;
import model.RegistrationResult;
import model.Skill;
import model.SkillsAvailability;
import model.UserAccount;
import model.Volunteer;
import model.VolunteerAssignment;
import org.netbeans.lib.awtextra.AbsoluteConstraints;

/**
 * Coordinator screen: shows every Volunteer account, approves registrations, and assigns
 * tasks through the Task column. An assigned volunteer gets a notification and an email.
 *
 * coordinatorUserId is the signed-in coordinator. The account in the form is chosen with a
 * table row, a full name or an email. It stays chosen whatever is typed afterwards. Only the
 * volunteer can change personal details, so this screen only compares them.
 *
 * Every database call runs in one of the SwingWorker classes near the end of this file:
 * doInBackground() uses only the DAOs and the email service, and done() runs on the EDT and
 * uses only Swing.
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
    private static final int MAX_NAME_LENGTH = 150;
    private static final int MAX_EMAIL_LENGTH = 150;
    /** The automatic lookup waits this long after the last letter that was typed. */
    private static final int LOOKUP_DELAY_MILLISECONDS = 600;

    private static final String[] TABLE_COLUMNS
            = {"Name", "Skill", "Availability", "Task", "Status"};
    /**
     * Typical texts fit into these widths with every Windows scaling, also beside a scroll
     * bar. Without a scroll bar, the table makes each column two units wider.
     */
    private static final int[] TABLE_COLUMN_WIDTHS = {114, 109, 172, 135, 114};
    private static final int NAME_COLUMN = 0;
    private static final int SKILL_COLUMN = 1;
    private static final int AVAILABILITY_COLUMN = 2;
    private static final int TASK_COLUMN = 3;
    private static final int STATUS_COLUMN = 4;
    private static final int NO_ROW = -1;
    private static final int NO_USER = 0;
    /** The volunteerId of an account without a profile. No row in the database has it. */
    private static final int NO_VOLUNTEER = 0;

    /** Status labels that are worked out here. They are not stored in the database. */
    private static final String AVAILABLE_LABEL = "Available";
    private static final String NO_AVAILABILITY_LABEL = "No availability";
    private static final String ASSIGN_ACTION = "Assign";
    private static final String VIEW_ACTION = "View";
    /** A dash for somebody who cannot have tasks yet, as in the approved design. */
    private static final String NO_TASK_ACTION = "\u2014";
    /** A small dot between short texts in one line. */
    private static final String SEPARATOR = " \u00B7 ";

    private static final String CHOOSE_TASK = "Choose a task";
    private static final String CHOOSE_TIME = "Choose a time";
    private static final String OTHER_TASK = "Other";
    private static final String[] TASK_TYPES = {CHOOSE_TASK, "Food Distribution",
        "Shelter Support", "Supply Delivery", "Evacuation", "First Aid Support",
        "Logistics Support", OTHER_TASK};
    private static final int MAX_TASK_LENGTH = 150;
    private static final int MAX_TASK_LOCATION_LENGTH = 255;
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
    private static final int SHOWN_EMAIL_LENGTH = 40;
    private static final String TICK_SVG = "tickicon.svg";
    private static final String TICK_PNG = "Tick-Vector.png";
    /** The pills in the previews of skills, days and times. */
    private static final int OPTION_HEIGHT = 30;
    private static final int OPTION_ROW_HEIGHT = 38;
    private static final int OPTION_GAP = 8;
    private static final int OPTION_MIN_WIDTH = 80;
    private static final int OPTION_PADDING = 42;
    private static final int OPTION_ARC = 30;
    private static final int MAX_PREVIEW_HEIGHT = 220;
    /** The space for text on a details button, left of its arrow. */
    private static final int DETAILS_TEXT_WIDTH = 240;

    private static final String IMAGE_FOLDER = "/images/";
    private static final String SVG_FOLDER = "/images/svg/";
    /** The logo of the Design View with two and three times as many pixels. */
    private static final String[] LARGER_LOGOS
            = {"ResQDesk_White_320x294.png", "ResQDesk_White_480x441.png"};

    private static final Color TEXT_COLOR = new Color(33, 33, 33);
    private static final Color HINT_COLOR = new Color(130, 140, 135);
    private static final Color INFO_COLOR = new Color(50, 60, 55);
    /** The grey of the icons in the design, also for the table header and for small notes. */
    private static final Color MUTED_COLOR = new Color(0x647069);
    private static final Color SUCCESS_COLOR = new Color(27, 99, 56);
    private static final Color ERROR_COLOR = new Color(185, 28, 28);
    /** Something was saved, but a notification or an email needs attention. */
    private static final Color WARNING_COLOR = new Color(0x965F05);
    private static final Color FILTERS_COLOR = new Color(50, 60, 55);
    private static final Color PRIMARY_COLOR = new Color(0x195B40);
    private static final Color LIGHT_GREEN = new Color(0xDEF3D6);
    /** The text of a selected skill, day or time, as on the volunteer's own page. */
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
    private static final int ARROW_ICON_SIZE = 17;
    private static final int TICK_ICON_SIZE = 10;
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
    private static final Color CELL_TEXT_COLOR = new Color(0x2F6B4B);
    private static final Color HEADER_COLOR = new Color(0xF4F7F1);
    private static final Color SELECTED_ROW_COLOR = new Color(0xE3EFE1);
    private static final Color READ_ONLY_COLOR = new Color(0xF1F4F1);
    /** The lines between the rows end this far before the edges of the card. */
    private static final int ROW_LINE_INSET = 14;
    private static final int PILL_HEIGHT = 26;
    private static final int PILL_PADDING = 10;
    private static final int PILL_LINE_HEIGHT = 14;
    /** Background, text, and the line that a pill gets only on a selected row. */
    private static final Color[] GREEN_PILL
            = {LIGHT_GREEN, new Color(0x1E692D), new Color(0xB9DBB1)};
    private static final Color[] BLUE_PILL
            = {new Color(0xECF3FB), new Color(0x1E4E9E), new Color(0xC3D6F2)};
    private static final Color[] YELLOW_PILL
            = {new Color(0xFEF0CD), new Color(0x965F05), new Color(0xF0D58C)};
    private static final Color[] GREY_PILL
            = {new Color(0xEEF0EF), new Color(0x5B665F), new Color(0xD5DAD7)};

    private static final String VOLUNTEER_SUPPLIED_MESSAGE
            = "Not needed for registration. The volunteer adds this on their own "
            + "Skills & Availability page.";
    private static final String NOT_A_VOLUNTEER_MESSAGE
            = "This is not a Volunteer account, so it cannot be registered here.";
    private static final String ROLE_CHANGED_MESSAGE
            = "This account no longer has the Volunteer role, so its details cannot be "
            + "shown and it cannot be registered.";
    private static final String INCOMPLETE_PROFILE_MESSAGE
            = "The volunteer must first save a valid Nepal mobile number and a location in "
            + "Profile & Settings.";
    private static final String REGISTRATION_FAILED_TITLE = "Registration Failed";
    private static final String RESTORE_DETAILS = "Restore Saved Details";
    private static final String KEEP_EDITING = "Keep Editing";
    private static final String DATABASE_ERROR_MESSAGE
            = "A database error occurred. Please try again.";
    private static final String REGISTRATION_ERROR_MESSAGE
            = "Nobody was registered. " + DATABASE_ERROR_MESSAGE;
    private static final String LIST_FAILED_MESSAGE
            = "The volunteer list could not be loaded. Click Refresh to try again.";
    private static final String REGISTERED_TEXT = "The volunteer was registered";
    private static final String ASSIGNED_TEXT = "The task was assigned";
    private static final String LIST_REFRESH_FAILED_TEXT
            = ", but the list could not be refreshed. Click Refresh to try again.";

    private final int coordinatorUserId;
    private final view.Volunteer volunteerView;
    private final VolunteerDao volunteerDAO;
    private final SkillsAvailabilityDao skillsDAO;
    private final VolunteerAssignmentDao assignmentDAO;
    /** The connection to the other modules, or null while they are not merged. */
    private final ScreenLinks screenLinks;
    /** Independent of the other modules, so it also works while they are not merged. */
    private final EmailService emailService;

    /** Created by this controller at runtime. They are not in the NetBeans design. */
    private final JButton btnClearForm;
    private final JButton btnRefreshList;
    private final JLabel lblSelectedAccount;
    private final JLabel lblVolunteersEmpty;

    /** Loaded once for the whole life of the screen, never while it is painted. */
    private final BoxIcon arrowIcon;
    private final Icon checkBoxIcon = new CheckBoxIcon(createIcon(
            TICK_SVG, loadPng(TICK_PNG), TICK_ICON_SIZE).inColor(Color.WHITE));
    private final Icon tickIcon = createTickIcon();
    private final List<SidebarEntry> sidebarEntries = new ArrayList<>();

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
    /** Every option of the database, read together with the list. For the three previews. */
    private List<Skill> predefinedSkills = new ArrayList<>();
    private List<AvailabilityOption> allDays = new ArrayList<>();
    private List<AvailabilityOption> allTimes = new ArrayList<>();
    private boolean volunteerListLoaded;
    private boolean loadingList;
    private boolean changingTableSelection;

    private final FilterCategory skillFilter = new FilterCategory("Skills", 150);
    private final FilterCategory dayFilter = new FilterCategory("Days", 134);
    private final FilterCategory timeFilter = new FilterCategory("Times", 138);
    private final FilterCategory locationFilter = new FilterCategory("Location", 138);
    private final FilterCategory statusFilter = new FilterCategory("Status", 128);
    private final List<FilterCategory> filterCategories = Arrays.asList(
            skillFilter, dayFilter, timeFilter, locationFilter, statusFilter);
    /** The check boxes of the open Filters popup. */
    private final List<JCheckBox> filterBoxes = new ArrayList<>();

    /** The open assignment dialog, or null. */
    private AssignmentDialog assignmentDialog;

    /** The chosen account, or null. Typing into the fields never changes or removes it. */
    private VolunteerDetails target;
    /** Looks up a typed name or email after a short pause, so not for every letter. */
    private final Timer lookupTimer
            = new Timer(LOOKUP_DELAY_MILLISECONDS, new LookupTimerListener());
    /** The name and the email that were looked up last. The same text is not read twice. */
    private String lastLookupText = "";
    /** The assignment IDs whose email is on its way, so that none is sent twice at once. */
    private final Set<Integer> sendingEmails = new HashSet<>();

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

    /**
     * For use without the other modules: a demonstration badge, no notifications, and a warning
     * instead of every other screen. Assignment emails work here too.
     */
    public VolunteerController(int coordinatorUserId, view.Volunteer volunteerView,
                               VolunteerDao volunteerDAO, SkillsAvailabilityDao skillsDAO,
                               VolunteerAssignmentDao assignmentDAO) {
        this(coordinatorUserId, volunteerView, volunteerDAO, skillsDAO, assignmentDAO, null);
    }

    /** With the other modules. Emails use the sender account of this computer. */
    public VolunteerController(int coordinatorUserId, view.Volunteer volunteerView,
                               VolunteerDao volunteerDAO, SkillsAvailabilityDao skillsDAO,
                               VolunteerAssignmentDao assignmentDAO,
                               ScreenLinks screenLinks) {
        this(coordinatorUserId, volunteerView, volunteerDAO, skillsDAO, assignmentDAO,
                screenLinks, new SmtpEmailService());
    }

    /**
     * With another email service, for example the shared one of the team.
     *
     * Creates the runtime components first and then connects every listener once. It must
     * run on the EDT because it changes Swing components. It does not use the database.
     */
    public VolunteerController(int coordinatorUserId, view.Volunteer volunteerView,
                               VolunteerDao volunteerDAO, SkillsAvailabilityDao skillsDAO,
                               VolunteerAssignmentDao assignmentDAO,
                               ScreenLinks screenLinks, EmailService emailService) {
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
        this.emailService = Objects.requireNonNull(emailService, "emailService");
        claimView();

        // Step 2: create and prepare everything the listeners use.
        arrowIcon = createIcon("akar-icons_chevron-down-small.svg",
                volunteerView.getSkillsArrowLabel().getIcon(), ARROW_ICON_SIZE);
        styleFonts(volunteerView.getContentPane());
        styleLogo();
        styleTopBar();
        styleSidebar();
        btnClearForm = createClearFormButton();
        btnRefreshList = createRefreshButton();
        lblSelectedAccount = createSelectedAccountLabel();
        lblVolunteersEmpty = createVolunteersEmptyLabel();
        lookupTimer.setRepeats(false);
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
        btnRefreshList.addActionListener(new RefreshListListener());
        volunteerView.getRootPane().registerKeyboardAction(new RefreshListListener(),
                KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        volunteerView.addViewSkillsListener(new ViewSkillsListener());
        volunteerView.addViewDaysListener(new ViewDaysListener());
        volunteerView.addViewTimesListener(new ViewTimesListener());
        volunteerView.addFilterListener(new FilterListener());
        volunteerView.addFiltersIconListener(new FiltersIconListener());
        volunteerView.addSkillsArrowListener(new SkillsArrowListener());
        volunteerView.addDaysArrowListener(new DaysArrowListener());
        volunteerView.addTimesArrowListener(new TimesArrowListener());

        volunteerView.addFullNameEnterListener(new LookupEnterListener());
        volunteerView.addFullNameChangeListener(new LookupTextListener(nameText));
        volunteerView.addFullNameFocusListener(nameText);
        volunteerView.addFullNameFocusListener(new LookupFocusListener());
        volunteerView.addEmailEnterListener(new LookupEnterListener());
        volunteerView.addEmailChangeListener(new LookupTextListener(emailText));
        volunteerView.addEmailFocusListener(emailText);
        volunteerView.addEmailFocusListener(new LookupFocusListener());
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
        closeMessageDialogs();
        volunteerView.setVisible(false);
        disposeIfIdle();
    }

    /** Java would show an open warning again together with the next opening of the screen. */
    private void closeMessageDialogs() {
        for (Window window : volunteerView.getOwnedWindows()) {
            if (window instanceof JDialog) {
                window.dispose();
            }
        }
    }

    /** Makes every answer that is still on its way too old to change the screen. */
    private void ignorePendingAnswers() {
        screenSession++;
        listRequest++;
        targetRequest++;
        assignmentRequest++;
        badgeRequest++;
        lookupTimer.stop();
        opening = false;
        lookingUp = false;
        loadingList = false;
    }

    /** Waits for a running save or email, because Java may exit with the last window. */
    private void disposeIfIdle() {
        if (!registering && !assigning && sendingEmails.isEmpty()
                && !volunteerView.isVisible()) {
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
        } else if (!sendingEmails.isEmpty()) {
            showMessage("The last assignment was saved. Its email is still being sent...",
                    INFO_COLOR);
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
        loadingList = false;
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
        double scale = volunteerView.getGraphicsConfiguration()
                .getDefaultTransform().getScaleY();
        long pixels = Math.round(size * scale);
        // A very small addition, because Java cuts off the decimals.
        return pixels == size * scale
                ? font : font.deriveFont((float) ((pixels + 0.01) / scale));
    }

    private void styleTopBar() {
        JPanel topBar = volunteerView.getTopBarPanel();
        JTextField searchField = volunteerView.getSearchField();
        styleField(searchField, new Insets(6, 36, 6, 10));
        styleControlIcon(volunteerView.getSearchIconLabel(), "searchicon.svg", searchField);

        JButton filtersButton = volunteerView.getFiltersButton();
        place(topBar, filtersButton, 374, 14, 94, 36);
        styleButton(filtersButton, Color.WHITE, LINE_COLOR, new Insets(0, 32, 0, 6));
        styleControlIcon(volunteerView.getFiltersIconLabel(), "filters.svg", filtersButton);

        JButton bell = volunteerView.getNotificationsButton();
        bell.setIcon(createIcon("iconamoon_notification.svg", bell.getIcon(), BELL_ICON_SIZE));
        styleButton(bell, Color.WHITE, null, new Insets(0, 0, 0, 0));
        bell.setToolTipText("Notifications");

        JLabel avatar = volunteerView.getAvatarLabel();
        avatar.setUI(new RoundedLabelUI(AVATAR_LINE_COLOR));
        avatar.setOpaque(false);
        avatar.setBackground(AVATAR_COLOR);
        avatar.setForeground(PRIMARY_COLOR);
        placeInMiddle(topBar, avatar, avatar.getBounds(), AVATAR_SIZE);

        JLabel badge = volunteerView.getBadgeCountLabel();
        badge.setUI(new RoundedLabelUI(null));
        badge.setOpaque(false);
        badge.setVisible(false);

        volunteerView.getUserNameLabel().setUI(new FittedLabelUI());
        place(topBar, volunteerView.getUserNameLabel(), 930, 14, 124, 18);
        place(topBar, volunteerView.getUserRoleLabel(), 930, 32, 124, 16);
    }

    /** Puts an icon into the left end of a control, in the middle of its height. */
    private void styleControlIcon(JLabel iconLabel, String svgFile, JComponent control) {
        styleIconLabel(iconLabel, createIcon(svgFile, iconLabel.getIcon(), SMALL_ICON_SIZE));
        placeInMiddle(volunteerView.getTopBarPanel(), iconLabel, new Rectangle(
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
        for (Component component : volunteerView.getSidebarPanel().getComponents()) {
            if (component instanceof JSeparator) {
                ((JSeparator) component).setUI(new LineUI());
                component.setForeground(CARD_LINE_COLOR);
            }
        }

        addSidebarEntry(volunteerView.getDashboardNavigationButton(), "dashboard.svg");
        addSidebarEntry(volunteerView.getIncidentNavigationButton(), "incident.svg");
        addSidebarEntry(volunteerView.getAidRequestNavigationButton(), "aid-request.svg");
        addSidebarEntry(volunteerView.getInventoryNavigationButton(), "inventory.svg");
        addSidebarEntry(volunteerView.getAllocationNavigationButton(), "allocation.svg");
        addSidebarEntry(volunteerView.getSheltersNavigationButton(), "shelter.svg");
        addSidebarEntry(volunteerView.getVolunteersNavigationButton(), "volunteer.svg");
        addSidebarEntry(volunteerView.getDonationsNavigationButton(), "donation.svg");
        addSidebarEntry(volunteerView.getReportsNavigationButton(), "reports.svg");
        addSidebarEntry(volunteerView.getProfileSettingsNavigationButton(),
                "profilensettings.svg");
        addSidebarEntry(volunteerView.getLogOutNavigationButton(), "logout.svg");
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
            placeInMiddle(volunteerView.getSidebarPanel(), iconLabel, new Rectangle(
                    button.getX() + SIDEBAR_ICON_INSET, button.getY(),
                    SMALL_ICON_SIZE, button.getHeight()), SMALL_ICON_SIZE);
        }
        sidebarEntries.add(new SidebarEntry(button, iconLabel,
                icon.inColor(MUTED_COLOR), icon.inColor(Color.WHITE)));
    }

    /** The icon of a button is the label that lies on it. The logo is never an icon. */
    private JLabel findSidebarIcon(JToggleButton button) {
        for (Component component : volunteerView.getSidebarPanel().getComponents()) {
            Rectangle bounds = component.getBounds();
            if (component instanceof JLabel && component != volunteerView.getLogoLabel()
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
        field.setBorder(new RoundedBorder(false, LINE_COLOR, CONTROL_ARC, padding));
    }

    /** Nimbus keeps the keyboard actions in its own UI, so they are copied to the new one. */
    private static void changeUI(JComponent component, ComponentUI ui) {
        InputMap keys = SwingUtilities.getUIInputMap(component, JComponent.WHEN_FOCUSED);
        if (component instanceof AbstractButton) {
            ((AbstractButton) component).setUI((ButtonUI) ui);
        } else {
            ((JTextComponent) component).setUI((TextUI) ui);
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
        URL url = VolunteerController.class.getResource(SVG_FOLDER + fileName);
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
        URL url = VolunteerController.class.getResource(IMAGE_FOLDER + fileName);
        return url == null ? null : new ImageIcon(url);
    }

    /** The tick is smaller than the space it has on a pill, so its vector is enlarged. */
    private static BoxIcon createTickIcon() {
        FlatSVGIcon tick = loadSvg(TICK_SVG);
        return tick == null ? createIcon(TICK_SVG, loadPng(TICK_PNG), TICK_ICON_SIZE)
                : new BoxIcon(tick.derive((float) TICK_ICON_SIZE / tick.getIconWidth()),
                        TICK_ICON_SIZE, null);
    }

    private static boolean isUsable(Icon icon) {
        return icon != null && icon.getIconWidth() > 0 && icon.getIconHeight() > 0;
    }

    /** The label keeps its place and size. The small logo stays in use without larger ones. */
    private void styleLogo() {
        JLabel logo = volunteerView.getLogoLabel();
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

    // ----- Notification badge -----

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
        // One digit gives a circle. A wider badge grows to the left, never into the avatar.
        int width = text.length() == 1 ? BADGE_HEIGHT : Math.max(BADGE_HEIGHT, textWidth + 8);
        Rectangle bell = volunteerView.getNotificationsButton().getBounds();
        int left = bell.x + bell.width / 2 + BADGE_OFFSET - BADGE_HEIGHT / 2;
        int top = bell.y + bell.height / 2 - BADGE_OFFSET - BADGE_HEIGHT / 2;
        int rightLimit = volunteerView.getAvatarLabel().getX() - BADGE_AVATAR_GAP;

        badge.setText(text);
        badge.setBackground(count == null ? DISABLED_TEXT_COLOR : BADGE_COLOR);
        volunteerView.getNotificationsButton().setToolTipText(count == null
                ? "The number of unread notifications could not be read."
                : "Notifications: " + count + " unread");
        place(volunteerView.getTopBarPanel(), badge,
                Math.min(left, rightLimit - width), top, width, BADGE_HEIGHT);
        badge.setVisible(count == null || count > 0);
    }

    /** Without a number and without a claim. An answer that is still on its way is ignored. */
    private void hideUnreadCount() {
        badgeRequest++;
        volunteerView.getBadgeCountLabel().setVisible(false);
        volunteerView.getNotificationsButton().setToolTipText("Notifications");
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
        selectEntry(volunteerView.getVolunteersNavigationButton());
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
        if (problem != null && session == screenSession && volunteerView.isVisible()) {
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
                    screen, coordinatorUserId, new ReturnCallback(screenSession))) {
                return null;
            }
            // When this account has lost its role, a missing connection is not the known
            // reason. Logging out needs no role.
            return accessRefused && screen != ScreenLinks.Screen.LOG_OUT
                    ? NavigationProblem.ACCESS_DENIED : NavigationProblem.NOT_CONNECTED;
        } catch (SecurityException e) {
            LOGGER.log(Level.WARNING, "The navigation service refused " + screen, e);
            return NavigationProblem.ACCESS_DENIED;
        } catch (RuntimeException | LinkageError e) {
            LOGGER.log(Level.SEVERE, "Could not open " + screen, e);
            return NavigationProblem.FAILED;
        } finally {
            volunteerView.getRootPane().setCursor(null);
        }
    }

    /**
     * The request runs in this click event, so the sidebar is painted at once. Otherwise the
     * change would only be painted when the request is already finished.
     */
    private void showRequest() {
        volunteerView.getRootPane().setCursor(
                Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        JPanel sidebar = volunteerView.getSidebarPanel();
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
        showWarning(problem.title, String.format(problem.message, screenName));
    }

    /** Why another screen was not opened. %s is for example "The Dashboard screen". */
    private enum NavigationProblem {

        NOT_CONFIGURED("Integration Required",
                "%s cannot be opened, because Volunteer Management\n"
                + "is running without the application navigation service."),
        NOT_CONNECTED("Integration Required",
                "%s is not connected to Volunteer Management yet.\n"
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
            } else if (session == screenSession && volunteerView.isVisible()) {
                showActiveEntry();
                refreshUnreadCount();
                if (!accessRefused) {
                    // The other screen may have added an account or completed a profile.
                    loadVolunteerList(null);
                }
            }
        }
    }

    // ----- Styling: this screen -----

    private void styleCards() {
        JPanel volunteersCard = volunteerView.getVolunteersCardPanel();
        JPanel registerCard = volunteerView.getRegisterCardPanel();
        styleCard(volunteersCard);
        styleCard(registerCard);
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
        styleIconLabel(volunteerView.getSkillsArrowLabel(), arrowIcon);
        styleIconLabel(volunteerView.getDaysArrowLabel(), arrowIcon);
        styleIconLabel(volunteerView.getTimesArrowLabel(), arrowIcon);
        stylePrimaryButton(volunteerView.getRegisterButton());
        styleButton(btnClearForm, Color.WHITE, null, new Insets(0, 4, 0, 4));
        styleButton(btnRefreshList, Color.WHITE, null, new Insets(0, 4, 0, 4));

        // The count of three groups needs more space than the designed "24 Volunteers".
        JLabel countLabel = volunteerView.getVolunteerCountLabel();
        countLabel.setUI(new FittedLabelUI());
        place(volunteersCard, countLabel, 226, 22, 332, 20);
        // An assignment reports three results: what was saved, the notification and the email.
        JLabel statusLabel = volunteerView.getStatusLabel();
        statusLabel.setVerticalAlignment(SwingConstants.CENTER);
        place((JPanel) statusLabel.getParent(), statusLabel, 930, 69, 340, 80);
        updateFormState();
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
            } else if (component == lblSelectedAccount) {
                place(card, component, 24, 534, 292, 18);
            } else if (component == volunteerView.getRegisterButton()) {
                place(card, component, bounds.x, 489, bounds.width, bounds.height);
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
        return createTextButton("Clear form", volunteerView.getRegisterCardPanel(),
                new AbsoluteConstraints(246, 3, 70, 22));
    }

    private JButton createRefreshButton() {
        JButton button = createTextButton("Refresh", volunteerView.getVolunteersCardPanel(),
                new AbsoluteConstraints(570, 20, 66, 24));
        button.setToolTipText("Reads the list again (F5). New accounts appear here.");
        return button;
    }

    private JButton createTextButton(String text, JPanel card, AbsoluteConstraints place) {
        JButton button = new JButton(text);
        button.setFont(createFont(Font.PLAIN, 12));
        button.setForeground(SUCCESS_COLOR);
        button.setHorizontalAlignment(SwingConstants.RIGHT);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setContentAreaFilled(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        card.add(button, place);
        card.revalidate();
        card.repaint();
        return button;
    }

    private JLabel createSelectedAccountLabel() {
        JLabel label = new JLabel();
        label.setUI(new FittedLabelUI());
        showAsPlainText(label);
        label.setFont(createFont(Font.PLAIN, 12));
        label.setForeground(MUTED_COLOR);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        volunteerView.getRegisterCardPanel().add(
                label, new AbsoluteConstraints(24, 534, 292, 18));
        return label;
    }

    private JLabel createVolunteersEmptyLabel() {
        JLabel label = new JLabel();
        label.setFont(createFont(Font.PLAIN, 13));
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
        table.setFont(createFont(Font.PLAIN, 13));
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(SELECTED_ROW_COLOR);
        table.setSelectionForeground(TEXT_COLOR);

        JTableHeader header = table.getTableHeader();
        header.setDefaultRenderer(new HeaderRenderer());
        header.setFont(createFont(Font.BOLD, 13));
        header.setPreferredSize(new Dimension(0, 40));
        header.setBackground(HEADER_COLOR);

        JScrollPane scrollPane = (JScrollPane) SwingUtilities.getAncestorOfClass(
                JScrollPane.class, table);
        styleScrollPane(scrollPane);
        // The piece of the header above the scroll bar. Nimbus would paint it blue-grey.
        JPanel headerEnd = new JPanel();
        headerEnd.setBackground(HEADER_COLOR);
        scrollPane.setCorner(ScrollPaneConstants.UPPER_TRAILING_CORNER, headerEnd);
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
        startLoadingList(savedText, false);
    }

    /** The Refresh button and F5. New accounts appear without closing this screen. */
    private void refreshVolunteerList() {
        if (!accessRefused && !loadingList) {
            showMessage("Refreshing the list...", INFO_COLOR);
            startLoadingList(null, true);
        }
    }

    private void startLoadingList(String savedText, boolean requestedByUser) {
        listRequest++;
        loadingList = true;
        btnRefreshList.setEnabled(false);
        if (!volunteerListLoaded) {
            showVolunteersEmptyMessage("Loading volunteers...");
        }
        new LoadListTask(listRequest, savedText, requestedByUser).execute();
    }

    private void clearVolunteerList() {
        allVolunteers = new ArrayList<>();
        selectionsByVolunteerId.clear();
        assignmentsByVolunteerId.clear();
        for (FilterCategory category : filterCategories) {
            category.options.clear();
        }
        predefinedSkills = new ArrayList<>();
        allDays = new ArrayList<>();
        allTimes = new ArrayList<>();
        volunteerListLoaded = false;
        showRows(new ArrayList<Volunteer>());
        showVolunteerCount(null);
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
        predefinedSkills = data.predefinedSkills;
        allDays = data.days;
        allTimes = data.times;
        updateFilterOptions();
        volunteerListLoaded = true;
        if (accessRefused) {
            accessRefused = false;
            refreshUnreadCount();
        }
        refreshTarget();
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
        showVolunteerCount(matches);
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
        } finally {
            changingTableSelection = false;
        }
        selectTargetRow();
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

    /** An account without a profile has no volunteer_id, so nothing can be saved for it. */
    private static boolean hasProfile(Volunteer volunteer) {
        return volunteer.getVolunteerId() != NO_VOLUNTEER;
    }

    private SkillsAvailability getSelections(Volunteer volunteer) {
        SkillsAvailability selections = hasProfile(volunteer)
                ? selectionsByVolunteerId.get(volunteer.getVolunteerId()) : null;
        return selections == null ? new SkillsAvailability() : selections;
    }

    private String getEmptyMessage() {
        if (!displayedVolunteers.isEmpty()) {
            return "";
        }
        return allVolunteers.isEmpty()
                ? "No Volunteer accounts exist yet."
                : "No volunteers match your search or filters.";
    }

    private void showVolunteersEmptyMessage(String message) {
        lblVolunteersEmpty.setText(message);
        lblVolunteersEmpty.setVisible(!message.isEmpty());
    }

    /** Counts the rows that are shown. volunteers is null while there is no list. */
    private void showVolunteerCount(List<Volunteer> volunteers) {
        if (volunteers == null) {
            volunteerView.setVolunteerCount("");
            volunteerView.getVolunteerCountLabel().setToolTipText(null);
            return;
        }

        int[] counts = new int[RegistrationState.values().length];
        for (Volunteer volunteer : volunteers) {
            counts[RegistrationState.of(volunteer).ordinal()]++;
        }
        volunteerView.setVolunteerCount(
                counts[RegistrationState.APPROVED.ordinal()] + " approved" + SEPARATOR
                + counts[RegistrationState.PENDING_APPROVAL.ordinal()] + " pending" + SEPARATOR
                + counts[RegistrationState.INCOMPLETE_PROFILE.ordinal()] + " incomplete");
        volunteerView.getVolunteerCountLabel().setToolTipText("Showing " + volunteers.size()
                + " of " + allVolunteers.size() + " Volunteer accounts");
    }

    // ----- Task and Status columns -----

    private List<VolunteerAssignment> getAssignments(Volunteer volunteer) {
        List<VolunteerAssignment> assignments = hasProfile(volunteer)
                ? assignmentsByVolunteerId.get(volunteer.getVolunteerId()) : null;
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

    private static boolean isApproved(Volunteer volunteer) {
        return RegistrationState.of(volunteer) == RegistrationState.APPROVED;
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

    /**
     * Without saved days and times nothing can be assigned, so the link only says View. Before
     * the approval there is only a dash. A click on it explains why.
     */
    private String getTaskAction(Volunteer volunteer) {
        if (!isApproved(volunteer)) {
            return NO_TASK_ACTION;
        }
        return hasAvailability(getSelections(volunteer)) ? ASSIGN_ACTION : VIEW_ACTION;
    }

    private static boolean hasAvailability(SkillsAvailability selections) {
        return !selections.getDays().isEmpty() && !selections.getTimes().isEmpty();
    }

    /** The registration comes first. Only an approved volunteer has a status for tasks. */
    private String getStatusLabel(Volunteer volunteer) {
        if (!isApproved(volunteer)) {
            return RegistrationState.of(volunteer).getLabel();
        }
        VolunteerAssignment shown = getShownAssignment(volunteer);
        if (shown != null) {
            return DisplayText.assignmentStatus(shown.getStatus());
        }
        return hasAvailability(getSelections(volunteer))
                ? AVAILABLE_LABEL : NO_AVAILABILITY_LABEL;
    }

    /**
     * For the search and the Status filter: the label in the table first, then the labels of
     * the other current assignments, which the table has no room for, and the registration.
     * Current means active or completed today, as in the DAO.
     */
    private Set<String> getStatusLabels(Volunteer volunteer) {
        Set<String> labels = new LinkedHashSet<>();
        labels.add(getStatusLabel(volunteer));
        if (isApproved(volunteer)) {
            for (VolunteerAssignment assignment : getAssignments(volunteer)) {
                labels.add(DisplayText.assignmentStatus(assignment.getStatus()));
            }
            labels.add(RegistrationState.APPROVED.getLabel());
        }
        return labels;
    }

    private String getStatusTooltip(Volunteer volunteer) {
        switch (RegistrationState.of(volunteer)) {
            case INCOMPLETE_PROFILE:
                return "Incomplete Profile: " + INCOMPLETE_PROFILE_MESSAGE;
            case PENDING_APPROVAL:
                return "Pending Approval: the contact profile is complete. Select this row, "
                        + "check the details and click Register.";
            default:
                String approvedOn = volunteer.getApprovedAt() == null ? ""
                        : " on " + DisplayText.date(volunteer.getApprovedAt().toLocalDate());
                Set<String> labels = getStatusLabels(volunteer);
                labels.remove(RegistrationState.APPROVED.getLabel());
                return String.join(", ", labels) + ". Registration approved" + approvedOn + ".";
        }
    }

    private String getTaskTooltip(Volunteer volunteer) {
        List<String> lines = new ArrayList<>();
        for (VolunteerAssignment assignment : getAssignments(volunteer)) {
            lines.add(formatAssignment(assignment));
        }
        if (!isApproved(volunteer)) {
            lines.add("No task can be assigned before the registration is approved. Click to "
                    + "see what is missing.");
        } else {
            lines.add(hasAvailability(getSelections(volunteer))
                    ? "Click to see all tasks or assign a new one."
                    : "Click to see all tasks. A task can be assigned after the volunteer has "
                    + "saved days and times.");
        }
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
    private void updateFilterOptions() {
        for (FilterCategory category : filterCategories) {
            category.options.clear();
        }
        for (Skill skill : predefinedSkills) {
            skillFilter.addOption(toKey(skill.getSkillName()), skill.getSkillName());
        }

        Map<String, String> customSkills = new TreeMap<>();
        Map<String, String> locations = new TreeMap<>();
        for (Volunteer volunteer : allVolunteers) {
            for (Skill skill : getSelections(volunteer).getSkills()) {
                customSkills.putIfAbsent(toKey(skill.getSkillName()), skill.getSkillName());
            }
            for (String location : getLocations(volunteer)) {
                locations.putIfAbsent(toKey(location), location);
            }
        }
        for (Map.Entry<String, String> skill : customSkills.entrySet()) {
            skillFilter.addOption(skill.getKey(), skill.getValue());
        }
        for (Map.Entry<String, String> location : locations.entrySet()) {
            locationFilter.addOption(location.getKey(), location.getValue());
        }
        for (AvailabilityOption day : allDays) {
            dayFilter.addOption(toKey(day.getOptionName()), day.getOptionName());
        }
        for (AvailabilityOption time : allTimes) {
            timeFilter.addOption(toKey(time.getOptionName()), time.getOptionName());
        }
        for (String status : Arrays.asList(AVAILABLE_LABEL,
                DisplayText.assignmentStatus(VolunteerAssignmentDao.STATUS_ASSIGNED),
                DisplayText.assignmentStatus(VolunteerAssignmentDao.STATUS_IN_PROGRESS),
                DisplayText.assignmentStatus(VolunteerAssignmentDao.STATUS_COMPLETED),
                NO_AVAILABILITY_LABEL, RegistrationState.APPROVED.getLabel(),
                RegistrationState.PENDING_APPROVAL.getLabel(),
                RegistrationState.INCOMPLETE_PROFILE.getLabel())) {
            statusFilter.addOption(toKey(status), status);
        }
        skillFilter.addOption(NONE_KEY, "No skills saved");
        dayFilter.addOption(NONE_KEY, "No days selected");
        timeFilter.addOption(NONE_KEY, "No times selected");
        locationFilter.addOption(NONE_KEY, "No location saved");
    }

    /** One location, or none for an incomplete profile. */
    private static List<String> getLocations(Volunteer volunteer) {
        return toKey(volunteer.getLocation()).isEmpty()
                ? new ArrayList<String>() : Arrays.asList(volunteer.getLocation());
    }

    /** One match inside a category is enough, but every category in use must match. */
    private boolean matchesFilters(Volunteer volunteer) {
        SkillsAvailability selections = getSelections(volunteer);
        return skillFilter.matches(DisplayText.skillNames(selections.getSkills()))
                && dayFilter.matches(DisplayText.optionNames(selections.getDays()))
                && timeFilter.matches(DisplayText.optionNames(selections.getTimes()))
                && locationFilter.matches(getLocations(volunteer))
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
        btnCloseFilters.setFont(createFont(Font.BOLD, 13));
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
            box.setFont(createFont(Font.PLAIN, 12));
            box.setForeground(TEXT_COLOR);
            box.setIcon(checkBoxIcon);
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
        scrollPane.getVerticalScrollBar().setUnitIncrement(FILTER_ROW_HEIGHT);
        styleScrollPane(scrollPane);
        scrollPane.setPreferredSize(new Dimension(category.width, FILTER_LIST_HEIGHT));

        JLabel title = new JLabel(category.title);
        title.setFont(createFont(Font.BOLD, 13));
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
                text = getStatusTooltip(volunteer);
                break;
            default:
                break;
        }
        return DisplayText.wrapped(text, TOOLTIP_WIDTH);
    }

    /** Highlights the row of the account in the form, also after the rows have changed. */
    private void selectTargetRow() {
        JTable table = volunteerView.getVolunteersTable();
        changingTableSelection = true;
        try {
            table.clearSelection();
            for (int row = 0; target != null && row < table.getRowCount(); row++) {
                Volunteer volunteer = getVolunteerAt(row);
                if (volunteer != null
                        && volunteer.getUserId() == target.volunteer.getUserId()) {
                    table.setRowSelectionInterval(row, row);
                    return;
                }
            }
        } finally {
            changingTableSelection = false;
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

    /** Another row means another person, so nothing of the person before stays in the form. */
    private void showSelectedVolunteer() {
        Volunteer volunteer
                = getVolunteerAt(volunteerView.getVolunteersTable().getSelectedRow());
        if (volunteer == null || registering) {
            return;
        }

        forgetTarget();
        // With these two, Register can look up the account again if this lookup fails.
        nameText.setValue(volunteer.getFullName());
        emailText.setValue(volunteer.getEmail());
        startLookup(volunteer.getUserId(), true);
    }

    // ----- Finding the volunteer account -----

    /**
     * Finds the account behind the typed name and email. It does nothing once an account is
     * chosen: then only Clear form or another table row chooses somebody else. finished is
     * false while the user may still be typing.
     */
    private void lookUpAccount(boolean finished) {
        lookupTimer.stop();
        if (target != null || registering || accessRefused) {
            return;
        }
        if (finished ? isLookupTextValid() : isLookupTextComplete()) {
            clearTableSelection();
            startLookup(NO_USER, finished);
        }
    }

    private boolean isLookupTextValid() {
        String name = nameText.getValue();
        String email = emailText.getValue();
        if (name.isEmpty() && email.isEmpty()) {
            showMessage("Enter the volunteer's full name or registered email.", ERROR_COLOR);
            return false;
        }
        return hasAllowedLength("Full name", name, MAX_NAME_LENGTH)
                && (email.isEmpty() || isEmailValid(email));
    }

    /**
     * An email that is not complete, or a name that is also the beginning of a longer name in
     * the list, can still change with the next letter. Then the automatic lookup waits.
     */
    private boolean isLookupTextComplete() {
        String email = emailText.getValue();
        if (!email.isEmpty()) {
            return EMAIL_PATTERN.matcher(email).matches();
        }
        String name = toKey(nameText.getValue());
        for (Volunteer volunteer : allVolunteers) {
            String otherName = toKey(volunteer.getFullName());
            if (otherName.startsWith(name) && !otherName.equals(name)) {
                return false;
            }
        }
        return !name.isEmpty();
    }

    /** userId is NO_USER when the text in the form must identify the account. */
    private void startLookup(int userId, boolean finished) {
        targetRequest++;
        lookingUp = true;
        if (finished) {
            showMessage("Looking up the account...", INFO_COLOR);
        }
        lastLookupText = getLookupText();
        new LookupTask(targetRequest, userId, nameText.getValue(), emailText.getValue(),
                finished).execute();
    }

    private String getLookupText() {
        return nameText.getValue() + "\n" + emailText.getValue();
    }

    /** Only an account that is a Volunteer at this moment becomes the target of the form. */
    private void showLookupResult(VolunteerDetails details, boolean finished) {
        if (details.accessRefusal != null) {
            refuseAccess(details.accessRefusal);
        } else if (details.volunteer != null) {
            showTarget(details);
        } else if (details.fromList) {
            showVolunteerGone(NO_USER, details.problem);
        } else if (finished || !details.notFound || !isTypingLookupText()) {
            showMessage(details.problem, ERROR_COLOR);
        } else {
            // "Not found" can still mean "not finished yet". Leaving the field asks again.
            lastLookupText = "";
        }
    }

    private boolean isTypingLookupText() {
        return volunteerView.getFullNameField().isFocusOwner()
                || volunteerView.getEmailField().isFocusOwner();
    }

    /** From here on the form belongs to this account, whatever is typed into its fields. */
    private void showTarget(VolunteerDetails details) {
        Volunteer volunteer = details.volunteer;
        target = details;
        nameText.setValue(volunteer.getFullName());
        emailText.setValue(volunteer.getEmail());
        // Text that was typed here stays. Register compares it with the saved details.
        if (phoneText.getValue().isEmpty()) {
            phoneText.setValue(volunteer.getPhone());
        }
        if (locationText.getValue().isEmpty()) {
            locationText.setValue(volunteer.getLocation());
        }
        selectTargetRow();
        updateFormState();

        switch (RegistrationState.of(volunteer)) {
            case INCOMPLETE_PROFILE:
                showMessage(INCOMPLETE_PROFILE_MESSAGE, INFO_COLOR);
                break;
            case PENDING_APPROVAL:
                showMessage("Account found. Check the details, then click Register.",
                        INFO_COLOR);
                break;
            default:
                showMessage("This volunteer is already registered.", INFO_COLOR);
                break;
        }
    }

    /** The list was read again. What the user typed stays, everything else becomes current. */
    private void refreshTarget() {
        if (target == null || registering) {
            return;
        }
        for (Volunteer volunteer : allVolunteers) {
            if (volunteer.getUserId() == target.volunteer.getUserId()) {
                Volunteer before = target.volunteer;
                target.volunteer = volunteer;
                target.selections = getSelections(volunteer);
                refreshField(nameText, before.getFullName(), volunteer.getFullName());
                refreshField(phoneText, before.getPhone(), volunteer.getPhone());
                refreshField(emailText, before.getEmail(), volunteer.getEmail());
                refreshField(locationText, before.getLocation(), volunteer.getLocation());
                return;
            }
        }
        clearForm();
        showMessage(ROLE_CHANGED_MESSAGE, ERROR_COLOR);
    }

    private static void refreshField(FieldPlaceholder text, String before, String now) {
        boolean changedByUser = !text.getValue().equals(toFormText(before));
        if (!changedByUser && !toFormText(before).equals(toFormText(now))) {
            text.setValue(now);
        }
    }

    /** The text that a form field returns for a value from the database. */
    private static String toFormText(String value) {
        return value == null ? "" : value.trim();
    }

    /** Puts the details from the database back into all four fields. */
    private void showSavedDetails() {
        nameText.setValue(target.volunteer.getFullName());
        phoneText.setValue(target.volunteer.getPhone());
        emailText.setValue(target.volunteer.getEmail());
        locationText.setValue(target.volunteer.getLocation());
    }

    /** The user changed the name or the email. A chosen account stays chosen. */
    private void lookupTextEdited() {
        if (target == null) {
            targetRequest++;
            lookingUp = false;
            clearTableSelection();
            showMessage("", INFO_COLOR);
            lookupTimer.restart();
        }
    }

    /** Forgets the chosen account, empties the form and ignores a lookup that still runs. */
    private void forgetTarget() {
        targetRequest++;
        lookupTimer.stop();
        lookingUp = false;
        lastLookupText = "";
        target = null;
        nameText.setValue("");
        phoneText.setValue("");
        emailText.setValue("");
        locationText.setValue("");
        updateFormState();
    }

    private void clearForm() {
        forgetTarget();
        clearTableSelection();
        showMessage("", INFO_COLOR);
    }

    /** This is not a Volunteer account any more. userId is NO_USER for the one in the form. */
    private void showVolunteerGone(int userId, String message) {
        if (userId == NO_USER
                || target != null && target.volunteer.getUserId() == userId) {
            clearForm();
        }
        showMessage(message, ERROR_COLOR);
        loadVolunteerList(null);
    }

    // ----- Registration -----

    /**
     * Sends what is really in the four fields. The DAO compares it with the details that are
     * saved at that moment. Nothing that is typed here ever changes the volunteer's details.
     */
    private void registerVolunteer() {
        if (registering) {
            return;
        }
        if (lookingUp) {
            showMessage("Still looking up the account. Check the name, "
                    + "then click Register again.", INFO_COLOR);
            return;
        }
        if (target == null) {
            // The account is only identified now. Registering it needs another click.
            lookUpAccount(true);
            return;
        }

        Volunteer entered = new Volunteer(target.volunteer.getUserId(), nameText.getValue(),
                phoneText.getValue(), emailText.getValue(), locationText.getValue());
        // An incomplete profile has no details to check. The DAO finds out whether the
        // volunteer has completed it in the meantime.
        if (RegistrationState.of(target.volunteer) != RegistrationState.INCOMPLETE_PROFILE
                && !isFormValid(entered)) {
            return;
        }

        registering = true;
        updateFormState();
        showMessage("Checking the details...", INFO_COLOR);
        new RegisterTask(screenSession, entered).execute();
    }

    private void showRegistrationResult(RegistrationAnswer answer) {
        RegistrationResult result = answer.result;
        boolean approved = result.getOutcome() == RegistrationResult.Outcome.APPROVED;
        if (target == null) {
            // The screen was locked while the details were being checked.
            showMessage(answer.message, answer.color);
            loadVolunteerList(approved ? REGISTERED_TEXT : null);
            return;
        }
        if (result.getSavedVolunteer() != null) {
            target.volunteer = result.getSavedVolunteer();
        }
        updateFormState();

        switch (result.getOutcome()) {
            case APPROVED:
                showSavedDetails();
                showMessage(answer.message, answer.color);
                loadVolunteerList(REGISTERED_TEXT);
                refreshUnreadCount();
                break;
            case DETAILS_MISMATCH:
                showMessage(answer.message, ERROR_COLOR);
                // A dialog waits, so it must not open inside a SwingWorker's done().
                SwingUtilities.invokeLater(() -> showMismatches(result));
                break;
            case PROFILE_INCOMPLETE:
                showMessage(answer.message, ERROR_COLOR);
                SwingUtilities.invokeLater(() -> showWarning(REGISTRATION_FAILED_TITLE,
                        "The volunteer must first save a valid Nepal mobile number and a\n"
                        + "location in Profile & Settings.\n"
                        + explainNextStep(result.getSavedVolunteer())));
                break;
            case ALREADY_APPROVED:
                showMessage(answer.message, INFO_COLOR);
                loadVolunteerList(null);
                break;
            case NOT_A_COORDINATOR:
                showMessage(answer.message, ERROR_COLOR);
                break;
            default:
                showVolunteerGone(NO_USER, answer.message);
                break;
        }
    }

    /** Names every field that differs and offers the details that are saved now. */
    private void showMismatches(RegistrationResult result) {
        int session = screenSession;
        VolunteerDetails checked = target;
        StringBuilder text = new StringBuilder("The entered details do not match the "
                + "volunteer's saved profile.\n\nMismatched fields:\n");
        for (RegistrationResult.Detail detail : result.getMismatches()) {
            text.append("- ").append(getLabel(detail)).append("\n");
        }
        text.append("\nPlease enter the original registered details before approving this "
                + "volunteer.");

        int choice = JOptionPane.showOptionDialog(volunteerView, toDialogText(text.toString()),
                REGISTRATION_FAILED_TITLE, JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE, null,
                new Object[]{RESTORE_DETAILS, KEEP_EDITING}, RESTORE_DETAILS);
        if (choice == 0 && checked != null && checked == target && session == screenSession) {
            showSavedDetails();
            showMessage("These are the saved details. Check them, then click Register.",
                    INFO_COLOR);
        }
    }

    private static String getLabel(RegistrationResult.Detail detail) {
        switch (detail) {
            case FULL_NAME:
                return "Full Name";
            case PHONE_NUMBER:
                return "Phone Number";
            case EMAIL_ADDRESS:
                return "Email Address";
            default:
                return "Location";
        }
    }

    /** Runs in the background. The text says what happened, also after the screen was closed. */
    private RegistrationAnswer describeRegistration(RegistrationResult result,
                                                    NotificationState notification)
            throws SQLException {
        RegistrationAnswer answer = new RegistrationAnswer();
        answer.result = result;
        answer.color = ERROR_COLOR;
        String name = result.getSavedVolunteer() == null ? "The account" : DisplayText.shorten(
                result.getSavedVolunteer().getFullName(), MESSAGE_NAME_LENGTH);

        switch (result.getOutcome()) {
            case APPROVED:
                answer.message = name + " was registered. Tasks can be assigned now.\n"
                        + notification.text;
                answer.color = notification == NotificationState.FAILED
                        ? WARNING_COLOR : SUCCESS_COLOR;
                break;
            case DETAILS_MISMATCH:
                List<String> labels = new ArrayList<>();
                for (RegistrationResult.Detail detail : result.getMismatches()) {
                    labels.add(getLabel(detail));
                }
                answer.message = name + " was not registered. These fields do not match the "
                        + "saved profile: " + String.join(", ", labels) + ".";
                break;
            case PROFILE_INCOMPLETE:
                answer.message = name + " was not registered. " + INCOMPLETE_PROFILE_MESSAGE;
                break;
            case ALREADY_APPROVED:
                answer.message = name + " is already registered. Nothing was changed.";
                break;
            case NOT_A_VOLUNTEER:
                answer.message = "Nobody was registered. " + NOT_A_VOLUNTEER_MESSAGE;
                break;
            case ACCOUNT_NOT_FOUND:
                answer.message = "Nobody was registered. This account no longer exists.";
                break;
            default:
                String refusal = findAccessRefusal();
                answer.accessRefused = refusal != null;
                answer.message = "Nobody was registered. "
                        + (refusal == null ? "Please try again." : refusal);
                break;
        }
        return answer;
    }

    /** The screen was closed while something was being saved. Its result is not lost. */
    private void keepLateResult(String savedText, String message, Color color) {
        lateMessage = lateMessage == null ? message : lateMessage + "\n" + message;
        lateColor = color;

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

    /** Runs in the background. An account without a profile gets a Volunteer without an ID. */
    private Volunteer readVolunteer(UserAccount account) throws SQLException {
        Volunteer volunteer = volunteerDAO.findVolunteerDetailsByUserId(account.getUserId());
        return volunteer != null ? volunteer : new Volunteer(account.getUserId(),
                account.getFullName(), null, account.getEmail(), null);
    }

    /**
     * Runs in the background after something was saved. A notification error must never look
     * like a failed save. It is logged and nothing is repeated.
     */
    private NotificationState notifyVolunteer(int userId, String title, String text) {
        if (screenLinks == null) {
            return NotificationState.NOT_CONNECTED;
        }
        try {
            return screenLinks.notifyVolunteer(userId, title, text)
                    ? NotificationState.SENT : NotificationState.FAILED;
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.WARNING, "Saved, but the notification failed.", e);
            return NotificationState.FAILED;
        }
    }

    // ----- Assigning a task -----

    /** Returns the account of the Task cell at this point, or NO_USER. */
    private int getTaskCellUserId(Point point) {
        JTable table = volunteerView.getVolunteersTable();
        int viewColumn = table.columnAtPoint(point);
        Volunteer volunteer = getVolunteerAt(table.rowAtPoint(point));
        return table.isEnabled() && volunteer != null && isTaskColumn(viewColumn)
                ? volunteer.getUserId() : NO_USER;
    }

    private boolean isTaskColumn(int viewColumn) {
        JTable table = volunteerView.getVolunteersTable();
        return viewColumn >= 0 && viewColumn < table.getColumnCount()
                && table.convertColumnIndexToModel(viewColumn) == TASK_COLUMN;
    }

    /** Returns the account of the Task cell that has the keyboard focus, or NO_USER. */
    private int getFocusedTaskUserId() {
        JTable table = volunteerView.getVolunteersTable();
        Volunteer volunteer = getVolunteerAt(table.getSelectedRow());
        int viewColumn = table.getColumnModel().getSelectionModel().getLeadSelectionIndex();
        return table.isEnabled() && volunteer != null && isTaskColumn(viewColumn)
                ? volunteer.getUserId() : NO_USER;
    }

    /**
     * Reads everything again first, also the registration. Then the dialog opens, or a
     * warning says why this person cannot have a task yet.
     */
    private void openAssignment(int userId) {
        if (accessRefused || registering || assignmentDialog != null) {
            return;
        }
        if (assigning) {
            showMessage("The last assignment is still being saved...", INFO_COLOR);
            return;
        }

        assignmentRequest++;
        new AssignmentDetailsTask(assignmentRequest, userId).execute();
    }

    private void showAssignmentDetails(AssignmentDetails details) {
        if (details.accessRefusal != null) {
            refuseAccess(details.accessRefusal);
        } else if (details.volunteer == null) {
            showVolunteerGone(details.userId, details.refusal);
        } else if (!isApproved(details.volunteer)) {
            SwingUtilities.invokeLater(() -> showNotApproved(details.volunteer));
        } else if (assignmentDialog == null && !registering) {
            assignmentDialog = new AssignmentDialog(details);
            // A modal dialog waits, so it must not open inside a SwingWorker's done().
            SwingUtilities.invokeLater(this::showAssignmentDialog);
        }
    }

    /** For a pending or incomplete account there is no dialog with an Assign button. */
    private void showNotApproved(Volunteer volunteer) {
        closeAssignmentDialog();
        showWarning("Assignment Not Available",
                DisplayText.shorten(volunteer.getFullName(), MESSAGE_NAME_LENGTH)
                + explainNotApproved(volunteer));
        loadVolunteerList(null);
    }

    private static String explainNotApproved(Volunteer volunteer) {
        return RegistrationState.of(volunteer) == RegistrationState.INCOMPLETE_PROFILE
                ? " cannot get a task yet, because the profile is incomplete.\n"
                + "The volunteer must first save a valid Nepal mobile number and a\n"
                + "location in Profile & Settings.\n" + explainNextStep(volunteer)
                : " cannot get a task yet, because the registration is not approved.\n"
                + "Select the volunteer in the list, check the details and click Register.";
    }

    /** An approval that is already saved does not get lost by a wrong phone number. */
    private static String explainNextStep(Volunteer volunteer) {
        return VolunteerDao.REGISTRATION_APPROVED.equals(volunteer.getRegistrationStatus())
                ? "The registration is approved already and stays approved."
                : "Then you can approve the registration.";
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
        new RefreshAssignmentTask(assignmentRequest,
                assignmentDialog.details.volunteer.getUserId()).execute();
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
        } else if (!isApproved(details.volunteer)) {
            SwingUtilities.invokeLater(() -> showNotApproved(details.volunteer));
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
        if (location.codePointCount(0, location.length()) > MAX_TASK_LOCATION_LENGTH) {
            return "Location can have at most " + MAX_TASK_LOCATION_LENGTH + " characters.";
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
            loadVolunteerList(ASSIGNED_TEXT);
        } else if (result.details != null && result.details.accessRefusal != null) {
            refuseAccess(message);
        } else if (result.details != null && result.details.volunteer == null) {
            closeAssignmentDialog();
            showVolunteerGone(result.details.userId, message);
        } else if (result.details != null && !isApproved(result.details.volunteer)) {
            showMessage(message, ERROR_COLOR);
            SwingUtilities.invokeLater(() -> showNotApproved(result.details.volunteer));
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
     * assignments again, so nothing in the dialog comes from the table. Without an approved
     * registration, only the volunteer is filled in.
     */
    private AssignmentDetails readAssignmentDetails(int userId) throws SQLException {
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

        details.volunteer = readVolunteer(account);
        if (isApproved(details.volunteer)) {
            SkillsAvailability selections = skillsDAO.findByUserId(userId);
            details.selections = selections == null ? new SkillsAvailability() : selections;
            details.times = skillsDAO.findAllTimes();
            details.assignments = assignmentDAO.findByVolunteerId(
                    details.volunteer.getVolunteerId());
        }
        return details;
    }

    /** Runs in the background after the DAO refused to save, only to find the reason. */
    private String explainRefusedAssignment(AssignmentDetails details,
                                            VolunteerAssignment assignment)
            throws SQLException {
        if (details.volunteer == null) {
            return details.accessRefusal == null ? details.refusal : details.accessRefusal;
        }
        if (!isApproved(details.volunteer)) {
            return "The registration of this volunteer is not approved.";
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

    // ----- Assignment email -----

    /**
     * Sends the email about one saved assignment. It is always found by its assignment_id, so
     * trying again can never create a second task. introduction says what this is about.
     */
    private void startEmail(int assignmentId, String introduction, EmailReason reason) {
        if (!sendingEmails.add(assignmentId)) {
            return; // It is being sent at this moment.
        }
        if (volunteerView.isVisible()) {
            showEmailMessage(introduction + "\nEmail: sending...", INFO_COLOR, reason);
        }
        new EmailTask(screenSession, assignmentId, introduction, reason).execute();
    }

    /** An answer that was asked for in the dialog is shown there while it is still open. */
    private void showEmailMessage(String message, Color color, EmailReason reason) {
        if (assignmentDialog != null) {
            assignmentDialog.updateControls();
        }
        if (reason == EmailReason.RESEND && assignmentDialog != null) {
            assignmentDialog.showMessage(message, color);
        } else {
            showMessage(message, color);
        }
    }

    /** The button next to the list of tasks in the assignment dialog. */
    private void resendEmail() {
        AssignmentDialog dialog = assignmentDialog;
        VolunteerAssignment assignment = dialog == null ? null : dialog.getSelectedAssignment();
        if (assignment == null || assigning
                || sendingEmails.contains(assignment.getAssignmentId())) {
            return;
        }

        int session = screenSession;
        String task = DisplayText.shorten(assignment.getTaskName(), MESSAGE_NAME_LENGTH)
                + ", " + DisplayText.date(assignment.getTaskDate()) + ", "
                + assignment.getTimeName();
        int choice = JOptionPane.showOptionDialog(dialog.window, toDialogText(
                "Send the email about this task again?\n" + task + "\n\n"
                + "No new task is created. If an earlier email has arrived,\n"
                + "the volunteer gets it twice."),
                "Resend Email", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                new Object[]{"Send Email", "Cancel"}, "Send Email");
        if (choice == 0 && dialog == assignmentDialog && isCurrentScreen(session)) {
            startEmail(assignment.getAssignmentId(), task, EmailReason.RESEND);
        }
    }

    /**
     * False when the screen was closed, opened again or locked since session was remembered.
     * A dialog that waited in the meantime must not start anything then.
     */
    private boolean isCurrentScreen(int session) {
        return session == screenSession && !accessRefused && volunteerView.isVisible();
    }

    /** Runs in the background and always uses the address that is registered now. */
    private EmailAnswer sendAssignmentEmail(int assignmentId, EmailReason reason)
            throws SQLException {
        EmailAnswer answer = new EmailAnswer();
        // For a new task, the DAO has just checked the role in the same transaction. Every
        // click of a person is checked again.
        answer.accessRefusal = reason == EmailReason.NEW_TASK ? null : findAccessRefusal();
        if (answer.accessRefusal != null) {
            return answer;
        }

        VolunteerAssignment assignment = assignmentDAO.findById(assignmentId);
        UserAccount recipient = assignmentDAO.findAssignedVolunteer(assignmentId);
        String obstacle = findEmailObstacle(assignment, recipient, reason);
        if (obstacle != null) {
            answer.text = "not sent, because " + obstacle;
            return answer;
        }

        EmailService.Result result = deliver(AssignmentEmail.create(recipient, assignment));
        answer.sent = result == EmailService.Result.SENT;
        answer.uncertain = result == EmailService.Result.UNCERTAIN;
        answer.text = describeEmail(
                result, DisplayText.shorten(recipient.getEmail(), SHOWN_EMAIL_LENGTH));
        answer.canTryAgain = !answer.sent && result != EmailService.Result.NOT_CONFIGURED;
        return answer;
    }

    /**
     * Runs in the background. Returns why this email makes no sense, or null. The first email
     * belongs to the task that was just saved. It is also sent when the volunteer was faster
     * and has already started or completed the task. Only a cancelled or removed task gets
     * none, because the email would ask for work that nobody wants any more.
     */
    private String findEmailObstacle(VolunteerAssignment assignment, UserAccount recipient,
                                     EmailReason reason) throws SQLException {
        if (assignment == null || recipient == null) {
            return "this task no longer exists.";
        }
        if (hasStatus(assignment, VolunteerAssignmentDao.STATUS_CANCELLED)) {
            return "this task was cancelled.";
        }
        if (reason == EmailReason.NEW_TASK) {
            return null;
        }
        if (reason == EmailReason.RESEND
                && !hasStatus(assignment, VolunteerAssignmentDao.STATUS_ASSIGNED)) {
            return "this task is no longer waiting for its start.";
        }
        return AccessControl.hasRole(recipient, AccessControl.VOLUNTEER_ROLE)
                && isApproved(readVolunteer(recipient))
                ? null : "this volunteer cannot have tasks at the moment.";
    }

    /**
     * Another EmailService can fail in the middle of its work. Nobody knows then how far it
     * came. Its error text is not logged, because it could repeat the login.
     */
    private EmailService.Result deliver(EmailMessage message) {
        try {
            return emailService.send(message);
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "The email service failed: {0}", e.getClass().getName());
            return EmailService.Result.UNCERTAIN;
        }
    }

    /** What can honestly be said after one attempt. */
    private static String describeEmail(EmailService.Result result, String address) {
        switch (result) {
            case SENT:
                return "sent to " + address + ".";
            case NOT_CONFIGURED:
                return "not sent. No sender account is set up here.";
            case LOGIN_REFUSED:
                return "not sent. The mail server refused the login.";
            case REJECTED:
                return "not sent. The mail server refused " + address + " or the email.";
            case UNCERTAIN:
                return "uncertain. The mail server gave no answer.";
            default:
                return "not sent. No secure connection was possible.";
        }
    }

    private void showEmailAnswer(EmailAnswer answer, int assignmentId, String introduction,
                                 EmailReason reason) {
        if (answer.accessRefusal != null) {
            refuseAccess(answer.accessRefusal);
            return;
        }
        showEmailMessage(introduction + "\nEmail: " + answer.text,
                answer.sent ? SUCCESS_COLOR : WARNING_COLOR, reason);
        if (answer.canTryAgain) {
            int session = screenSession;
            // A dialog waits, so it must not open inside a SwingWorker's done().
            SwingUtilities.invokeLater(() -> offerAnotherTry(
                    session, answer, assignmentId, introduction, reason));
        }
    }

    /**
     * The task is saved in any case. Only its email is missing, or perhaps missing. session is
     * the opening of the screen that the answer belongs to.
     */
    private void offerAnotherTry(int session, EmailAnswer answer, int assignmentId,
                                 String introduction, EmailReason reason) {
        if (!isCurrentScreen(session)) {
            return;
        }

        String text = "The task is saved.\nEmail: " + answer.text + "\n\n"
                + (answer.uncertain
                ? "It may have been sent. Ask the volunteer first, because another try\n"
                + "can send it twice."
                : "Try Again sends only the email. No second task is created.")
                + "\nUntil the task is started, you can also do it later: open the\n"
                + "volunteer's tasks, select the task and click Resend Email.";
        Object[] choices = {"Try Again", "Close"};

        int choice = JOptionPane.showOptionDialog(getDialogParent(), toDialogText(text),
                answer.uncertain ? "Email Uncertain" : "Email Not Sent",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null,
                choices, choices[answer.uncertain ? 1 : 0]);
        if (choice == 0 && isCurrentScreen(session)) {
            // This is a decision of a person, so everything is checked again.
            startEmail(assignmentId, introduction,
                    reason == EmailReason.RESEND ? reason : EmailReason.RETRY);
        }
    }

    // ----- Input checks -----

    /** Checks only whether the four fields can be compared. The DAO does the comparison. */
    private boolean isFormValid(Volunteer entered) {
        if (entered.getFullName().isEmpty()) {
            showMessage("Full name is required.", ERROR_COLOR);
            return false;
        }
        return hasAllowedLength("Full name", entered.getFullName(), MAX_NAME_LENGTH)
                && isPhoneValid(entered.getPhone())
                && isEmailValid(entered.getEmail())
                && isLocationValid(entered.getLocation());
    }

    private boolean isPhoneValid(String phone) {
        if (phone.isEmpty()) {
            showMessage("Phone number is required.", ERROR_COLOR);
            return false;
        }
        if (!hasAllowedLength("Phone number", phone, ContactPolicy.MAX_PHONE_LENGTH)) {
            return false;
        }
        if (ContactPolicy.isValidPhone(phone)) {
            return true;
        }
        showMessage("Enter a valid Nepal mobile number, for example 98XXXXXXXX (optional +977 "
                + "or 977 prefix).", ERROR_COLOR);
        return false;
    }

    private boolean isEmailValid(String email) {
        if (email.isEmpty()) {
            showMessage("Enter the volunteer's registered email.", ERROR_COLOR);
            return false;
        }
        if (!hasAllowedLength("Email", email, MAX_EMAIL_LENGTH)) {
            return false;
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            showMessage("Enter a valid email address, for example name@gmail.com.",
                    ERROR_COLOR);
            return false;
        }
        return true;
    }

    private boolean isLocationValid(String location) {
        if (location.isEmpty()) {
            showMessage("Location is required.", ERROR_COLOR);
            return false;
        }
        return hasAllowedLength("Location", location, ContactPolicy.MAX_LOCATION_LENGTH);
    }

    private boolean hasAllowedLength(String label, String text, int maxLength) {
        if (text.codePointCount(0, text.length()) <= maxLength) {
            return true;
        }
        showMessage(label + " can have at most " + maxLength + " characters.", ERROR_COLOR);
        return false;
    }

    // ----- Previews of skills, days and times -----

    private void showSkillsPopup() {
        showPreview(volunteerView.getViewSkillsButton(),
                DisplayText.skillNames(predefinedSkills), getTargetSkills());
    }

    private void showDaysPopup() {
        showPreview(volunteerView.getViewDaysButton(),
                DisplayText.optionNames(allDays), getTargetDays());
    }

    private void showTimesPopup() {
        showPreview(volunteerView.getViewTimesButton(),
                DisplayText.optionNames(allTimes), getTargetTimes());
    }

    /**
     * Shows every option that exists, as on the volunteer's own page. The saved ones are
     * green with a tick. Custom skills of this volunteer come after the standard skills.
     */
    private void showPreview(JButton anchor, List<String> catalog, List<String> saved) {
        if (accessRefused) {
            return;
        }

        Map<String, String> options = new LinkedHashMap<>();
        for (String name : catalog) {
            options.put(toKey(name), name);
        }
        Set<String> savedKeys = new HashSet<>();
        for (String name : saved) {
            options.putIfAbsent(toKey(name), name);
            savedKeys.add(toKey(name));
        }

        JPopupMenu popup = new JPopupMenu();
        popup.setLayout(new BorderLayout());
        stylePopup(popup);
        int width = anchor.getWidth() - 14;
        popup.add(target == null || options.isEmpty()
                ? createPreviewMessage(width) : createPreviewOptions(options, savedKeys, width));
        popup.show(anchor, 0, anchor.getHeight() + 2);
    }

    private JPanel createPreviewMessage(int width) {
        String message = "The options could not be loaded. Click Refresh above the list.";
        if (target == null) {
            message = lookingUp ? "The account is still being looked up. Try again in a moment."
                    : "Select a volunteer from the list, or enter a name or an email first.";
        }
        JLabel label = new JLabel(DisplayText.wrapped(message, 200));
        // Swing knows only whole sizes in HTML text. 12 is a whole number of pixels with every
        // Windows scaling in steps of 25 percent, so its letters are never too far apart.
        label.setFont(createFont(Font.PLAIN, 12));
        label.setForeground(MUTED_COLOR);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        panel.add(label);
        panel.setPreferredSize(new Dimension(width, 64));
        return panel;
    }

    /** Places the options from left to right. A new row starts when one does not fit. */
    private JScrollPane createPreviewOptions(Map<String, String> options,
                                             Set<String> savedKeys, int width) {
        JPanel panel = new JPanel(null);
        panel.setBackground(Color.WHITE);
        int rowWidth = width - SCROLL_BAR_WIDTH;
        int x = 0;
        int y = 0;
        for (Map.Entry<String, String> option : options.entrySet()) {
            JButton button = createPreviewOption(
                    option.getValue(), savedKeys.contains(option.getKey()));
            int buttonWidth = Math.min(button.getPreferredSize().width, rowWidth);
            if (x > 0 && x + buttonWidth > rowWidth) {
                x = 0;
                y += OPTION_ROW_HEIGHT;
            }
            button.setBounds(x, y, buttonWidth, OPTION_HEIGHT);
            panel.add(button);
            x += buttonWidth + OPTION_GAP;
        }
        int height = y + OPTION_HEIGHT;
        panel.setPreferredSize(new Dimension(rowWidth, height));

        JScrollPane scrollPane = new JScrollPane(panel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        styleScrollPane(scrollPane);
        scrollPane.getVerticalScrollBar().setUnitIncrement(OPTION_ROW_HEIGHT);
        scrollPane.setPreferredSize(
                new Dimension(width, Math.min(height, MAX_PREVIEW_HEIGHT)));
        return scrollPane;
    }

    /** It looks like the toggle on the volunteer's page, but a click never changes it. */
    private JButton createPreviewOption(String name, boolean saved) {
        JButton button = new JButton();
        showAsPlainText(button);
        button.setText(name);
        button.setToolTipText(DisplayText.wrapped(name, TOOLTIP_WIDTH));
        button.setSelected(saved);
        button.setFont(createFont(Font.PLAIN, 13));
        changeUI(button, new OptionUI(tickIcon));
        button.setBackground(Color.WHITE);
        button.setForeground(TEXT_COLOR);
        button.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // Measured on the card, because the new button does not know the screen scaling yet.
        int textWidth = volunteerView.getRegisterCardPanel()
                .getFontMetrics(button.getFont()).stringWidth(name);
        button.setPreferredSize(new Dimension(Math.max(
                OPTION_MIN_WIDTH, textWidth + OPTION_PADDING), OPTION_HEIGHT));
        button.addActionListener(new PreviewOptionListener());
        return button;
    }

    /** The preview is open again after the warning, with the same selection as before. */
    private void refuseEditing(JPopupMenu popup) {
        Component anchor = popup.getInvoker();
        VolunteerDetails shown = target;
        popup.setVisible(false);
        showWarning("Editing Not Allowed",
                "Only the volunteer can update their skills and availability.");
        if (shown == target && !accessRefused && anchor.isShowing()) {
            popup.show(anchor, 0, anchor.getHeight() + 2);
        }
    }

    private List<String> getTargetSkills() {
        return target == null ? new ArrayList<String>()
                : DisplayText.skillNames(target.selections.getSkills());
    }

    private List<String> getTargetDays() {
        return target == null ? new ArrayList<String>()
                : DisplayText.optionNames(target.selections.getDays());
    }

    private List<String> getTargetTimes() {
        return target == null ? new ArrayList<String>()
                : DisplayText.optionNames(target.selections.getTimes());
    }

    // ----- Form display -----

    /**
     * The four fields can always be typed into, because the Coordinator checks them. They are
     * locked only while the registration is being saved and after access was refused.
     */
    private void updateFormState() {
        boolean enabled = !registering && !accessRefused;
        boolean registered = target != null && isApproved(target.volunteer);

        for (JTextField field : Arrays.asList(volunteerView.getFullNameField(),
                volunteerView.getPhoneField(), volunteerView.getEmailField(),
                volunteerView.getLocationField())) {
            field.setEnabled(enabled);
            field.setBackground(enabled ? FIELD_COLOR : DISABLED_COLOR);
        }
        volunteerView.getVolunteersTable().setEnabled(enabled);
        btnClearForm.setEnabled(enabled);
        btnRefreshList.setEnabled(!accessRefused && !loadingList);
        volunteerView.getSearchField().setEnabled(!accessRefused);
        volunteerView.getFiltersButton().setEnabled(!accessRefused);
        volunteerView.getViewSkillsButton().setEnabled(!accessRefused);
        volunteerView.getViewDaysButton().setEnabled(!accessRefused);
        volunteerView.getViewTimesButton().setEnabled(!accessRefused);
        for (JLabel icon : Arrays.asList(volunteerView.getSearchIconLabel(),
                volunteerView.getFiltersIconLabel(), volunteerView.getSkillsArrowLabel(),
                volunteerView.getDaysArrowLabel(), volunteerView.getTimesArrowLabel())) {
            icon.setEnabled(!accessRefused);
        }

        volunteerView.getRegisterButton().setEnabled(enabled && !registered);
        volunteerView.getRegisterButton().setText(
                registered ? "Already Registered" : "Register");
        showSelectedAccount();

        updateDetailsButton(volunteerView.getViewSkillsButton(), "View Skills",
                "No skills added yet", getTargetSkills(), summarizeSkills());
        updateDetailsButton(volunteerView.getViewDaysButton(), "View Days",
                "No days chosen yet", getTargetDays(),
                target == null ? "" : DisplayText.daysSummary(target.selections.getDays()));
        updateDetailsButton(volunteerView.getViewTimesButton(), "View Times",
                "No times chosen yet", getTargetTimes(),
                String.join(", ", getTargetTimes()));
    }

    /** Says who is registered by the button above it, whatever is typed into the fields. */
    private void showSelectedAccount() {
        String text = "No account selected";
        if (target != null) {
            text = DisplayText.shorten(target.volunteer.getFullName(), MESSAGE_NAME_LENGTH)
                    + SEPARATOR + "User ID " + target.volunteer.getUserId()
                    + SEPARATOR + RegistrationState.of(target.volunteer).getLabel();
        }
        lblSelectedAccount.setText(text);
        lblSelectedAccount.setToolTipText(target == null ? null : DisplayText.wrapped(
                "Selected account: " + target.volunteer.getFullName()
                + ". Clear the form or select another row to choose somebody else.",
                TOOLTIP_WIDTH));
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
        if (target == null) {
            button.setText(defaultText);
        } else {
            button.setText(values.isEmpty() ? emptyText : summary);
        }
        button.setToolTipText(DisplayText.wrapped(values.isEmpty()
                ? VOLUNTEER_SUPPLIED_MESSAGE : String.join(", ", values), TOOLTIP_WIDTH));
    }

    private void styleSecondaryButton(JButton button) {
        styleButton(button, Color.WHITE, LINE_COLOR, new Insets(8, 16, 8, 16));
        button.setFont(createFont(Font.PLAIN, 13));
        button.setForeground(INFO_COLOR);
    }

    private void showMessage(String message, Color color) {
        volunteerView.setStatusColor(color);
        volunteerView.setStatusMessage(toLabelText(message, MESSAGE_WIDTH));
    }

    /** A label shows a new line only as HTML. Everything else stays plain text. */
    private static String toLabelText(String message, int width) {
        String text = DisplayText.wrapped(message, width);
        return text == null ? null : text.replace("\n", "<br>");
    }

    private void showWarning(String title, String text) {
        JOptionPane.showMessageDialog(getDialogParent(), toDialogText(text), title,
                JOptionPane.WARNING_MESSAGE);
    }

    /** The spaces keep the last letter of a line complete, also with Windows scaling. */
    private static String toDialogText(String text) {
        return text.replace("\n", " \n") + " ";
    }

    private Component getDialogParent() {
        return assignmentDialog == null ? volunteerView : assignmentDialog.window;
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

    /** The Refresh button above the list, and F5. */
    private class RefreshListListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            refreshVolunteerList();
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

    /** For one skill, day or time in a preview. */
    private class PreviewOptionListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            refuseEditing((JPopupMenu) SwingUtilities.getAncestorOfClass(
                    JPopupMenu.class, (Component) event.getSource()));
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

    private class ResendEmailListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            resendEmail();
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
            openScreen(ScreenLinks.Screen.NOTIFICATIONS, null);
        }
    }

    private class DashboardListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.DASHBOARD,
                    volunteerView.getDashboardNavigationButton());
        }
    }

    private class IncidentListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.INCIDENT,
                    volunteerView.getIncidentNavigationButton());
        }
    }

    private class AidRequestListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.AID_REQUEST,
                    volunteerView.getAidRequestNavigationButton());
        }
    }

    private class InventoryListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.INVENTORY,
                    volunteerView.getInventoryNavigationButton());
        }
    }

    private class AllocationListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.ALLOCATION,
                    volunteerView.getAllocationNavigationButton());
        }
    }

    private class SheltersListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.SHELTERS,
                    volunteerView.getSheltersNavigationButton());
        }
    }

    private class DonationsListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.DONATIONS,
                    volunteerView.getDonationsNavigationButton());
        }
    }

    private class ReportsListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.REPORTS,
                    volunteerView.getReportsNavigationButton());
        }
    }

    private class ProfileSettingsListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.PROFILE_SETTINGS,
                    volunteerView.getProfileSettingsNavigationButton());
        }
    }

    private class LogOutListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            openScreen(ScreenLinks.Screen.LOG_OUT,
                    volunteerView.getLogOutNavigationButton());
        }
    }

    /** This screen is already open, so its own item only stays active. */
    private class VolunteersNavigationListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            showActiveEntry();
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

    /** Choosing one of the existing tasks in the assignment dialog. */
    private class TaskSelectionListener implements ListSelectionListener {
        @Override
        public void valueChanged(ListSelectionEvent event) {
            if (!event.getValueIsAdjusting() && assignmentDialog != null) {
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

        private int pressedUserId = NO_USER;

        @Override
        public void mousePressed(MouseEvent event) {
            pressedUserId = SwingUtilities.isLeftMouseButton(event)
                    ? getTaskCellUserId(event.getPoint()) : NO_USER;
        }

        @Override
        public void mouseReleased(MouseEvent event) {
            int userId = pressedUserId;
            pressedUserId = NO_USER;
            if (userId != NO_USER && userId == getTaskCellUserId(event.getPoint())) {
                openAssignment(userId);
            }
        }

        @Override
        public void mouseMoved(MouseEvent event) {
            boolean link = getTaskCellUserId(event.getPoint()) != NO_USER;
            volunteerView.getVolunteersTable().setCursor(Cursor.getPredefinedCursor(
                    link ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        }
    }

    /** Enter or Space on a focused Task cell does the same as a click. */
    private class TaskKeyListener extends KeyAdapter {
        @Override
        public void keyPressed(KeyEvent event) {
            int userId = getFocusedTaskUserId();
            if (userId != NO_USER && (event.getKeyCode() == KeyEvent.VK_ENTER
                    || event.getKeyCode() == KeyEvent.VK_SPACE)) {
                event.consume();
                openAssignment(userId);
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

    /** Pressing Enter in the name or the email field. */
    private class LookupEnterListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            lookUpAccount(true);
        }
    }

    /** A short pause while a name or an email is typed. */
    private class LookupTimerListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            if (!getLookupText().equals(lastLookupText)) {
                lookUpAccount(false);
            }
        }
    }

    /** Leaving the name or the email field looks up a text that was not looked up yet. */
    private class LookupFocusListener extends FocusAdapter {
        @Override
        public void focusLost(FocusEvent event) {
            if (!event.isTemporary() && volunteerView.isVisible()
                    && !(nameText.getValue() + emailText.getValue()).isEmpty()
                    && !getLookupText().equals(lastLookupText)
                    && event.getOppositeComponent() != btnClearForm) {
                lookUpAccount(true);
            }
        }
    }

    /** For the name or the email field. */
    private class LookupTextListener implements DocumentListener {

        private final FieldPlaceholder text;

        LookupTextListener(FieldPlaceholder text) {
            this.text = text;
        }

        @Override
        public void insertUpdate(DocumentEvent event) {
            textChanged();
        }

        @Override
        public void removeUpdate(DocumentEvent event) {
            textChanged();
        }

        @Override
        public void changedUpdate(DocumentEvent event) {
            textChanged();
        }

        private void textChanged() {
            if (!text.isUpdating()) {
                lookupTextEdited();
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
        private final boolean requestedByUser;

        LoadListTask(int request, String savedText, boolean requestedByUser) {
            this.request = request;
            this.savedText = savedText;
            this.requestedByUser = requestedByUser;
        }

        @Override
        protected VolunteerListData doInBackground() throws SQLException {
            VolunteerListData data = new VolunteerListData();
            data.accessRefusal = findAccessRefusal();
            if (data.accessRefusal != null) {
                return data;
            }

            data.volunteers = volunteerDAO.findAllVolunteerAccounts(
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
            loadingList = false;
            btnRefreshList.setEnabled(true);

            try {
                VolunteerListData data = get();
                if (data.accessRefusal == null) {
                    if (requestedByUser) {
                        showMessage("The volunteer list is up to date.", SUCCESS_COLOR);
                    }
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
     * Identifies one account: by ID for a table row, otherwise by the typed name or email. The
     * signed-in user must still be a Coordinator. It only reads and never approves anything.
     */
    private class LookupTask extends SwingWorker<VolunteerDetails, Void> {

        private final int request;
        private final int userId;
        private final String name;
        private final String email;
        private final boolean finished;

        LookupTask(int request, int userId, String name, String email, boolean finished) {
            this.request = request;
            this.userId = userId;
            this.name = name;
            this.email = email;
            this.finished = finished;
        }

        @Override
        protected VolunteerDetails doInBackground() throws SQLException {
            VolunteerDetails details = new VolunteerDetails();
            details.accessRefusal = findAccessRefusal();
            if (details.accessRefusal != null) {
                return details;
            }

            details.fromList = userId != NO_USER;
            UserAccount account = details.fromList ? findSelectedAccount(details)
                    : email.isEmpty() ? findAccountByName(details) : findAccountByEmail(details);
            if (account != null) {
                details.volunteer = readVolunteer(account);
                SkillsAvailability selections = skillsDAO.findByUserId(account.getUserId());
                details.selections
                        = selections == null ? new SkillsAvailability() : selections;
            }
            return details;
        }

        private UserAccount findSelectedAccount(VolunteerDetails details)
                throws SQLException {
            UserAccount account = volunteerDAO.findAccountById(userId);
            if (AccessControl.hasRole(account, AccessControl.VOLUNTEER_ROLE)) {
                return account;
            }
            details.problem = account == null
                    ? "This account no longer exists." : ROLE_CHANGED_MESSAGE;
            return null;
        }

        /** Two people with the same name are never decided here. */
        private UserAccount findAccountByName(VolunteerDetails details) throws SQLException {
            List<UserAccount> accounts = volunteerDAO.findAccountsByFullName(
                    name, AccessControl.VOLUNTEER_ROLE);
            if (accounts.size() == 1) {
                return accounts.get(0);
            }
            details.notFound = accounts.isEmpty();
            details.problem = accounts.isEmpty()
                    ? "No Volunteer account has this full name. Check the spelling or enter "
                    + "the registered email."
                    : accounts.size() + " Volunteer accounts have this name. Please enter the "
                    + "registered email address to identify the correct volunteer.";
            return null;
        }

        /** A name that is typed beside the email must belong to the same account. */
        private UserAccount findAccountByEmail(VolunteerDetails details) throws SQLException {
            UserAccount account = volunteerDAO.findAccountByEmail(email);
            if (account == null) {
                details.notFound = true;
                details.problem = "No account uses this email. The person must first sign up "
                        + "as a Volunteer.";
                return null;
            }
            if (!AccessControl.hasRole(account, AccessControl.VOLUNTEER_ROLE)) {
                details.problem = NOT_A_VOLUNTEER_MESSAGE;
                return null;
            }
            if (name.isEmpty()) {
                return account;
            }
            for (UserAccount sameName : volunteerDAO.findAccountsByFullName(
                    name, AccessControl.VOLUNTEER_ROLE)) {
                if (sameName.getUserId() == account.getUserId()) {
                    return account;
                }
            }
            details.problem = "The full name and the email do not belong to the same "
                    + "Volunteer account.";
            return null;
        }

        @Override
        protected void done() {
            if (request != targetRequest) {
                return;
            }
            lookingUp = false;

            try {
                showLookupResult(get(), finished);
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not look up the account.", e);
                lastLookupText = "";
                showMessage("Could not look up the account. " + DATABASE_ERROR_MESSAGE,
                        ERROR_COLOR);
            }
        }
    }

    /** One transaction of the DAO decides and saves. Then the volunteer is notified. */
    private class RegisterTask extends SwingWorker<RegistrationAnswer, Void> {

        private final int session;
        private final Volunteer entered;

        RegisterTask(int session, Volunteer entered) {
            this.session = session;
            this.entered = entered;
        }

        @Override
        protected RegistrationAnswer doInBackground() throws SQLException {
            RegistrationResult result = volunteerDAO.approveVolunteer(
                    coordinatorUserId, AccessControl.COORDINATOR_ROLE,
                    entered, AccessControl.VOLUNTEER_ROLE);

            NotificationState notification = null;
            if (result.getOutcome() == RegistrationResult.Outcome.APPROVED) {
                notification = notifyVolunteer(entered.getUserId(), "Registration approved",
                        "A Coordinator approved your volunteer registration. You can now "
                        + "receive tasks.");
            }
            return describeRegistration(result, notification);
        }

        @Override
        protected void done() {
            registering = false;
            RegistrationAnswer answer = null;
            try {
                answer = get();
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not approve the registration.", e);
            }

            if (session != screenSession) {
                boolean approved = answer != null && answer.result.getOutcome()
                        == RegistrationResult.Outcome.APPROVED;
                keepLateResult(approved ? REGISTERED_TEXT : null,
                        answer == null ? REGISTRATION_ERROR_MESSAGE : answer.message,
                        answer == null ? ERROR_COLOR : answer.color);
            } else if (answer == null) {
                updateFormState();
                showMessage(REGISTRATION_ERROR_MESSAGE, ERROR_COLOR);
            } else if (answer.accessRefused) {
                refuseAccess(answer.message);
            } else {
                showRegistrationResult(answer);
            }
        }
    }

    /** Reads what the assignment dialog shows. */
    private class AssignmentDetailsTask extends SwingWorker<AssignmentDetails, Void> {

        private final int request;
        private final int userId;

        AssignmentDetailsTask(int request, int userId) {
            this.request = request;
            this.userId = userId;
        }

        @Override
        protected AssignmentDetails doInBackground() throws SQLException {
            return readAssignmentDetails(userId);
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

        RefreshAssignmentTask(int request, int userId) {
            this.request = request;
            this.userId = userId;
        }

        @Override
        protected AssignmentDetails doInBackground() throws SQLException {
            return readAssignmentDetails(userId);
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

    /**
     * Saves the task and then the in-app notification. The email follows in its own task,
     * because a mail server can be slow and its result changes nothing that is saved.
     */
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

            if (result.assigned) {
                result.notification = notifyVolunteer(
                        volunteer.getUserId(), "New task assigned", createNotificationText());
            } else {
                result.details = readAssignmentDetails(volunteer.getUserId());
                result.refusal = explainRefusedAssignment(result.details, assignment);
            }
            return result;
        }

        private String createNotificationText() {
            return DisplayText.shorten(assignment.getTaskName(), NOTIFIED_TASK_LENGTH)
                    + " on " + DisplayText.date(assignment.getTaskDate()) + ", "
                    + assignment.getTimeName() + ", at " + DisplayText.shorten(
                            assignment.getLocation(), NOTIFIED_LOCATION_LENGTH) + ".";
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
                        + assignment.getTimeName() + ".\n" + result.notification.text
                        : "The task was not assigned. " + result.refusal;
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not assign the task.", e);
                message = "The task could not be assigned. " + DATABASE_ERROR_MESSAGE;
            }

            if (result.assigned) {
                // Before anything else, because a closed window waits for the email.
                startEmail(assignment.getAssignmentId(), message, EmailReason.NEW_TASK);
            }
            if (session == screenSession) {
                showAssignmentResult(result, message);
            } else if (!result.assigned) {
                keepLateResult(null, message, ERROR_COLOR);
            } else if (volunteerView.isVisible()) {
                updateFormState();
                loadVolunteerList(ASSIGNED_TEXT);
            }
        }
    }

    /** Sends the email about a saved assignment. It creates and changes no assignment. */
    private class EmailTask extends SwingWorker<EmailAnswer, Void> {

        private final int session;
        private final int assignmentId;
        private final String introduction;
        private final EmailReason reason;

        EmailTask(int session, int assignmentId, String introduction, EmailReason reason) {
            this.session = session;
            this.assignmentId = assignmentId;
            this.introduction = introduction;
            this.reason = reason;
        }

        @Override
        protected EmailAnswer doInBackground() throws SQLException {
            return sendAssignmentEmail(assignmentId, reason);
        }

        @Override
        protected void done() {
            sendingEmails.remove(assignmentId);
            EmailAnswer answer;
            try {
                answer = get();
            } catch (InterruptedException | ExecutionException e) {
                LOGGER.log(Level.SEVERE, "Could not send the assignment email.", e);
                answer = new EmailAnswer();
                answer.text = "not sent, because of an unexpected error.";
                answer.canTryAgain = true;
            }

            // The task of a closed window can have started this email, so the session alone
            // does not say that somebody sees the answer.
            if (session == screenSession && volunteerView.isVisible()) {
                showEmailAnswer(answer, assignmentId, introduction, reason);
            } else if (answer.accessRefusal == null) {
                keepLateResult(null, introduction + "\nEmail: " + answer.text,
                        answer.sent ? SUCCESS_COLOR : WARNING_COLOR);
            } else {
                disposeIfIdle();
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

        /** Smooth letters can be a little wider than the ones that Swing measures. */
        @Override
        public Dimension getPreferredSize(JComponent component) {
            Dimension size = super.getPreferredSize(component);
            size.width += 4;
            return size;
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
                // A white button without a line, such as "Clear form", only gets grey text.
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
                // The usual line would be hard to see on a dark green button such as Register.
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

    /** A skill, day or time in the look of the volunteer's own page. */
    private static class OptionUI extends RoundedButtonUI {

        private final Icon tick;

        OptionUI(Icon tick) {
            super(LINE_COLOR, OPTION_ARC);
            this.tick = tick;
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
            return button.isSelected() ? tick : null;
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
                // While somebody is typing here, the caret must stay behind the text.
                field.setCaretPosition(field.isFocusOwner() ? text.length() : 0);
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

    /**
     * The space around the text of a table cell and its part of the thin line below the row.
     * As in the design, the line ends before the edges of the card and the last row has none.
     */
    private static class CellBorder extends AbstractBorder {

        private static final long serialVersionUID = 1L;

        private int left;
        private int lineStart;
        private int lineEnd;
        private boolean lineVisible;
        private boolean focused;

        /** One renderer draws all cells, so this is called again before each cell. */
        void prepare(JTable table, int row, int column, boolean cellFocused) {
            left = table.convertColumnIndexToModel(column) == NAME_COLUMN ? 23 : 8;
            lineStart = column == 0 ? ROW_LINE_INSET : 0;
            lineEnd = column == table.getColumnCount() - 1 ? ROW_LINE_INSET : 0;
            lineVisible = row < table.getRowCount() - 1;
            focused = cellFocused;
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(0, left, 1, 4);
            return insets;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y,
                                int width, int height) {
            if (lineVisible) {
                HiDPIUtils.paintAtScale1x((Graphics2D) graphics, x, y, width, height,
                        (g, pixelX, pixelY, pixelWidth, pixelHeight, scale) -> {
                    int start = (int) Math.round(lineStart * scale);
                    int end = (int) Math.round(lineEnd * scale);
                    int thickness = getLineThickness(scale);
                    g.setColor(CARD_LINE_COLOR);
                    g.fillRect(pixelX + start, pixelY + pixelHeight - thickness,
                            pixelWidth - start - end, thickness);
                });
            }
            if (focused) {
                paintShape(graphics, new Rectangle(x + 1, y + 4, width - 4, height - 9),
                        CONTROL_ARC, null, GREEN_LINE);
            }
        }
    }

    /** Shows database text as it is and gives each cell a tooltip with the full value. */
    private class PlainTextCellRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        private final CellBorder cellBorder = new CellBorder();

        PlainTextCellRenderer() {
            setUI(new FittedLabelUI());
            showAsPlainText(this);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            boolean firstColumn = table.convertColumnIndexToModel(column) == NAME_COLUMN;
            setBackground(selected ? SELECTED_ROW_COLOR : Color.WHITE);
            setForeground(firstColumn || selected ? TEXT_COLOR : CELL_TEXT_COLOR);
            cellBorder.prepare(table, row, column, false);
            setBorder(cellBorder);
            setToolTipText(getCellTooltip(row, column));
            return this;
        }

        CellBorder getCellBorder() {
            return cellBorder;
        }
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        HeaderRenderer() {
            setUI(new FittedLabelUI());
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setFont(table.getTableHeader().getFont());
            setBackground(HEADER_COLOR);
            setForeground(MUTED_COLOR);
            setBorder(BorderFactory.createEmptyBorder(0,
                    table.convertColumnIndexToModel(column) == NAME_COLUMN ? 23 : 8, 0, 6));
            return this;
        }
    }

    /**
     * Draws the status as a small rounded pill that is only as wide as its text. The two long
     * registration labels have two lines, so that the other columns keep their width.
     */
    private class StatusCellRenderer extends PlainTextCellRenderer {

        private static final long serialVersionUID = 1L;

        private final Font pillFont = createFont(Font.BOLD, 11);
        private boolean rowSelected;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            rowSelected = selected;
            return super.getTableCellRendererComponent(
                    table, value, selected, focused, row, column);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            graphics.setColor(getBackground());
            graphics.fillRect(0, 0, getWidth(), getHeight());

            Graphics2D g = createSmoothGraphics(graphics);
            g.setFont(pillFont);
            Color[] colors = getPillColors(getText());
            String[] lines = isRegistrationLabel(getText())
                    ? getText().split(" ") : new String[]{getText()};
            int textWidth = 0;
            for (String line : lines) {
                textWidth = Math.max(textWidth, g.getFontMetrics().stringWidth(line));
            }
            int height = PILL_HEIGHT + (lines.length - 1) * PILL_LINE_HEIGHT;
            int top = (getHeight() - height) / 2;
            Rectangle pill = new Rectangle(
                    getInsets().left, top, textWidth + 2 * PILL_PADDING, height);
            paintShape(g, pill, PILL_HEIGHT, colors[0], rowSelected ? colors[2] : null);
            g.setColor(colors[1]);
            float baseline = top + getCenteredBaseline(g, "H", PILL_HEIGHT);
            for (int i = 0; i < lines.length; i++) {
                int space = textWidth - g.getFontMetrics().stringWidth(lines[i]);
                g.drawString(lines[i], pill.x + PILL_PADDING + space / 2f,
                        baseline + i * PILL_LINE_HEIGHT);
            }
            g.dispose();
        }
    }

    private static boolean isRegistrationLabel(String status) {
        return status.equals(RegistrationState.PENDING_APPROVAL.getLabel())
                || status.equals(RegistrationState.INCOMPLETE_PROFILE.getLabel());
    }

    private static Color[] getPillColors(String status) {
        if (status.equals(DisplayText.assignmentStatus(
                VolunteerAssignmentDao.STATUS_ASSIGNED))) {
            return BLUE_PILL;
        }
        if (status.equals(RegistrationState.PENDING_APPROVAL.getLabel())
                || status.equals(DisplayText.assignmentStatus(
                        VolunteerAssignmentDao.STATUS_IN_PROGRESS))) {
            return YELLOW_PILL;
        }
        if (status.equals(AVAILABLE_LABEL) || status.equals(DisplayText.assignmentStatus(
                VolunteerAssignmentDao.STATUS_COMPLETED))) {
            return GREEN_PILL;
        }
        return GREY_PILL;
    }

    /** A check box in the colors of the design, with the tick of the design in white. */
    private static class CheckBoxIcon implements Icon {

        private static final int SIZE = 16;

        private final Icon tick;

        CheckBoxIcon(Icon tick) {
            this.tick = tick;
        }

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
            Color fill = box.isSelected() ? PRIMARY_COLOR
                    : box.getModel().isRollover() ? HOVER_COLOR : Color.WHITE;
            Color line = box.isSelected() || box.isFocusOwner()
                    ? PRIMARY_COLOR : mix(LINE_COLOR, MUTED_COLOR, 0.4);
            paintShape(graphics, new Rectangle(x, y, SIZE, SIZE), 6, fill, line);
            if (box.isSelected()) {
                tick.paintIcon(component, graphics, x + (SIZE - tick.getIconWidth()) / 2,
                        y + (SIZE - tick.getIconHeight()) / 2);
            }
        }
    }

    /** A flat combo box with a simple arrow. The list uses the colors of the design. */
    private static class RoundedComboUI extends BasicComboBoxUI {

        private final BoxIcon arrowIcon;

        RoundedComboUI(BoxIcon arrowIcon) {
            this.arrowIcon = arrowIcon;
        }

        @Override
        protected JButton createArrowButton() {
            JButton arrow = new JButton();
            arrow.setUI(new BasicButtonUI());
            arrow.setIcon(arrowIcon);
            arrow.setDisabledIcon(arrowIcon.inColor(DISABLED_ICON_COLOR));
            arrow.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
            arrow.setContentAreaFilled(false);
            arrow.setOpaque(false);
            arrow.setFocusable(false);
            return arrow;
        }

        @Override
        public void paint(Graphics graphics, JComponent component) {
            paintShape(graphics, new Rectangle(component.getSize()), CONTROL_ARC,
                    component.isEnabled() ? component.getBackground() : DISABLED_COLOR, null);

            Object value = comboBox.getSelectedItem();
            Rectangle area = rectangleForCurrentValue();
            Graphics2D g = createSmoothGraphics(graphics);
            g.setFont(component.getFont());
            g.setColor(component.isEnabled() ? component.getForeground() : DISABLED_TEXT_COLOR);
            g.drawString(fitText(g.getFontMetrics(),
                    value == null ? "" : value.toString(), area.width),
                    area.x, getCenteredBaseline(g, "H", component.getHeight()));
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
            lblTask.setUI(new FittedLabelUI());
            showAsPlainText(lblTask);
            lblAction.setFont(createFont(Font.BOLD, 13));
            cell.setBorder(BorderFactory.createCompoundBorder(
                    getCellBorder(), BorderFactory.createEmptyBorder(9, 0, 9, 0)));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            Volunteer volunteer = getVolunteerAt(row);
            if (volunteer == null) {
                return this;
            }

            getCellBorder().prepare(table, row, column, focused);
            cell.removeAll();
            if (getShownAssignment(volunteer) != null) {
                lblTask.setFont(table.getFont());
                lblTask.setForeground(getForeground());
                lblTask.setText(String.valueOf(value));
                cell.add(lblTask);
            }
            // Only Assign leads to something that can be saved.
            lblAction.setForeground(getTaskAction(volunteer).equals(ASSIGN_ACTION)
                    ? SUCCESS_COLOR : MUTED_COLOR);
            lblAction.setText(getTaskAction(volunteer));
            cell.add(lblAction);
            cell.setBackground(getBackground());
            cell.setToolTipText(getToolTipText());
            return cell;
        }
    }

    /** Its rows are never wider than the list, so a long text ends in "...". */
    private static class TaskList extends JList<String> {

        private static final long serialVersionUID = 1L;

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }
    }

    private static class TaskRowRenderer extends DefaultListCellRenderer {

        private static final long serialVersionUID = 1L;

        TaskRowRenderer() {
            setUI(new FittedLabelUI());
            showAsPlainText(this);
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean selected, boolean focused) {
            super.getListCellRendererComponent(list, value, index, selected, false);
            setForeground(selected ? PRIMARY_COLOR : TEXT_COLOR);
            setBackground(selected ? LIGHT_GREEN : Color.WHITE);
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
            setUI(new FittedLabelUI());
            showAsPlainText(this);
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean selected, boolean focused) {
            super.getListCellRendererComponent(list, value, index, selected, focused);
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
        private final TaskList assignmentList = new TaskList();
        private final JComboBox<String> cmbTask = new JComboBox<>(TASK_TYPES);
        private final JTextField txtOtherTask = new JTextField();
        private final JTextField txtLocation = new JTextField();
        private final JTextField txtDate = new JTextField(10);
        private final JLabel lblWeekday = new JLabel();
        private final JComboBox<String> cmbTime = new JComboBox<>();
        /** Without a number of rows, so that the empty field never shows a scroll bar. */
        private final JTextArea txtDescription = new JTextArea();
        private final JScrollPane descriptionPane
                = createRoundedPane(txtDescription, FIELD_COLOR, 12);
        private final JLabel lblMessage = new JLabel();
        private final JButton btnResendEmail = new JButton("Resend Email");
        private final JButton btnRefresh = new JButton("Refresh");
        private final JButton btnAssign = new JButton("Assign");
        private final JButton btnCancel = new JButton("Cancel");
        /** The option behind each row of cmbTime after the first row, in the same order. */
        private final List<AvailabilityOption> timeOptions = new ArrayList<>();
        /** The assignment behind each row of assignmentList, in the same order. */
        private final List<VolunteerAssignment> listedAssignments = new ArrayList<>();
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
            assignmentList.setCellRenderer(new TaskRowRenderer());
            assignmentList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            assignmentList.setFont(createFont(Font.PLAIN, 13));
            styleField(txtOtherTask, new Insets(4, 12, 4, 12));
            styleField(txtLocation, new Insets(4, 12, 4, 12));
            styleField(txtDate, new Insets(4, 12, 4, 12));
            for (JTextField field : Arrays.asList(txtOtherTask, txtLocation, txtDate)) {
                field.setFont(createFont(Font.PLAIN, 13));
                field.setForeground(TEXT_COLOR);
                field.addFocusListener(new RepaintListener());
            }
            styleComboBox(cmbTask);
            styleComboBox(cmbTime);
            stylePrimaryButton(btnAssign);
            btnAssign.setFont(createFont(Font.BOLD, 13));
            styleSecondaryButton(btnRefresh);
            styleSecondaryButton(btnCancel);
            styleSecondaryButton(btnResendEmail);
            btnResendEmail.setFont(createFont(Font.PLAIN, 12));
            btnResendEmail.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
            lblWeekday.setFont(createFont(Font.PLAIN, 13));
            lblMessage.setFont(createFont(Font.PLAIN, 12));
            assignmentList.setFixedCellHeight(FILTER_ROW_HEIGHT);
            txtOtherTask.setToolTipText("The task name, used only when Other is chosen");
            txtDate.setToolTipText("Year-month-day, for example " + LocalDate.now());
            lblMessage.setVerticalAlignment(SwingConstants.TOP);
            lblMessage.setPreferredSize(new Dimension(500, 50));
        }

        /** The Tab key moves to the next field, as it does in the other fields. */
        private void prepareTextArea(JTextArea area) {
            // Nimbus would paint its own box behind the text.
            changeUI(area, new BasicTextAreaUI());
            area.setFont(createFont(Font.PLAIN, 13));
            area.setForeground(TEXT_COLOR);
            area.setDisabledTextColor(DISABLED_TEXT_COLOR);
            area.setBorder(BorderFactory.createEmptyBorder());
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, null);
            area.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, null);
        }

        private void styleComboBox(JComboBox<String> box) {
            box.setUI(new RoundedComboUI(arrowIcon));
            box.setFont(createFont(Font.PLAIN, 13));
            box.setForeground(TEXT_COLOR);
            box.setBackground(FIELD_COLOR);
            box.setOpaque(false);
            box.setBorder(new RoundedBorder(
                    false, LINE_COLOR, CONTROL_ARC, new Insets(4, 12, 4, 2)));
            box.setRenderer(new ComboRowRenderer());
            box.setMaximumRowCount(TASK_TYPES.length);
            box.addFocusListener(new RepaintListener());
            if (box.getAccessibleContext().getAccessibleChild(0) instanceof JPopupMenu) {
                JPopupMenu list = (JPopupMenu) box.getAccessibleContext().getAccessibleChild(0);
                list.setBackground(Color.WHITE);
                list.setBorder(new RoundedBorder(true, LINE_COLOR, 0, new Insets(1, 1, 1, 1)));
            }
        }

        /** The pane paints the background. The text area or the list in it is transparent. */
        private JScrollPane createRoundedPane(JComponent content, Color background, int left) {
            content.setOpaque(false);
            JScrollPane pane = new JScrollPane(content);
            styleScrollPane(pane);
            pane.getViewport().setOpaque(false);
            pane.setBackground(background);
            pane.setBorder(new RoundedBorder(
                    true, LINE_COLOR, CONTROL_ARC, new Insets(6, left, 6, 4)));
            return pane;
        }

        private JLabel createLabel(String text) {
            JLabel label = new JLabel(text);
            styleLabel(label);
            return label;
        }

        private void styleLabel(JLabel label) {
            label.setFont(createFont(Font.BOLD, 12));
            label.setForeground(INFO_COLOR);
            label.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 8));
        }

        private JPanel createContent() {
            JLabel title = new JLabel("Assign a task");
            title.setFont(createFont(Font.BOLD, 18));
            title.setForeground(SUCCESS_COLOR);
            JScrollPane volunteerPane = createRoundedPane(txtVolunteer, READ_ONLY_COLOR, 12);
            // Six and three whole lines, with every Windows scaling.
            volunteerPane.setPreferredSize(new Dimension(380, 128));
            // The rows of the list bring their own space on the left.
            JScrollPane assignmentsPane = createRoundedPane(assignmentList, Color.WHITE, 1);
            assignmentsPane.setPreferredSize(new Dimension(380, 80));
            descriptionPane.setPreferredSize(new Dimension(380, 70));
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
            addResendButton(content, 2);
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

        /** Below the label of the task list, because it belongs to the selected task. */
        private void addResendButton(JPanel content, int row) {
            GridBagConstraints position = new GridBagConstraints();
            position.gridx = 0;
            position.gridy = row;
            position.anchor = GridBagConstraints.SOUTHWEST;
            position.insets = new Insets(0, 0, 4, 10);
            content.add(btnResendEmail, position);
        }

        private void connectListeners() {
            assignmentList.addListSelectionListener(new TaskSelectionListener());
            btnResendEmail.addActionListener(new ResendEmailListener());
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

            showAssignments();
            showWeekday();
            updateControls();
            return timeChange;
        }

        /** Active tasks first, then the finished ones with the latest at the top. */
        private void showAssignments() {
            VolunteerAssignment chosen = getSelectedAssignment();
            List<String> rows = new ArrayList<>();
            int activeTasks = 0;
            listedAssignments.clear();
            for (VolunteerAssignment assignment : details.assignments) {
                rows.add(activeTasks, formatAssignment(assignment));
                listedAssignments.add(activeTasks, assignment);
                activeTasks += isActive(assignment) ? 1 : 0;
            }
            lblAssignments.setText("Tasks (" + activeTasks + " active)");
            assignmentList.setListData(rows.isEmpty()
                    ? new String[]{"No tasks yet."} : rows.toArray(new String[0]));
            for (int i = 0; chosen != null && i < listedAssignments.size(); i++) {
                if (listedAssignments.get(i).getAssignmentId() == chosen.getAssignmentId()) {
                    assignmentList.setSelectedIndex(i);
                }
            }
        }

        /** Returns the selected task of the list, or null. */
        private VolunteerAssignment getSelectedAssignment() {
            int index = assignmentList.getSelectedIndex();
            return index >= 0 && index < listedAssignments.size()
                    ? listedAssignments.get(index) : null;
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
            descriptionPane.setBackground(enabled ? FIELD_COLOR : DISABLED_COLOR);
            btnAssign.setEnabled(enabled && !refreshingAssignment);
            btnRefresh.setEnabled(!assigning && !refreshingAssignment);
            btnCancel.setEnabled(!assigning);
            updateResendButton();
        }

        /** The email announces a new task, so it makes sense only before the task starts. */
        private void updateResendButton() {
            VolunteerAssignment chosen = getSelectedAssignment();
            boolean waiting = chosen != null
                    && hasStatus(chosen, VolunteerAssignmentDao.STATUS_ASSIGNED);
            btnResendEmail.setEnabled(waiting && !assigning
                    && !sendingEmails.contains(chosen.getAssignmentId()));
            btnResendEmail.setToolTipText(waiting
                    ? "Sends the email about the selected task again"
                    : "Select a task with the status Assigned in the list first");
        }

        private void showMessage(String message, Color color) {
            lblMessage.setForeground(color);
            lblMessage.setText(toLabelText(message, DIALOG_MESSAGE_WIDTH));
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
        /** Why no account was identified, or null. Then volunteer is null too. */
        private String problem;
        /** True when nobody has this name or email. It may just not be typed completely. */
        private boolean notFound;
        /** The account and its profile. Without a profile the volunteerId is 0. */
        private Volunteer volunteer;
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

    /** What the user is told after one registration attempt. */
    private static class RegistrationAnswer {
        private RegistrationResult result;
        private String message;
        private Color color;
        /** True when the signed-in user, not the volunteer, was the reason. */
        private boolean accessRefused;
    }

    private static class AssignmentDetails {
        private int userId;
        /** Why the signed-in user may not read this, or null. */
        private String accessRefusal;
        /** Why this is not a Volunteer account, or null. Then volunteer is null too. */
        private String refusal;
        private Volunteer volunteer;
        /** These three are only read for an approved volunteer. */
        private SkillsAvailability selections;
        private List<AvailabilityOption> times;
        private List<VolunteerAssignment> assignments;
    }

    private static class AssignmentResult {
        private boolean assigned;
        /** Null when nothing was assigned. */
        private NotificationState notification;
        private String refusal;
        /** Fresh data that was read because the DAO refused to save, or null. */
        private AssignmentDetails details;
    }

    private static class EmailAnswer {
        /** Why the signed-in user may not send it, or null. */
        private String accessRefusal;
        private String text;
        private boolean sent;
        private boolean uncertain;
        private boolean canTryAgain;
    }

    /** Why an email about a saved assignment is sent. It decides what is checked before. */
    private enum EmailReason {
        /** Automatically, directly after the task was saved. */
        NEW_TASK,
        /** The Coordinator clicked Try Again after the first email. */
        RETRY,
        /** The Coordinator clicked Resend Email in the assignment dialog. */
        RESEND
    }

    /** What is really known about an in-app notification. */
    private enum NotificationState {

        SENT("In-app notification: sent."),
        FAILED("In-app notification: not sent."),
        NOT_CONNECTED("In-app notification: not connected yet.");

        private final String text;

        NotificationState(String text) {
            this.text = text;
        }
    }
}
