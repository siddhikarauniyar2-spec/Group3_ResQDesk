package controller;

import dao.NotificationDao;
import dao.SkillsAvailabilityDao;
import dao.VolunteerAssignmentDao;
import dao.VolunteerDao;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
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
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import model.Notification;
import model.SkillsAvailability;
import model.UserAccount;
import model.VolunteerAssignment;
import org.netbeans.lib.awtextra.AbsoluteConstraints;
import view.VolunteerHome;

/** Shows the signed-in volunteer's own skills, tasks and alerts. */
public class VolunteerHomeController {

    private static final Logger LOGGER
            = Logger.getLogger(VolunteerHomeController.class.getName());
    private static final String SEARCH_HINT = "Search...";
    private static final String NOT_REGISTERED
            = "A coordinator must register you as a volunteer before you can get tasks.";

    private final int userId;
    private final VolunteerHome view;
    private final VolunteerDao volunteerDao;
    private final SkillsAvailabilityDao skillsDao;
    private final VolunteerAssignmentDao assignmentDao;
    private final NotificationDao notificationDao;
    private final ScreenLinks links;

    private final JLabel badge = new JLabel();
    private final JPanel taskRows = createRows();
    private final JPanel alertRows = createRows();
    private HomeData data;
    private boolean allTasks;
    private boolean working;
    private String statusFilter;
    private int request;

    public VolunteerHomeController(int userId, VolunteerHome view, VolunteerDao volunteerDao,
                                   SkillsAvailabilityDao skillsDao,
                                   VolunteerAssignmentDao assignmentDao,
                                   NotificationDao notificationDao, ScreenLinks links) {
        this.userId = userId;
        this.view = view;
        this.volunteerDao = volunteerDao;
        this.skillsDao = skillsDao;
        this.assignmentDao = assignmentDao;
        this.notificationDao = notificationDao;
        this.links = links;
        styleView();
        addListeners();
    }

    /** Shows the window and loads the newest data. */
    public void open() {
        if (!view.isVisible()) {
            view.setLocationRelativeTo(null);
            view.setVisible(true);
            view.getRootPane().setFocusable(true);
            view.getRootPane().requestFocusInWindow();
        }
        load();
    }

    /** Closes the window. An answer that is still on its way is ignored. */
    public void close() {
        request++;
        view.dispose();
    }

    private void addListeners() {
        view.addHomeListener(e -> {
            keepHomeSelected();
            load();
        });
        view.addSkillsListener(e -> openScreen(ScreenLinks.Screen.SKILLS_AVAILABILITY));
        view.addUpdateSkillsListener(e -> openScreen(ScreenLinks.Screen.SKILLS_AVAILABILITY));
        view.addNotificationsListener(e -> openScreen(ScreenLinks.Screen.NOTIFICATIONS));
        view.addBellListener(e -> openScreen(ScreenLinks.Screen.NOTIFICATIONS));
        view.addProfileListener(e -> openScreen(ScreenLinks.Screen.PROFILE_SETTINGS));
        view.addLogOutListener(e -> openScreen(ScreenLinks.Screen.LOG_OUT));
        view.addFiltersListener(e -> showFilters());
        view.addViewAllListener(e -> {
            allTasks = !allTasks;
            showTasks();
        });

        view.getSearchField().getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                showTasks();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                showTasks();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                showTasks();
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

    private void openScreen(ScreenLinks.Screen screen) {
        keepHomeSelected();
        links.openScreen(screen, userId, this::load);
    }

    private void keepHomeSelected() {
        view.getHomeButton().setSelected(true);
        view.getSkillsButton().setSelected(false);
        view.getNotificationsButton().setSelected(false);
        view.getProfileButton().setSelected(false);
        view.getLogOutButton().setSelected(false);
    }

    // ----- Loading -----

    private void load() {
        int thisRequest = ++request;

        new SwingWorker<HomeData, Void>() {
            @Override
            protected HomeData doInBackground() throws SQLException {
                return readData();
            }

            @Override
            protected void done() {
                if (thisRequest != request) {
                    return;
                }
                try {
                    data = get();
                    showData();
                } catch (InterruptedException | ExecutionException e) {
                    LOGGER.log(Level.SEVERE, "Could not load Volunteer Home.", e);
                    view.getSkillsTextLabel().setForeground(ScreenStyle.RED);
                    view.getSkillsTextLabel().setText("Your data could not be loaded. "
                            + "Check that MySQL is running, then click Home.");
                }
            }
        }.execute();
    }

    private HomeData readData() throws SQLException {
        HomeData result = new HomeData();
        String role = AccessControl.VOLUNTEER_ROLE;

        result.account = volunteerDao.findAccountById(userId);
        if (!AccessControl.hasRole(result.account, role)) {
            return result;
        }
        result.notifications = notificationDao.getNotificationsByUserId(userId);
        result.unread = notificationDao.getUnreadCount(userId);
        result.skills = skillsDao.findByUserId(userId);
        result.today = assignmentDao.findByUserIdAndDate(userId, role, LocalDate.now());
        result.all = assignmentDao.findByUserId(userId, role);
        result.active = assignmentDao.countActiveByUserId(userId, role);
        result.completed = assignmentDao.countCompletedByUserId(userId, role);
        return result;
    }

    private void showData() {
        if (!AccessControl.hasRole(data.account, AccessControl.VOLUNTEER_ROLE)) {
            view.getSkillsTextLabel().setForeground(ScreenStyle.RED);
            view.getSkillsTextLabel().setText(AccessControl.explainRefusal(
                    data.account, AccessControl.VOLUNTEER_ROLE));
            data = null;
            showTasks();
            alertRows.removeAll();
            refresh(alertRows);
            return;
        }

        view.getAvatarLabel().setText(DisplayText.initials(data.account.getFullName()));
        view.getUserNameLabel().setText(data.account.getFullName());
        view.getUserNameLabel().setToolTipText(
                DisplayText.wrapped(data.account.getFullName(), 220));
        view.getActiveTasksValueLabel().setText(String.valueOf(data.active));
        view.getCompletedTasksValueLabel().setText(String.valueOf(data.completed));

        showSkills();
        showUnread();
        showTasks();
        showAlerts();
    }

    private void showSkills() {
        JLabel text = view.getSkillsTextLabel();
        JLabel availability = view.getAvailabilityValueLabel();
        text.setForeground(ScreenStyle.GREY);
        text.setToolTipText(null);

        if (data.skills == null) {
            text.setText(NOT_REGISTERED);
            setAvailability(availability, "Not set");
            return;
        }

        List<String> names = DisplayText.skillNames(data.skills.getSkills());
        text.setText(names.isEmpty()
                ? "You have not added any skills yet." : String.join(", ", names));
        if (!names.isEmpty()) {
            text.setToolTipText(DisplayText.wrapped(String.join(", ", names), 400));
        }
        String days = DisplayText.daysSummary(data.skills.getDays());
        setAvailability(availability, days.isBlank() ? "Not set" : days);
    }

    private void setAvailability(JLabel label, String text) {
        label.setFont(new Font("Segoe UI", Font.BOLD, text.length() > 14 ? 16 : 24));
        label.setText(text);
        label.setToolTipText(text);
    }

    private void showUnread() {
        badge.setText(data.unread > 99 ? "99+" : String.valueOf(data.unread));
        badge.setVisible(data.unread > 0);
        view.getBellButton().setToolTipText("Notifications: " + data.unread + " unread");
    }

    // ----- Tasks -----

    private void showTasks() {
        view.getTasksTitleLabel().setText(allTasks ? "All Tasks" : "Today's Tasks");
        view.getViewAllButton().setText(allTasks ? "Show today" : "View all");
        taskRows.removeAll();

        if (data != null) {
            List<VolunteerAssignment> tasks = allTasks ? data.all : data.today;
            int shown = 0;
            for (VolunteerAssignment task : tasks) {
                if (matches(task)) {
                    taskRows.add(createTaskRow(task));
                    shown++;
                }
            }
            if (shown == 0) {
                String none = allTasks ? "You have no tasks yet." : "You have no tasks today.";
                taskRows.add(createMessage(tasks.isEmpty() ? none : "No matching tasks."));
            }
        }
        refresh(taskRows);
    }

    private boolean matches(VolunteerAssignment task) {
        if (statusFilter != null && !statusFilter.equals(task.getStatus())) {
            return false;
        }
        String search = view.getSearchField().getText().trim().toLowerCase(Locale.ROOT);
        if (search.isEmpty() || SEARCH_HINT.toLowerCase(Locale.ROOT).equals(search)) {
            return true;
        }
        String text = task.getTaskName() + " " + task.getLocation() + " " + task.getTimeName()
                + " " + DisplayText.assignmentStatus(task.getStatus());
        return text.toLowerCase(Locale.ROOT).contains(search);
    }

    private JPanel createTaskRow(VolunteerAssignment task) {
        JPanel row = createRow(566);
        JLabel icon = createIcon("/images/Aid Requests.png", ScreenStyle.LIGHT_GREEN);
        String details = task.getLocation() + "  ·  " + task.getTimeName();
        if (allTasks) {
            details = DisplayText.date(task.getTaskDate()) + "  ·  " + details;
        }

        add(row, icon, 10, 13, 36, 36);
        JLabel name = ScreenStyle.label(
                task.getTaskName(), Font.BOLD, 13, ScreenStyle.TEXT);
        if (task.getDescription() != null && !task.getDescription().isBlank()) {
            name.setToolTipText(DisplayText.wrapped(
                    task.getTaskName() + ": " + task.getDescription(), 300));
        }
        add(row, name, 58, 11, 280, 20);
        JLabel place = ScreenStyle.label(DisplayText.shorten(details, 46),
                Font.PLAIN, 12, ScreenStyle.GREY);
        place.setToolTipText(DisplayText.wrapped(details, 300));
        add(row, place, 58, 32, 284, 18);
        add(row, createStatus(task.getStatus()), 350, 19, 88, 24);

        String action = actionFor(task);
        if (action != null) {
            JButton button = new JButton(action);
            button.setFont(new Font("Segoe UI", Font.BOLD, 12));
            ScreenStyle.button(button, Color.WHITE, ScreenStyle.GREEN,
                    ScreenStyle.GREEN_LINE, new Insets(0, 4, 0, 4));
            button.setEnabled(!working);
            button.addActionListener(e -> changeStatus(task));
            add(row, button, 450, 16, 98, 30);
        }
        return row;
    }

    private String actionFor(VolunteerAssignment task) {
        if (VolunteerAssignmentDao.STATUS_ASSIGNED.equals(task.getStatus())) {
            return "Start";
        }
        return VolunteerAssignmentDao.STATUS_IN_PROGRESS.equals(task.getStatus())
                ? "Complete" : null;
    }

    private JLabel createStatus(String status) {
        Color back = new Color(0xE5E7EB);
        Color text = ScreenStyle.GREY;
        if (VolunteerAssignmentDao.STATUS_ASSIGNED.equals(status)) {
            back = new Color(0xDBE7FB);
            text = new Color(0x2554A0);
        } else if (VolunteerAssignmentDao.STATUS_IN_PROGRESS.equals(status)) {
            back = new Color(0xFCEFC7);
            text = new Color(0x8A5A00);
        } else if (VolunteerAssignmentDao.STATUS_COMPLETED.equals(status)) {
            back = ScreenStyle.LIGHT_GREEN;
            text = ScreenStyle.GREEN;
        }
        JLabel label = ScreenStyle.label(
                DisplayText.assignmentStatus(status), Font.BOLD, 11, text);
        ScreenStyle.pill(label, back, text);
        return label;
    }

    /** Assigned becomes On-site, and On-site becomes Completed. */
    private void changeStatus(VolunteerAssignment task) {
        boolean start = VolunteerAssignmentDao.STATUS_ASSIGNED.equals(task.getStatus());
        if (working) {
            return;
        }
        if (!start && JOptionPane.showConfirmDialog(view, "Mark this task as completed?",
                "Complete task", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        working = true;
        showTasks();
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws SQLException {
                String role = AccessControl.VOLUNTEER_ROLE;
                int id = task.getAssignmentId();
                return start ? assignmentDao.startAssignment(userId, role, id)
                        : assignmentDao.completeAssignment(userId, role, id);
            }

            @Override
            protected void done() {
                working = false;
                if (!view.isDisplayable()) {
                    return;
                }
                showTasks();
                load();
                try {
                    if (!get()) {
                        JOptionPane.showMessageDialog(view,
                                "This task was already changed. The list is updated now.");
                    }
                } catch (InterruptedException | ExecutionException e) {
                    LOGGER.log(Level.SEVERE, "Could not change the task.", e);
                    JOptionPane.showMessageDialog(view,
                            "The task could not be saved. Please try again.",
                            "ResQDesk", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void showFilters() {
        JPopupMenu menu = new JPopupMenu();
        ButtonGroup group = new ButtonGroup();
        addFilter(menu, group, "All", null);
        addFilter(menu, group, "Assigned", VolunteerAssignmentDao.STATUS_ASSIGNED);
        addFilter(menu, group, "On-site", VolunteerAssignmentDao.STATUS_IN_PROGRESS);
        addFilter(menu, group, "Completed", VolunteerAssignmentDao.STATUS_COMPLETED);
        menu.show(view.getFiltersButton(), 0, view.getFiltersButton().getHeight() + 2);
    }

    private void addFilter(JPopupMenu menu, ButtonGroup group, String text, String status) {
        JRadioButtonMenuItem item = new JRadioButtonMenuItem(
                text, status == null ? statusFilter == null : status.equals(statusFilter));
        item.addActionListener(e -> {
            statusFilter = status;
            showTasks();
        });
        group.add(item);
        menu.add(item);
    }

    // ----- Alerts -----

    private void showAlerts() {
        alertRows.removeAll();
        int count = Math.min(10, data.notifications.size());
        for (Notification alert : data.notifications.subList(0, count)) {
            JPanel row = createRow(338);
            add(row, createIcon("/images/notifications.png", alert.isRead()
                    ? new Color(0xEEF1EE) : ScreenStyle.LIGHT_GREEN), 10, 13, 36, 36);
            JLabel title = ScreenStyle.label(alert.getTitle(),
                    alert.isRead() ? Font.PLAIN : Font.BOLD, 13, ScreenStyle.TEXT);
            if (alert.getMessage() != null && !alert.getMessage().isBlank()) {
                title.setToolTipText(DisplayText.wrapped(
                        alert.getTitle() + ": " + alert.getMessage(), 300));
            }
            add(row, title, 58, 11, 272, 20);
            add(row, ScreenStyle.label(ScreenStyle.timeAgo(alert.getCreatedAt()),
                    Font.PLAIN, 12, ScreenStyle.GREY), 58, 32, 272, 18);
            alertRows.add(row);
        }
        if (count == 0) {
            alertRows.add(createMessage("You have no alerts."));
        }
        refresh(alertRows);
    }

    // ----- Look of the screen -----

    private void styleView() {
        for (JPanel card : new JPanel[]{view.getSkillsPanel(), view.getActiveTasksPanel(),
            view.getCompletedTasksPanel(), view.getAvailabilityPanel(),
            view.getTasksPanel(), view.getAlertsPanel()}) {
            ScreenStyle.card(card);
        }

        ScreenStyle.menuButton(view.getHomeButton(), true);
        ScreenStyle.menuButton(view.getSkillsButton(), false);
        ScreenStyle.menuButton(view.getNotificationsButton(), false);
        ScreenStyle.menuButton(view.getProfileButton(), false);
        ScreenStyle.menuButton(view.getLogOutButton(), false);
        view.getHomeIconLabel().setIcon(ScreenStyle.colorIcon(
                view.getHomeIconLabel().getIcon(), Color.WHITE));
        view.getSkillsIconLabel().setIcon(ScreenStyle.colorIcon(
                view.getSkillsIconLabel().getIcon(), ScreenStyle.MENU_TEXT));
        ScreenStyle.pill(view.getActiveTasksIconLabel(),
                new Color(0xDBE7FB), ScreenStyle.TEXT);
        ScreenStyle.pill(view.getCompletedTasksIconLabel(),
                ScreenStyle.LIGHT_GREEN, ScreenStyle.TEXT);
        ScreenStyle.pill(view.getAvailabilityIconLabel(),
                new Color(0xFCEFC7), ScreenStyle.TEXT);
        keepHomeSelected();

        ScreenStyle.field(view.getSearchField());
        ScreenStyle.button(view.getFiltersButton(), Color.WHITE,
                ScreenStyle.MENU_TEXT, ScreenStyle.LINE, new Insets(0, 8, 0, 8));
        ScreenStyle.button(view.getUpdateSkillsButton(), ScreenStyle.GREEN,
                Color.WHITE, null, new Insets(0, 8, 0, 8));
        ScreenStyle.button(view.getViewAllButton(), Color.WHITE,
                ScreenStyle.GREEN, null, new Insets(0, 4, 0, 4));
        ScreenStyle.pill(view.getAvatarLabel(), ScreenStyle.LIGHT_GREEN,
                ScreenStyle.GREEN);

        badge.setFont(new Font("Segoe UI", Font.BOLD, 10));
        ScreenStyle.pill(badge, new Color(0xEA2E2E), Color.WHITE);
        badge.setVisible(false);
        view.getBellButton().getParent().add(badge, new AbsoluteConstraints(855, 9, 24, 18), 0);

        ScreenStyle.plainText(view.getUserNameLabel());
        ScreenStyle.plainText(view.getSkillsTextLabel());
        clearSamples();
        addScroll(view.getTaskListPanel(), taskRows, 586);
        addScroll(view.getAlertListPanel(), alertRows, 358);
    }

    /** The sample text of the design is never shown to a user. */
    private void clearSamples() {
        view.getAvatarLabel().setText("");
        view.getUserNameLabel().setText("");
        view.getSkillsTextLabel().setText("Loading...");
        view.getActiveTasksValueLabel().setText("-");
        view.getCompletedTasksValueLabel().setText("-");
        view.getAvailabilityValueLabel().setText("-");
    }

    private void addScroll(JPanel panel, JPanel rows, int width) {
        JPanel top = new JPanel(new java.awt.BorderLayout());
        top.setBackground(Color.WHITE);
        top.add(rows, java.awt.BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(top,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        ScreenStyle.scrollBar(scroll.getVerticalScrollBar());
        panel.add(scroll, new AbsoluteConstraints(0, 0, width, 272));
    }

    private static JPanel createRows() {
        JPanel rows = new JPanel();
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        rows.setBackground(Color.WHITE);
        return rows;
    }

    private JPanel createRow(int width) {
        JPanel row = new JPanel(null);
        row.setBackground(Color.WHITE);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ScreenStyle.CARD_LINE));
        Dimension size = new Dimension(width, 63);
        row.setPreferredSize(size);
        row.setMinimumSize(size);
        row.setMaximumSize(size);
        return row;
    }

    private JLabel createMessage(String text) {
        JLabel label = ScreenStyle.label(text, Font.PLAIN, 13, ScreenStyle.GREY);
        label.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));
        return label;
    }

    private JLabel createIcon(String path, Color back) {
        JLabel icon = new JLabel(new ImageIcon(getClass().getResource(path)));
        ScreenStyle.pill(icon, back, ScreenStyle.GREEN);
        return icon;
    }

    private void add(JPanel row, Component component, int x, int y, int width, int height) {
        component.setBounds(x, y, width, height);
        row.add(component);
    }

    private void refresh(JPanel rows) {
        rows.add(Box.createVerticalStrut(1));
        rows.revalidate();
        rows.repaint();
    }

    /** Everything Home shows, read in the background. */
    private static class HomeData {

        private UserAccount account;
        private SkillsAvailability skills;
        private List<VolunteerAssignment> today = new ArrayList<>();
        private List<VolunteerAssignment> all = new ArrayList<>();
        private List<Notification> notifications = new ArrayList<>();
        private int active;
        private int completed;
        private int unread;
    }
}
