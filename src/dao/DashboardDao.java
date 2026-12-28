package dao;

import java.util.List;
import model.DashboardSummary;
import model.DistributedItem;
import model.ShelterOccupancy;
import model.UrgentRequest;

/**
 * What the dashboard can read from the database.
 * Every method returns null when the database cannot be read.
 *
 * @author Nirjala
 */
public interface DashboardDao {

    DashboardSummary getSummary();

    List<UrgentRequest> getUrgentRequests();

    List<ShelterOccupancy> getShelterOccupancy();

    String unavailableReason(String page);
    String requestSource();
    List<DistributedItem> getDistributedItems();
}
