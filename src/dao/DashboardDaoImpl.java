package dao;

import database.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import model.DashboardSummary;
import model.DistributedItem;
import model.ShelterOccupancy;
import model.UrgentRequest;

/** Read-only dashboard queries; other modules own their tables and writes. */
public class DashboardDaoImpl implements DashboardDao {
    private final DatabaseConnection database;
    private final boolean demo;
    public DashboardDaoImpl(DatabaseConnection database) { this(database, false); }
    public DashboardDaoImpl(DatabaseConnection database, boolean demo) {
        this.database = database;
        this.demo = demo;
    }
    private static final String HAS_COLUMN =
            "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND COLUMN_NAME=?";

    private boolean hasColumns(Connection con, String table, String... columns) throws SQLException {
        try (PreparedStatement ps=con.prepareStatement(HAS_COLUMN)) {
            for (String column:columns) {
                ps.setString(1,table); ps.setString(2,column);
                try (ResultSet rs=ps.executeQuery()) { if (!rs.next() || rs.getInt(1)==0) return false; }
            }
            return true;
        }
    }

    private boolean teamRequests(Connection con) throws SQLException {
        return hasColumns(con,"aid_requests","request_id","requester_name","email","aid_type","priority","description","status");
    }

    private boolean citizenRequests(Connection con) throws SQLException {
        return hasColumns(con,"aid_requests","request_id","citizen_id","request_type","urgency","status")
            && hasColumns(con,"citizens","citizen_id","full_name","is_demo");
    }

    private boolean shelterSchema(Connection con) throws SQLException {
        return hasColumns(con,"shelters","shelter_id","shelter_name","area","capacity","occupancy","status");
    }

    private boolean donationSchema(Connection con) throws SQLException {
        return hasColumns(con,"donations","donation_id","donor_name","donor_contact","donation_type","item_name","unit","quantity","cash_amount","donation_date","notes","created_at")
            && hasColumns(con,"donation_allocations","allocation_id","donation_id","allocated_to","quantity","cash_amount","allocation_date","allocation_status","distributed_date","created_at");
    }

    private int number(Connection con, String sql, Object... parameters) throws SQLException {
        try (PreparedStatement ps=con.prepareStatement(sql)) {
            for (int i=0;i<parameters.length;i++) ps.setObject(i+1,parameters[i]);
            try (ResultSet rs=ps.executeQuery()) {
                if (!rs.next()) return 0;
                long value=rs.getLong(1);
                return value>=0 && value<=Integer.MAX_VALUE ? (int)value : -1;
            }
        }
    }

    @Override
    public DashboardSummary getSummary() {
        try (Connection con=database.openConnection()) {
            if (con==null) return null;
            DashboardSummary result=new DashboardSummary();
            if (hasColumns(con,"incidents","status"))
                result.setActiveIncidents(number(con,"SELECT COUNT(*) FROM incidents WHERE UPPER(status)=?","ACTIVE"));
            // The currently published Inventory and Volunteer modules do not persist stock thresholds or assignments.
            // Leave these metrics unavailable until the real team schema is agreed.
            if (teamRequests(con)) {
                result.setPendingRequests(number(con,"SELECT COUNT(*) FROM aid_requests WHERE UPPER(status)=?","PENDING"));
            } else if (citizenRequests(con)) {
                result.setPendingRequests(number(con,"SELECT COUNT(*) FROM aid_requests r JOIN citizens c ON r.citizen_id=c.citizen_id WHERE UPPER(r.status)=? AND c.is_demo=?","PENDING",demo));
            }
            if (shelterSchema(con))
                result.setShelterSpaceLeft(number(con,"SELECT COALESCE(SUM(GREATEST(capacity-occupancy,0)),0) FROM shelters WHERE UPPER(status) <> ?","INACTIVE"));
            if (donationSchema(con))
                result.setItemsDistributed(number(con,"SELECT COUNT(*) FROM donation_allocations a JOIN donations d ON a.donation_id=d.donation_id WHERE UPPER(a.allocation_status)=? AND UPPER(d.donation_type)=? AND a.quantity>0","DISTRIBUTED","GOODS"));
            return result;
        } catch (SQLException ex) {
            System.err.println("Dashboard summary query failed (SQLState "+ex.getSQLState()+").");
            return null;
        }
    }

    @Override
    public List<UrgentRequest> getUrgentRequests() {
        try (Connection con=database.openConnection()) {
            if (con==null) return null;
            String sql;
            boolean citizen=false;
            if (teamRequests(con)) {
                sql="SELECT request_id,requester_name AS requester,aid_type AS aid FROM aid_requests WHERE UPPER(priority)=? ORDER BY request_id DESC";
            } else if (citizenRequests(con)) {
                citizen=true;
                sql="SELECT r.request_id,c.full_name AS requester,r.request_type AS aid FROM aid_requests r JOIN citizens c ON r.citizen_id=c.citizen_id WHERE UPPER(r.urgency)=? AND c.is_demo=? ORDER BY r.request_id DESC";
            } else return null;
            List<UrgentRequest> rows=new ArrayList<>();
            try (PreparedStatement ps=con.prepareStatement(sql)) {
                ps.setString(1,"URGENT");
                if(citizen) ps.setBoolean(2,demo);
                try(ResultSet rs=ps.executeQuery()) {
                    while(rs.next()) rows.add(new UrgentRequest(rs.getInt("request_id"),rs.getString("requester"),rs.getString("aid"),"Urgent"));
                }
            }
            return rows;
        } catch (SQLException ex) {
            System.err.println("Urgent request query failed (SQLState "+ex.getSQLState()+").");
            return null;
        }
    }

    @Override
    public List<ShelterOccupancy> getShelterOccupancy() {
        try(Connection con=database.openConnection()) {
            if(con==null || !shelterSchema(con)) return null;
            List<ShelterOccupancy> rows=new ArrayList<>();
            try(PreparedStatement ps=con.prepareStatement("SELECT shelter_name,area,occupancy,capacity,status FROM shelters ORDER BY CASE WHEN UPPER(status)='INACTIVE' THEN 1 ELSE 0 END, occupancy/NULLIF(capacity,0) DESC,shelter_name");
                ResultSet rs=ps.executeQuery()) {
                while(rs.next()) {
                    ShelterOccupancy row=new ShelterOccupancy(rs.getString("shelter_name"),rs.getInt("occupancy"),rs.getInt("capacity"));
                    row.setArea(rs.getString("area")); row.setStoredStatus(rs.getString("status")); rows.add(row);
                }
            }
            return rows;
        } catch(SQLException ex) {
            System.err.println("Shelter occupancy query failed (SQLState "+ex.getSQLState()+").");
            return null;
        }
    }

    @Override
    public List<DistributedItem> getDistributedItems() {
        try(Connection con=database.openConnection()) {
            if(con==null||!donationSchema(con))return null;
            List<DistributedItem> results=new ArrayList<>();
            String sql="SELECT a.allocated_to,d.item_name,d.unit,SUM(a.quantity) AS total "
                    +"FROM donation_allocations a JOIN donations d ON a.donation_id=d.donation_id "
                    +"WHERE UPPER(a.allocation_status)=? AND UPPER(d.donation_type)=? AND a.quantity>0 "
                    +"GROUP BY a.allocated_to,d.item_name,d.unit ORDER BY a.allocated_to,d.item_name,d.unit";
            try(PreparedStatement ps=con.prepareStatement(sql)){
                ps.setString(1,"DISTRIBUTED");ps.setString(2,"GOODS");
                try(ResultSet rs=ps.executeQuery()){
                    while(rs.next())results.add(new DistributedItem(rs.getString(1),rs.getString(2),rs.getString(3),rs.getBigDecimal(4)));
                }
            }
            return results;
        }catch(SQLException ex){return null;}
    }

    /** A refusal is a truthful availability message, never a substitute mock screen. */
    @Override
    public String unavailableReason(String page) {
        switch(page) {
            case "Inventory": return "Inventory does not yet have a shared persistent stock table or low-stock threshold.";
            case "Allocation": return "Allocation currently uses in-memory sample values, not a persistent shared allocation table.";
            case "Volunteers": return "Volunteer assignment is not implemented in the published module and the required users schema is missing.";
            case "Profile & Settings": return "The published Profile & Settings has no working account controller.";
            case "Reports": return "The report uses the teammate Aid Request schema, which is not compatible with this database.";
            case "Log Out": case "Dashboard": return null;
        }
        try(Connection con=database.openConnection()) {
            if(con==null) return "MySQL connection is unavailable.";
            return switch(page) {
                case "Incident" -> hasColumns(con,"incidents","id","incident_type","incident_date","ward","affected_families","affected_people","severity")
                        ? null : "The Incident table does not match its published DAO.";
                case "Aid Requests" -> teamRequests(con) ? null : "Aid Request Management expects requester_name, aid_type and priority; the current Citizen schema differs. The team must agree one schema.";
                case "Shelters" -> shelterSchema(con) ? null : "The Shelters table does not match the published module.";
                case "Donations" -> donationSchema(con) ? null : "The Donation and allocation tables do not match the published module.";
                default -> "This module has not been verified.";
            };
        } catch(SQLException ex) { return "Cannot verify the shared database schema."; }
    }

    @Override
    public String requestSource() {
        try(Connection con=database.openConnection()) {
            if(con==null) return "Database unavailable";
            if(teamRequests(con)) return "Aid Request Management";
            if(citizenRequests(con)) return demo ? "Citizen Home (demo records only)" : "Citizen Home (non-demo records)";
        } catch(SQLException ex) { /* report unavailable in the UI */ }
        return "Request data unavailable";
    }
}