package dao;

import java.sql.SQLException;
import java.util.List;
import model.UserAccount;
import model.Volunteer;

/**
 * What the volunteer screens can do with accounts and volunteer profiles.
 */
public interface VolunteerDao {

    /** Returns the account, or null when the ID does not exist. */
    UserAccount findAccountById(int userId) throws SQLException;

    /** Returns the account, or null when no account uses the email. */
    UserAccount findAccountByEmail(String email) throws SQLException;

    /** Returns the profile with its account name and email, or null when not registered. */
    Volunteer findVolunteerDetailsByUserId(int userId) throws SQLException;

    /**
     * Returns every registered volunteer whose account has volunteerRole now, with the
     * account name and email. Other profiles stay in the database but are not returned.
     */
    List<Volunteer> findAllVolunteerDetails(String volunteerRole) throws SQLException;

    /** Returns true when the account already has a volunteer profile. */
    boolean volunteerProfileExists(int userId) throws SQLException;

    /**
     * Registers a volunteer in one transaction. It saves only if, at that moment, the
     * coordinator still has coordinatorRole, the account still has volunteer.getEmail()
     * and volunteerRole, and there is no profile yet. After saving, the volunteer object
     * holds the volunteer_id that MySQL created.
     *
     * @return true when saved, false when one of those conditions was not met
     */
    boolean registerVolunteer(int coordinatorUserId, String coordinatorRole,
                              Volunteer volunteer, String volunteerRole) throws SQLException;

    /** Changes the phone and location of a registered volunteer. */
    boolean updateVolunteerContact(int userId, String phone, String location)
            throws SQLException;
}
