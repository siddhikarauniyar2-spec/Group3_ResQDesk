package dao;

import java.sql.SQLException;
import java.util.List;
import model.AvailabilityOption;
import model.Skill;
import model.SkillsAvailability;

/**
 * What the volunteer screens can do with skills, days and times.
 */
public interface SkillsAvailabilityDao {

    /** Returns the skills every volunteer can choose from. */
    List<Skill> findPredefinedSkills() throws SQLException;

    /** Returns the days in availability_days. */
    List<AvailabilityOption> findAllDays() throws SQLException;

    /** Returns the time categories in availability_times. */
    List<AvailabilityOption> findAllTimes() throws SQLException;

    /** Returns what one volunteer saved, or null when the account has no profile. */
    SkillsAvailability findByUserId(int userId) throws SQLException;

    /**
     * Returns what every registered volunteer saved, one object for each volunteer whose
     * account has volunteerRole now. Other records stay in the database.
     */
    List<SkillsAvailability> findForAllVolunteers(String volunteerRole) throws SQLException;

    /**
     * Replaces the skills, days and times of the account's own profile in one
     * transaction. It saves only if, at that moment, the account still has requiredRole
     * and a volunteer profile with a valid phone number and location. The registration can
     * be pending or approved. Skills without an ID are created as custom skills.
     *
     * @return true when saved, false when one of those conditions was not met
     */
    boolean saveForUser(int userId, String requiredRole, SkillsAvailability selections)
            throws SQLException;
}
