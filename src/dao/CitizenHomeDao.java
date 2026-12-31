package dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import model.CitizenAidRequest;
import model.AidRequestHistory;
import model.Citizen;
import model.CitizenAlert;
import model.CitizenNotification;
import model.EmergencyContact;
import model.User;

public interface CitizenHomeDao {
    Optional<Citizen> findDemoCitizen() throws SQLException;
    Optional<Citizen> findCitizen(int citizenId) throws SQLException;
    int findOrAddCitizen(User user) throws SQLException;
    List<CitizenAidRequest> findRequests(int citizenId) throws SQLException;
    boolean addRequest(CitizenAidRequest request) throws SQLException;
    List<AidRequestHistory> findRequestHistory(int citizenId, int requestId) throws SQLException;
    List<CitizenAlert> findAlerts(Citizen citizen) throws SQLException;
    List<CitizenNotification> findNotifications(Citizen citizen) throws SQLException;
    int markNotificationsRead(Citizen citizen) throws SQLException;
    int markNotificationRead(Citizen citizen, int alertId) throws SQLException;
    List<EmergencyContact> findEmergencyContacts(Integer wardNo) throws SQLException;
}
