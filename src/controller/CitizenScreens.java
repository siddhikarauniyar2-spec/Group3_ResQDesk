package controller;

import dao.CitizenHomeDao;
import dao.CitizenNotificationSource;
import java.sql.SQLException;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import model.Citizen;
import model.CitizenAidRequest;
import view.CitizenNotifications;
import view.HomeCitizen;
import view.MyRequest;
import view.RequestAid;

/** Opens the citizen screens and moves between them. */
public class CitizenScreens implements CitizenNavigation {

    private final CitizenHomeDao dao;
    private final HomeCitizen homeView;
    private final HomeCitizenController home;
    private final Runnable afterLogout;
    private RequestAid requestAidView;
    private MyRequest myRequestView;
    private CitizenNotifications notificationsView;
    private NotificationPageController notifications;

    /** Sign In will give the citizen ID. Null opens the demo citizen. */
    public CitizenScreens(CitizenHomeDao dao, Integer citizenId) {
        this(dao, citizenId, () -> { });
    }

    public CitizenScreens(CitizenHomeDao dao, Integer citizenId, Runnable afterLogout) {
        this.dao = dao;
        this.afterLogout = afterLogout;
        this.homeView = new HomeCitizen();
        this.home = new HomeCitizenController(homeView, dao, citizenId, this);
    }

    /** Shows Citizen Home with the newest data. */
    public void openHome() {
        closeOtherScreens();
        home.open();
    }

    @Override
    public void open(Destination destination, Citizen citizen) {
        switch (destination) {
            case REQUEST_AID:
                openRequestAid(citizen);
                break;
            case MY_REQUESTS:
                openMyRequests(citizen);
                break;
            case LOGOUT:
                logout();
                break;
            default:
                showNotReady(destination.label());
        }
    }

    private void openRequestAid(Citizen citizen) {
        closeOtherScreens();

        requestAidView = new RequestAid();
        new RequestAidController(requestAidView, citizen, dao, this::openHome);

        requestAidView.addHomeListener(e -> openHome());
        requestAidView.addMyRequestListener(
                e -> open(Destination.MY_REQUESTS, citizen));
        requestAidView.addProfileListener(
                e -> open(Destination.PROFILE_SETTINGS, citizen));
        requestAidView.addNotificationListener(
                e -> openNotifications(citizen));
        requestAidView.addLogoutListener(e -> logout());

        requestAidView.setVisible(true);
        homeView.setVisible(false);
    }

    private void openMyRequests(Citizen citizen) {
        List<CitizenAidRequest> requests;

        try {
            requests = dao.findRequests(citizen.citizenId());
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(currentView(),
                    "Could not load your requests. Please check that MySQL is running.");
            return;
        }

        closeOtherScreens();
        myRequestView = new MyRequest();
        new MyRequestController(myRequestView, citizen, requests,
                this::logout, page -> openFromMenu(page, citizen)).init();
        myRequestView.setLocationRelativeTo(null);
        myRequestView.setVisible(true);
        homeView.setVisible(false);
    }

    @Override
    public boolean openNotifications(Citizen citizen) {
        closeOtherScreens();
        notificationsView = new CitizenNotifications();
        notifications = new NotificationPageController(notificationsView,
                citizen.fullName(), new CitizenNotificationSource(dao, citizen));

        notificationsView.addHomeListener(e -> openHome());
        notificationsView.addRequestAidListener(e -> openRequestAid(citizen));
        notificationsView.addMyRequestsListener(e -> openMyRequests(citizen));
        notificationsView.addProfileListener(
                e -> open(Destination.PROFILE_SETTINGS, citizen));
        notificationsView.addLogOutListener(e -> logout());

        notifications.open();
        homeView.setVisible(false);
        return true;
    }

    private void openFromMenu(String page, Citizen citizen) {
        switch (page) {
            case "Home":
                openHome();
                break;
            case "Request Aid":
                openRequestAid(citizen);
                break;
            case "Notifications":
                openNotifications(citizen);
                break;
            default:
                showNotReady(page);
        }
    }

    private void closeOtherScreens() {
        if (requestAidView != null) {
            requestAidView.dispose();
            requestAidView = null;
        }
        if (myRequestView != null) {
            myRequestView.dispose();
            myRequestView = null;
        }
        if (notifications != null) {
            notifications.close();
            notifications = null;
            notificationsView = null;
        }
    }

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(
                currentView(),
                "Do you want to log out?",
                "Log Out",
                JOptionPane.YES_NO_OPTION);

        if (choice == JOptionPane.YES_OPTION) {
            closeOtherScreens();
            homeView.dispose();
            afterLogout.run();
        }
    }

    // These screens are still on the team's other branches.
    private void showNotReady(String page) {
        JOptionPane.showMessageDialog(
                currentView(),
                page + " will open here after the team's screens are merged.");
    }

    private JFrame currentView() {
        if (requestAidView != null) {
            return requestAidView;
        }
        if (notificationsView != null) {
            return notificationsView;
        }
        return myRequestView == null ? homeView : myRequestView;
    }
}
