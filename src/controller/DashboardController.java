package controller;

import dao.DashboardDao;
import dao.DashboardDaoImpl;
import dao.NotificationDao;
import dao.NotificationDaoImpl;
import database.DatabaseConnection;
import database.MySqlConnection;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import model.DashboardSummary;
import model.ShelterOccupancy;
import model.UrgentRequest;
import view.Dashbord_Resq;
import view.Notifications;

/**
 * Fills the dashboard from the database and handles its buttons.
 *
 * @author Nirjala
 */
public class DashboardController {

    private static final String SEARCH_TEXT = "Search...";

    private final Dashbord_Resq view;
    private final int userId;
    private final DashboardDao dashboardDao;
    private final NotificationDao notificationDao;

    private List<UrgentRequest> requests = new ArrayList<>();
    private List<ShelterOccupancy> shelters = new ArrayList<>();
    private String keyword = "";
    private String shelterStatus = "All";
    private Notifications notifications;

    public DashboardController(Dashbord_Resq view, int userId) {
        this.view = view;
        this.userId = userId;

        DatabaseConnection database = new MySqlConnection();
        this.dashboardDao = new DashboardDaoImpl(database);
        this.notificationDao = new NotificationDaoImpl(database);

        view.addBellListener(new BellListener());
        view.addDashboardListener(new RefreshListener());
        view.addLogoutListener(new LogoutListener());
        view.addFiltersListener(new FiltersListener());
        view.addSearchListener(new SearchListener());
        view.addSearchFocusListener(new SearchFocusListener());
        view.addPageListener(new PageListener());
        view.getViewAllRequestsLabel().addMouseListener(new ViewAllListener("Aid Requests"));
        view.getViewAllSheltersLabel().addMouseListener(new ViewAllListener("Shelters"));
    }

    public void open() {
        view.setVisible(true);
        loadDashboard();
    }

    public void close() {
        view.dispose();
    }

    /** Reads everything again and shows it. */
    private void loadDashboard() {
        DashboardSummary summary = dashboardDao.getSummary();
        if (summary == null) {
            // No connection: never leave the sample numbers on the screen.
            showNumbers(new DashboardSummary());
            requests = new ArrayList<>();
            shelters = new ArrayList<>();
            showTables();
            view.getBadgeLabel().setVisible(false);
            showError("Could not connect to the database. Please check that MySQL is running.");
            return;
        }
        showNumbers(summary);

        List<UrgentRequest> newRequests = dashboardDao.getUrgentRequests();
        List<ShelterOccupancy> newShelters = dashboardDao.getShelterOccupancy();
        requests = newRequests == null ? new ArrayList<>() : newRequests;
        shelters = newShelters == null ? new ArrayList<>() : newShelters;
        showTables();
        showBadge();

        if (newRequests == null || newShelters == null) {
            showError("Some dashboard tables could not be loaded. Please check the database tables.");
        }
    }

    private void showNumbers(DashboardSummary summary) {
        showNumber(view.getIncidentsValueLabel(), summary.getActiveIncidents());
        showNumber(view.getRequestsValueLabel(), summary.getPendingRequests());
        showNumber(view.getLowStockValueLabel(), summary.getLowStockItems());
        showNumber(view.getShelterValueLabel(), summary.getShelterSpaceLeft());
        showNumber(view.getVolunteersValueLabel(), summary.getVolunteers());
        showNumber(view.getDistributedValueLabel(), summary.getItemsDistributed());
    }

    /** Shows a dash when the number is not in the database. */
    private void showNumber(JLabel label, int number) {
        label.setText(number < 0 ? "-" : String.valueOf(number));
    }

    /** Shows the rows that match the search box and the shelter filter. */
    private void showTables() {
        DefaultTableModel requestModel
                = (DefaultTableModel) view.getUrgentRequestsTable().getModel();
        requestModel.setRowCount(0);
        for (UrgentRequest request : requests) {
            if (matches(request.getDisplayId(), request.getRequester(), request.getAidType())) {
                requestModel.addRow(new Object[]{request.getDisplayId(),
                    request.getRequester(), request.getAidType(), request.getPriority()});
            }
        }

        DefaultTableModel shelterModel
                = (DefaultTableModel) view.getSheltersTable().getModel();
        shelterModel.setRowCount(0);
        for (ShelterOccupancy shelter : shelters) {
            boolean statusMatches = shelterStatus.equals("All")
                    || shelterStatus.equals(shelter.getStatus());
            if (statusMatches && matches(shelter.getShelterName(), shelter.getStatus())) {
                shelterModel.addRow(new Object[]{shelter.getShelterName(),
                    shelter.getOccupied() + " / " + shelter.getCapacity(),
                    String.valueOf(shelter.getSpaceLeft()), shelter.getStatus()});
            }
        }
    }

    private boolean matches(String... values) {
        for (String value : values) {
            if (value != null && value.toLowerCase().contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /** The red number on the bell. It is hidden when nothing is unread. */
    private void showBadge() {
        try {
            int unread = notificationDao.getUnreadCount(userId);
            view.getBadgeLabel().setText(unread > 9 ? "9+" : String.valueOf(unread));
            view.getBadgeLabel().setVisible(unread > 0);
        } catch (SQLException e) {
            System.out.println("Notification count error: " + e.getMessage());
            view.getBadgeLabel().setVisible(false);
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(view, message, "Dashboard", JOptionPane.ERROR_MESSAGE);
    }

    private void showNotConnected(String page) {
        JOptionPane.showMessageDialog(view, "The " + page + " page is not connected yet.");
    }

    /** Opens the Notifications page. */
    private class BellListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent e) {
            if (notifications != null && notifications.isDisplayable()) {
                notifications.toFront();
                return;
            }
            notifications = new Notifications();
            // Closing the notifications must not close the whole program.
            notifications.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            notifications.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent event) {
                    showBadge();
                }
            });
            new NotificationController(notifications, notificationDao, userId).open();
        }
    }

    private class RefreshListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent e) {
            loadDashboard();
        }
    }

    private class LogoutListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent e) {
            int answer = JOptionPane.showConfirmDialog(view,
                    "Do you want to log out?", "Log Out", JOptionPane.YES_NO_OPTION);
            if (answer == JOptionPane.YES_OPTION) {
                if (notifications != null) {
                    notifications.dispose();
                }
                close();
            }
        }
    }

    private class FiltersListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent e) {
            String[] choices = {"All", "Available", "Nearly Full", "Full"};
            Object choice = JOptionPane.showInputDialog(view, "Show shelters with status:",
                    "Filters", JOptionPane.PLAIN_MESSAGE, null, choices, shelterStatus);
            if (choice != null) {
                shelterStatus = choice.toString();
                showTables();
            }
        }
    }

    /** Runs when the user presses Enter in the search box. */
    private class SearchListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent e) {
            keyword = view.getSearchField().getText().trim().toLowerCase();
            showTables();
        }
    }

    private class SearchFocusListener implements FocusListener {

        @Override
        public void focusGained(FocusEvent e) {
            if (view.getSearchField().getText().equals(SEARCH_TEXT)) {
                view.getSearchField().setText("");
            }
        }

        @Override
        public void focusLost(FocusEvent e) {
            if (view.getSearchField().getText().trim().isEmpty()) {
                view.getSearchField().setText(SEARCH_TEXT);
                keyword = "";
                showTables();
            }
        }
    }

    private class PageListener implements ActionListener {

        @Override
        public void actionPerformed(ActionEvent e) {
            showNotConnected(e.getActionCommand());
        }
    }

    private class ViewAllListener extends MouseAdapter {

        private final String page;

        ViewAllListener(String page) {
            this.page = page;
        }

        @Override
        public void mouseClicked(MouseEvent e) {
            showNotConnected(page);
        }
    }
}
