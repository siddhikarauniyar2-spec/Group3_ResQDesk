package model;

// One line of a report. The first value is the name, the rest are its details.
public class ReportRow {

    private final Object[] values;

    public ReportRow(Object[] values) {
        this.values = values;
    }

    public Object[] getValues() {
        return values;
    }
}
