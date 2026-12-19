package controller;

import dao.VolunteerDAO;
import java.awt.Color;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import model.Volunteer;

public class VolunteerController {

    private static final Logger LOGGER
            = Logger.getLogger(VolunteerController.class.getName());

    private static final String PHONE_PLACEHOLDER
            = "Enter phone number (e.g., 98XXXXXXXX)";
    private static final String LOCATION_PLACEHOLDER = "Enter location";

    private static final Pattern NEPAL_MOBILE_PATTERN
            = Pattern.compile("^(?:\\+?977)?9[78]\\d{8}$");

    private static final String[] TABLE_COLUMNS
            = {"Name", "Skill", "Availability", "Task", "Status"};

    private static final String SEARCH_PLACEHOLDER = "Search...";
    private static final Color SEARCH_PLACEHOLDER_COLOR = Color.GRAY;
    private static final Color SEARCH_TEXT_COLOR = new Color(33, 33, 33);

    private static final String INVALID_USER_MESSAGE
            = "Invalid user account. Please log in again.";
    private static final String ALREADY_REGISTERED_MESSAGE
            = "You are already registered as a volunteer.";
    private static final String REFRESH_FAILED_MESSAGE
            = "Your changes were saved successfully, but the profile could not "
            + "be refreshed. Please try again.";
    private static final String LIST_REFRESH_FAILED_MESSAGE
            = "Volunteer registered successfully, but the volunteer list could "
            + "not be refreshed. Please try again.";

    private final int userId;
    private final view.Volunteer volunteerView;
    private final VolunteerDAO volunteerDAO;

    private List<Volunteer> allVolunteers = new ArrayList<>();
    private boolean volunteerListLoaded = false;

    public VolunteerController(int userId, view.Volunteer volunteerView,
                               VolunteerDAO volunteerDAO) {
        this.userId = userId;
        this.volunteerView = volunteerView;
        this.volunteerDAO = volunteerDAO;
    }

    public void start() {
        volunteerView.addRegisterListener(event -> registerVolunteer());
        volunteerView.addSearchListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applySearchFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applySearchFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applySearchFilter();
            }
        });
        volunteerView.addSearchFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                String text = volunteerView.getSearchText();
                if (text != null && text.equals(SEARCH_PLACEHOLDER)) {
                    volunteerView.setSearchText("");
                }
                volunteerView.setSearchTextColor(SEARCH_TEXT_COLOR);
            }

            @Override
            public void focusLost(FocusEvent e) {
                String text = volunteerView.getSearchText();
                if (text == null || text.trim().isEmpty()) {
                    volunteerView.setSearchText(SEARCH_PLACEHOLDER);
                    volunteerView.setSearchTextColor(SEARCH_PLACEHOLDER_COLOR);
                } else {
                    volunteerView.setSearchTextColor(SEARCH_TEXT_COLOR);
                }
            }
        });
        volunteerView.setSearchText(SEARCH_PLACEHOLDER);
        volunteerView.setSearchTextColor(SEARCH_PLACEHOLDER_COLOR);
        loadVolunteerProfile();
        loadVolunteerList();
    }

    public boolean loadVolunteerProfile() {
        if (userId <= 0) {
            volunteerView.setStatusMessage(INVALID_USER_MESSAGE);
            return false;
        }

        try {
            Volunteer account = volunteerDAO.findUserAccountDetailsById(userId);

            if (account == null) {
                volunteerView.setStatusMessage(
                        "User account not found. Please log in again.");
                return false;
            }

            volunteerView.setFullName(account.getFullName());
            volunteerView.setEmail(account.getEmail());

            Volunteer volunteer = volunteerDAO.findVolunteerDetailsByUserId(userId);

            if (volunteer == null) {
                volunteerView.setStatusMessage(
                        "No volunteer profile found. Please register.");
                return false;
            }

            volunteerView.setPhone(volunteer.getPhone());
            volunteerView.setLocation(volunteer.getLocation());
            return true;

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not load volunteer profile.", e);
            volunteerView.setStatusMessage(
                    "Could not load the volunteer profile. Please try again.");
            return false;
        }
    }

    public boolean loadVolunteerList() {
        try {
            List<Volunteer> volunteers = volunteerDAO.findAllVolunteerDetails();

            allVolunteers = new ArrayList<>(volunteers);
            volunteerListLoaded = true;
            applySearchFilter();
            return true;

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not load volunteer list.", e);
            volunteerView.setStatusMessage(
                    "Could not load the volunteer list. Please try again.");
            return false;
        }
    }

    public boolean registerVolunteer() {
        if (userId <= 0) {
            volunteerView.setStatusMessage(INVALID_USER_MESSAGE);
            return false;
        }

        String phone = volunteerView.getPhone();
        String location = volunteerView.getVolunteerLocation();

        if (!isInputValid(phone, location)) {
            return false;
        }

        try {
            if (volunteerDAO.volunteerProfileExists(userId)) {
                volunteerView.setStatusMessage(ALREADY_REGISTERED_MESSAGE);
                return false;
            }

            Volunteer volunteer = new Volunteer();
            volunteer.setUserId(userId);
            volunteer.setPhone(phone.trim());
            volunteer.setLocation(location.trim());

            if (!volunteerDAO.insertVolunteer(volunteer)) {
                volunteerView.setStatusMessage(ALREADY_REGISTERED_MESSAGE);
                return false;
            }

            boolean profileLoaded = loadVolunteerProfile();
            boolean listLoaded = loadVolunteerList();

            if (!profileLoaded) {
                volunteerView.setStatusMessage(REFRESH_FAILED_MESSAGE);
            } else if (!listLoaded) {
                volunteerView.setStatusMessage(LIST_REFRESH_FAILED_MESSAGE);
            } else {
                volunteerView.setStatusMessage("Volunteer registered successfully.");
            }
            return true;

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not register volunteer.", e);
            volunteerView.setStatusMessage(
                    "Registration failed because of a database error. Please try again.");
            return false;
        }
    }

    public boolean updateVolunteerContact() {
        if (userId <= 0) {
            volunteerView.setStatusMessage(INVALID_USER_MESSAGE);
            return false;
        }

        String phone = volunteerView.getPhone();
        String location = volunteerView.getVolunteerLocation();

        if (!isInputValid(phone, location)) {
            return false;
        }

        try {
            if (!volunteerDAO.volunteerProfileExists(userId)) {
                volunteerView.setStatusMessage(
                        "No volunteer profile found. Please register first.");
                return false;
            }

            if (!volunteerDAO.updateVolunteerContact(userId, phone.trim(), location.trim())) {
                volunteerView.setStatusMessage("The volunteer profile could not be updated.");
                return false;
            }

            if (loadVolunteerProfile()) {
                volunteerView.setStatusMessage("Volunteer profile updated successfully.");
            } else {
                volunteerView.setStatusMessage(REFRESH_FAILED_MESSAGE);
            }
            return true;

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not update volunteer profile.", e);
            volunteerView.setStatusMessage(
                    "Update failed because of a database error. Please try again.");
            return false;
        }
    }

    private boolean isInputValid(String phone, String location) {
        if (isMissing(phone, PHONE_PLACEHOLDER)) {
            volunteerView.setStatusMessage("Phone number is required.");
            return false;
        }

        if (isMissing(location, LOCATION_PLACEHOLDER)) {
            volunteerView.setStatusMessage("Location is required.");
            return false;
        }

        if (!NEPAL_MOBILE_PATTERN.matcher(phone.trim()).matches()) {
            volunteerView.setStatusMessage(
                    "Enter a valid Nepal mobile number, for example 98XXXXXXXX "
                    + "(optional +977 or 977 prefix).");
            return false;
        }

        return true;
    }

    private void applySearchFilter() {
        if (!volunteerListLoaded) {
            return;
        }

        String query = getSearchQuery().toLowerCase(Locale.ROOT);
        List<Volunteer> matches = new ArrayList<>();

        for (Volunteer volunteer : allVolunteers) {
            String name = volunteer.getFullName() == null
                    ? "" : volunteer.getFullName().toLowerCase(Locale.ROOT);
            if (query.isEmpty() || name.contains(query)) {
                matches.add(volunteer);
            }
        }

        showVolunteers(matches);
    }

    private void showVolunteers(List<Volunteer> volunteers) {
        DefaultTableModel tableModel = new DefaultTableModel(TABLE_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (Volunteer volunteer : volunteers) {
            String name = volunteer.getFullName() == null ? "" : volunteer.getFullName();
            tableModel.addRow(new Object[]{name, "", "", "", ""});
        }

        volunteerView.setVolunteerTableModel(tableModel);
        volunteerView.setVolunteerCount(formatVolunteerCount(volunteers.size()));
    }

    private String getSearchQuery() {
        String text = volunteerView.getSearchText();
        if (text == null) {
            return "";
        }

        text = text.trim();
        if (text.equals(SEARCH_PLACEHOLDER)) {
            return "";
        }
        return text;
    }

    private String formatVolunteerCount(int count) {
        return count == 1 ? "1 Volunteer" : count + " Volunteers";
    }

    private boolean isMissing(String text, String placeholder) {
        return text == null
                || text.trim().isEmpty()
                || text.trim().equals(placeholder);
    }
}