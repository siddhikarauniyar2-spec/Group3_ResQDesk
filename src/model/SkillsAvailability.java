package model;

import java.util.ArrayList;
import java.util.List;

public class SkillsAvailability {

    private int volunteerId;
    private List<Skill> skills = new ArrayList<>();
    private List<AvailabilityOption> days = new ArrayList<>();
    private List<AvailabilityOption> times = new ArrayList<>();

    public SkillsAvailability() {
    }

    public SkillsAvailability(List<Skill> skills, List<AvailabilityOption> days,
                              List<AvailabilityOption> times) {
        this.skills = skills;
        this.days = days;
        this.times = times;
    }

    public SkillsAvailability(int volunteerId, List<Skill> skills,
                              List<AvailabilityOption> days,
                              List<AvailabilityOption> times) {
        this.volunteerId = volunteerId;
        this.skills = skills;
        this.days = days;
        this.times = times;
    }

    public int getVolunteerId() {
        return volunteerId;
    }

    public void setVolunteerId(int volunteerId) {
        this.volunteerId = volunteerId;
    }

    public List<Skill> getSkills() {
        return skills;
    }

    public void setSkills(List<Skill> skills) {
        this.skills = skills;
    }

    public List<AvailabilityOption> getDays() {
        return days;
    }

    public void setDays(List<AvailabilityOption> days) {
        this.days = days;
    }

    public List<AvailabilityOption> getTimes() {
        return times;
    }

    public void setTimes(List<AvailabilityOption> times) {
        this.times = times;
    }
}
