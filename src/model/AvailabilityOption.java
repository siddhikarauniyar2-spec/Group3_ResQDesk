package model;

public class AvailabilityOption {

    private int optionId;
    private String optionName;

    public AvailabilityOption() {
    }

    public AvailabilityOption(int optionId, String optionName) {
        this.optionId = optionId;
        this.optionName = optionName;
    }

    public int getOptionId() {
        return optionId;
    }

    public void setOptionId(int optionId) {
        this.optionId = optionId;
    }

    public String getOptionName() {
        return optionName;
    }

    public void setOptionName(String optionName) {
        this.optionName = optionName;
    }
}
