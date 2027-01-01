package dao;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import model.UserAccount;
import model.VolunteerAssignment;

/**
 * What Volunteer Management and Volunteer Home can do with task assignments.
 *
 * userId is always users.id of the signed-in account. volunteerId is always
 * volunteers.volunteer_id. "Active" means ASSIGNED or IN_PROGRESS.
 */
public interface VolunteerAssignmentDao {

    /** The values of volunteer_assignments.status. */
    String STATUS_ASSIGNED = "ASSIGNED";
    String STATUS_IN_PROGRESS = "IN_PROGRESS";
    String STATUS_COMPLETED = "COMPLETED";
    String STATUS_CANCELLED = "CANCELLED";

    // ----- For the Coordinator. The Controller checks the Coordinator role first. -----

    /**
     * Saves a new assignment in one transaction. It saves only if, at that moment,
     * assignment.getAssignedBy() still has coordinatorRole, the volunteer still has
     * volunteerRole, a complete profile and an approved registration, the date is not in the
     * past, the volunteer has saved that day and that time, and no active assignment has the
     * same date and time. After saving, the object holds the assignment_id of MySQL.
     *
     * @return true when saved, false when one of those conditions was not met
     */
    boolean createAssignment(VolunteerAssignment assignment, String coordinatorRole,
                             String volunteerRole) throws SQLException;

    /** Returns true when an active assignment already has this date and time. */
    boolean hasConflict(int volunteerId, LocalDate taskDate, int timeId) throws SQLException;

    /** Returns every assignment of one volunteer, the earliest task date first. */
    List<VolunteerAssignment> findByVolunteerId(int volunteerId) throws SQLException;

    /**
     * Returns the assignments behind the Task and Status columns: every active one, and
     * the ones completed today by the clock of MySQL, which also writes completed_at. Only
     * volunteers whose account has volunteerRole now are included. The earliest task date
     * comes first.
     */
    List<VolunteerAssignment> findCurrentForAllVolunteers(String volunteerRole)
            throws SQLException;

    // ----- For emails and notifications about one assignment that is already saved. -----

    /**
     * Returns the assignment as it is now, or null. getAssignedBy() is the users.id of the
     * responsible Coordinator.
     */
    VolunteerAssignment findById(int assignmentId) throws SQLException;

    /**
     * Returns the account of the volunteer who has this assignment, with the email address
     * that is registered now, or null when the assignment does not exist.
     */
    UserAccount findAssignedVolunteer(int assignmentId) throws SQLException;

    // ----- For the signed-in Volunteer. Without volunteerRole the results are empty. -----

    /** Returns all of the volunteer's own assignments, the earliest task date first. */
    List<VolunteerAssignment> findByUserId(int userId, String volunteerRole)
            throws SQLException;

    /** Returns the own assignments of one day without cancelled ones, by time of day. */
    List<VolunteerAssignment> findByUserIdAndDate(int userId, String volunteerRole,
                                                  LocalDate taskDate) throws SQLException;

    /** Returns the own ASSIGNED and IN_PROGRESS assignments, the earliest task date first. */
    List<VolunteerAssignment> findActiveByUserId(int userId, String volunteerRole)
            throws SQLException;

    /** Returns the own COMPLETED assignments, the last completed one first. */
    List<VolunteerAssignment> findCompletedByUserId(int userId, String volunteerRole)
            throws SQLException;

    /** Returns the number of own ASSIGNED and IN_PROGRESS assignments. */
    int countActiveByUserId(int userId, String volunteerRole) throws SQLException;

    /** Returns the number of own COMPLETED assignments. */
    int countCompletedByUserId(int userId, String volunteerRole) throws SQLException;

    /**
     * Changes an own assignment from ASSIGNED to IN_PROGRESS and sets started_at.
     *
     * @return true when changed, false when the account does not have volunteerRole or an
     *         approved registration, the assignment belongs to somebody else, or its status
     *         is not ASSIGNED
     */
    boolean startAssignment(int userId, String volunteerRole, int assignmentId)
            throws SQLException;

    /**
     * Changes an own assignment from IN_PROGRESS to COMPLETED and sets completed_at.
     *
     * @return true when changed, false when the account does not have volunteerRole or an
     *         approved registration, the assignment belongs to somebody else, or its status
     *         is not IN_PROGRESS
     */
    boolean completeAssignment(int userId, String volunteerRole, int assignmentId)
            throws SQLException;
}
