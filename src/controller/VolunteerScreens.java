package controller;

import dao.NotificationDao;
import dao.NotificationDaoImpl;
import dao.SkillsAvailabilityDao;
import dao.SkillsAvailabilityDaoImpl;
import dao.VolunteerAssignmentDaoImpl;
import dao.VolunteerDao;
import dao.VolunteerDaoImpl;
import dao.VolunteerNotificationSource;
import database.MySqlConnection;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import view.SkillsNAvaibality;
import view.VolunteerHome;
import view.VolunteerNotifications;

/** Opens the volunteer screens and moves between them. The citizen screens are separate. */
public class VolunteerScreens implements ScreenLinks {

    private final int userId;
    private final Runnable afterLogout;
    private final VolunteerDao volunteerDao = new VolunteerDaoImpl();
    private final SkillsAvailabilityDao skillsDao = new SkillsAvailabilityDaoImpl();
    private final NotificationDao notificationDao
            = new NotificationDaoImpl(new MySqlConnection());
    private final VolunteerHome homeView = new VolunteerHome();
    private final VolunteerHomeController home;
    private SkillsNAvaibality skillsView;
    private SkillsAvailabilityController skills;
    private VolunteerNotifications notificationsView;
    private NotificationPageController notifications;

    /** userId is users.id of the volunteer who signed in. */
    public VolunteerScreens(int userId, Runnable afterLogout) {
        this.userId = userId;
        this.afterLogout = afterLogout;
        this.home = new VolunteerHomeController(userId, homeView, volunteerDao, skillsDao,
                new VolunteerAssignmentDaoImpl(), notificationDao, this);
    }

    /** Shows Volunteer Home with the newest data. */
    public void openHome() {
        home.open();
        closeSkills();
        closeNotifications();
    }

    @Override
    public boolean openScreen(Screen screen, int accountId, Runnable onReturn) {
        if (accountId != userId) {
            return false;
        }
        switch (screen) {
            case HOME:
                if (canLeaveSkills()) {
                    openHome();
                }
                return true;
            case SKILLS_AVAILABILITY:
                openSkills();
                return true;
            case LOG_OUT:
                logout();
                return true;
            case NOTIFICATIONS:
                if (canLeaveSkills()) {
                    openNotifications();
                }
                return true;
            case PROFILE_SETTINGS:
                showNotReady("Profile & Settings");
                return false;
            default:
                return false;
        }
    }

    @Override
    public int getUnreadCount(int accountId) throws SQLException {
        if (accountId != userId) {
            throw new SQLException("Only the signed-in account can be read.");
        }
        return notificationDao.getUnreadCount(userId);
    }

    /** Only a coordinator can send this, so the volunteer screens never do. */
    @Override
    public boolean notifyVolunteer(int accountId, String title, String message) {
        return false;
    }

    private void openSkills() {
        if (skills != null) {
            skills.open();
            return;
        }

        SkillsNAvaibality view = new SkillsNAvaibality();
        skillsView = view;
        skills = new SkillsAvailabilityController(
                userId, view, volunteerDao, skillsDao, this);
        view.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                homeView.setVisible(false);
                closeNotifications();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                openHome();
            }
        });
        skills.open();
    }

    private void openNotifications() {
        closeNotifications();
        notificationsView = new VolunteerNotifications();
        notifications = new NotificationPageController(notificationsView,
                homeView.getUserNameLabel().getText(),
                new VolunteerNotificationSource(notificationDao, userId));

        notificationsView.addHomeListener(e -> openHome());
        notificationsView.addSkillsListener(e -> openSkills());
        notificationsView.addProfileListener(e -> showNotReady("Profile & Settings"));
        notificationsView.addLogOutListener(e -> logout());

        notifications.open();
        closeSkills();
        homeView.setVisible(false);
    }

    private void closeNotifications() {
        if (notifications != null) {
            notifications.close();
            notifications = null;
            notificationsView = null;
        }
    }

    private boolean canLeaveSkills() {
        return skills == null || !skills.hasUnsavedChanges()
                || JOptionPane.showConfirmDialog(skillsView,
                        "Your changes are not saved. Leave this page?",
                        "Skills & Availability",
                        JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void closeSkills() {
        if (skills != null) {
            skills.close();
            skills = null;
            skillsView = null;
        }
    }

    private void logout() {
        String question = skills != null && skills.hasUnsavedChanges()
                ? "Your changes are not saved. Do you want to log out?"
                : "Do you want to log out?";
        int choice = JOptionPane.showConfirmDialog(
                currentView(), question, "Log Out", JOptionPane.YES_NO_OPTION);

        if (choice == JOptionPane.YES_OPTION) {
            closeSkills();
            closeNotifications();
            home.close();
            afterLogout.run();
        }
    }

    // These screens are still on the team's other branches.
    private void showNotReady(String page) {
        JOptionPane.showMessageDialog(currentView(),
                page + " will open here after the team's screens are merged.");
    }

    private JFrame currentView() {
        if (skillsView != null && skillsView.isVisible()) {
            return skillsView;
        }
        return notificationsView != null ? notificationsView : homeView;
    }
}
