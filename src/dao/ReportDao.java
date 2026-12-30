package dao;

import java.time.LocalDate;
import java.util.List;
import model.ReportRow;

// Every method returns null when there is a database error.
// wardNo 0 means all wards.
public interface ReportDao {

    List<ReportRow> getAidRequestReport(
            String fromDate, String toDate, int wardNo);

    List<ReportRow> getIncidentReport(
            String fromDate, String toDate, int wardNo);

    List<ReportRow> getInventoryReport(String toDate);

    List<ReportRow> getAllocationReport(
            String fromDate, String toDate, int wardNo);

    List<ReportRow> getShelterReport(int wardNo);

    List<ReportRow> getVolunteerReport(int wardNo);

    List<ReportRow> getDonationReport(String fromDate, String toDate);

    // Every record behind the summary, for the printed page.
    List<ReportRow> getAidRequestDetails(
            String fromDate, String toDate, int wardNo);

    List<ReportRow> getIncidentDetails(
            String fromDate, String toDate, int wardNo);

    List<ReportRow> getInventoryDetails(String toDate);

    List<ReportRow> getAllocationDetails(
            String fromDate, String toDate, int wardNo);

    List<ReportRow> getShelterDetails(int wardNo);

    List<ReportRow> getVolunteerDetails(int wardNo);

    List<ReportRow> getDonationDetails(
            String fromDate, String toDate);

    // First and last saved date, or an empty array if nothing is saved.
    LocalDate[] getAidRequestDates(int wardNo);

    LocalDate[] getIncidentDates(int wardNo);

    LocalDate[] getAllocationDates(int wardNo);

    LocalDate[] getDonationDates();
}
