package model;

public class Skill {

    private int skillId;
    private String skillName;
    private boolean predefined;

    public Skill() {
    }

    public Skill(String skillName, boolean predefined) {
        this.skillName = skillName;
        this.predefined = predefined;
    }

    public Skill(int skillId, String skillName, boolean predefined) {
        this.skillId = skillId;
        this.skillName = skillName;
        this.predefined = predefined;
    }

    public int getSkillId() {
        return skillId;
    }

    public void setSkillId(int skillId) {
        this.skillId = skillId;
    }

    public String getSkillName() {
        return skillName;
    }

    public void setSkillName(String skillName) {
        this.skillName = skillName;
    }

    public boolean isPredefined() {
        return predefined;
    }

    public void setPredefined(boolean predefined) {
        this.predefined = predefined;
    }
}
