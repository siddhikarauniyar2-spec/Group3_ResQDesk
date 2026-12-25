package dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import model.AidRequest;
import model.AidRequestHistory;
import model.Citizen;
import model.CitizenAlert;
import model.CitizenNotification;
import model.EmergencyContact;

public interface CitizenHomeDao {
    Optional<Citizen> findDemoCitizen() throws SQLException;
    Optional<Citizen> findCitizen(int citizenId) throws SQLException;
    List<AidRequest> findRequests(int citizenId) throws SQLException;
    List<AidRequestHistory> findRequestHistory(int citizenId, int requestId) throws SQLException;
    int createRequest(int citizenId, String requestType, int wardNo, int peopleCount,
                      String description, String urgency) throws SQLException;
    List<CitizenAlert> findAlerts(Citizen citizen) throws SQLException;
    List<CitizenNotification> findNotifications(Citizen citizen) throws SQLException;
    int markNotificationsRead(Citizen citizen) throws SQLException;
    List<EmergencyContact> findEmergencyContacts(Integer wardNo) throws SQLException;
    void updateProfile(int citizenId, String fullName, String contactNumber,
                       String email, Integer wardNo) throws SQLException;
}
