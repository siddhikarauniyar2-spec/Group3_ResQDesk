package model;

import java.util.ArrayList;
import java.util.List;

/** What happened when a Coordinator tried to approve the registration of one volunteer. */
public class RegistrationResult {

    public enum Outcome {
        APPROVED, DETAILS_MISMATCH, PROFILE_INCOMPLETE, ALREADY_APPROVED, NOT_A_VOLUNTEER,
        ACCOUNT_NOT_FOUND, NOT_A_COORDINATOR
    }

    /** The four personal details that are compared, in the order of the form. */
    public enum Detail {
        FULL_NAME, PHONE_NUMBER, EMAIL_ADDRESS, LOCATION
    }

    private Outcome outcome;
    private List<Detail> mismatches = new ArrayList<>();
    private Volunteer savedVolunteer;

    public RegistrationResult() {
    }

    public RegistrationResult(Outcome outcome, Volunteer savedVolunteer) {
        this.outcome = outcome;
        this.savedVolunteer = savedVolunteer;
    }

    public Outcome getOutcome() {
        return outcome;
    }

    public void setOutcome(Outcome outcome) {
        this.outcome = outcome;
    }

    /** The details that differ from the saved ones. Empty for every other outcome. */
    public List<Detail> getMismatches() {
        return mismatches;
    }

    public void setMismatches(List<Detail> mismatches) {
        this.mismatches = mismatches;
    }

    /** What the database held at that moment, or null when this is not a Volunteer account. */
    public Volunteer getSavedVolunteer() {
        return savedVolunteer;
    }

    public void setSavedVolunteer(Volunteer savedVolunteer) {
        this.savedVolunteer = savedVolunteer;
    }
}
