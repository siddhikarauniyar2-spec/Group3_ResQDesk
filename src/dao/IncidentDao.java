
package dao;

import java.util.List;
import model.Incident;

public interface IncidentDao {

    boolean addIncident(Incident incident);

    List<Incident> getAllIncidents();

    List<Incident> searchIncidents(String keyword, String severity);

    boolean updateSeverity(int id, String severity);
}
