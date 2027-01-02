package dao;

import java.sql.SQLException;
import java.util.List;
import model.RegistrationResult;
import model.UserAccount;
import model.Volunteer;

/**
 * What the volunteer screens can do with accounts and volunteer profiles.
 *
 * The account (name, email, role) is in users. The profile (phone, location, registration)
 * is in volunteers. A profile is complete when ContactPolicy accepts its phone and
 * location. Only the volunteer writes them, and only a Coordinator approves the registration.
 */
public interface VolunteerDao {

    /** The values of volunteers.registration_status. */
    String REGISTRATION_PENDING = "PENDING";
    String REGISTRATION_APPROVED = "APPROVED";

    /** What saveContactProfile() did. */
    enum ContactSaveResult {
        /** A profile that waits for approval is complete for the first time: notify now. */
        FIRST_COMPLETED,
        /**
         * A complete profile was changed, or an approved volunteer corrected old details that
         * were not valid. The registration stays the same, so nobody has to be notified.
         */
        UPDATED,
        /** Nothing was saved, because this is not an existing Volunteer account. */
        REFUSED
    }

    // ----- Accounts -----

    /** Returns the account, or null when the ID does not exist. */
    UserAccount findAccountById(int userId) throws SQLException;

    /** Returns the account, or null when no account uses the email. */
    UserAccount findAccountByEmail(String email) throws SQLException;

    /**
     * Returns every account with this role and exactly this full name. Letter case and extra
     * spaces do not matter. Different people can have the same name.
     */
    List<UserAccount> findAccountsByFullName(String fullName, String role) throws SQLException;

    /** Returns every account that has this role now, for example all Coordinators. */
    List<UserAccount> findAccountsByRole(String role) throws SQLException;

    // ----- Volunteers -----

    /**
     * Returns every account that has volunteerRole now, also an account without a profile.
     * Such an account has the volunteerId 0 and no phone, location or registration status.
     */
    List<Volunteer> findAllVolunteerAccounts(String volunteerRole) throws SQLException;

    /** Returns the profile with its account name and email, or null without a profile. */
    Volunteer findVolunteerDetailsByUserId(int userId) throws SQLException;

    /**
     * Returns every profile whose account has volunteerRole now, pending and approved ones,
     * with the account name and email. Accounts without a profile are not included.
     */
    List<Volunteer> findAllVolunteerDetails(String volunteerRole) throws SQLException;

    /** Returns true when the account already has a volunteer profile. */
    boolean volunteerProfileExists(int userId) throws SQLException;

    // ----- For the Coordinator -----

    /**
     * Approves the pending profile of entered.getUserId(). In one transaction it locks the
     * account and the profile, checks the role of both people, and compares the four entered
     * details with the details saved at that moment. Only if everything is right, it writes
     * registration_status, approved_by and approved_at. It never writes personal details.
     *
     * Letter case, outer spaces and repeated spaces do not count as a difference. A phone
     * number is the same with or without the country code 977, spaces, hyphens and brackets.
     *
     * @param entered the user ID of the chosen account and the four details as they were typed
     */
    RegistrationResult approveVolunteer(int coordinatorUserId, String coordinatorRole,
                                        Volunteer entered, String volunteerRole)
            throws SQLException;

    // ----- For the signed-in Volunteer -----

    /**
     * Saves the volunteer's own phone and location. Without a profile it creates one with the
     * status PENDING. Otherwise it changes only these two values: the volunteer_id, the
     * registration, skills, availability and assignments stay as they are. Both texts are
     * saved exactly as they are given here.
     *
     * @param userId users.id of the signed-in account, never an ID that somebody typed
     * @throws IllegalArgumentException when ContactPolicy refuses the phone or the location
     */
    ContactSaveResult saveContactProfile(int userId, String volunteerRole, String phone,
                                         String location) throws SQLException;
}
