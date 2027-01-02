package controller;

import dao.ContactPolicy;
import dao.VolunteerDao;
import model.Volunteer;

/**
 * The registration state of a Volunteer account. INCOMPLETE_PROFILE is worked out here and is
 * never stored: the profile, a valid phone number or a valid location is missing. An approval
 * that is already saved stays saved and counts again as soon as the contact is valid.
 * The state says nothing about tasks: an approved volunteer can be available,
 * assigned, on site and so on. Every volunteer screen uses this one rule.
 */
enum RegistrationState {

    INCOMPLETE_PROFILE("Incomplete Profile"),
    PENDING_APPROVAL("Pending Approval"),
    APPROVED("Approved");

    private final String label;

    RegistrationState(String label) {
        this.label = label;
    }

    String getLabel() {
        return label;
    }

    /** volunteer can be null: then the account has no volunteer profile yet. */
    static RegistrationState of(Volunteer volunteer) {
        if (volunteer == null || volunteer.getVolunteerId() <= 0
                || !ContactPolicy.isComplete(volunteer.getPhone(), volunteer.getLocation())) {
            return INCOMPLETE_PROFILE;
        }
        return VolunteerDao.REGISTRATION_APPROVED.equals(volunteer.getRegistrationStatus())
                ? APPROVED : PENDING_APPROVAL;
    }
}
