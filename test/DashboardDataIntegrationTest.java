import dao.DashboardDaoImpl;
import database.DatabaseConnection;
import java.sql.*;
import java.util.UUID;

/** Standalone synthetic fixture. It never uses or changes resqdesk_db. */
public class DashboardDataIntegrationTest {
    private static final String BASE="jdbc:mysql://localhost:3306/";
    private static final String OPT="?sslMode=REQUIRED&serverTimezone=Asia/Kathmandu";
    private static Connection connect(String schema,String password)throws SQLException {
        return DriverManager.getConnection(BASE+schema+OPT,"root",password);
    }
    private static void check(boolean condition,String message) {
        if(!condition)throw new AssertionError(message);
    }
    public static void main(String[] args)throws Exception {
        String password=System.getenv("DB_PASSWORD");
        if(password==null)throw new IllegalStateException("Configure DB_PASSWORD locally.");
        String schema="resqdesk_dashboard_test_"+UUID.randomUUID().toString().replace("-","").substring(0,16);
        try(Connection root=connect("",password); Statement admin=root.createStatement()){
            admin.execute("CREATE DATABASE "+schema);
            try {
                try(Connection test=connect(schema,password); Statement s=test.createStatement()){
                    s.execute("CREATE TABLE incidents(id INT, status VARCHAR(20))");
                    s.execute("INSERT INTO incidents VALUES(1,'Active'),(2,'Closed'),(3,'ACTIVE')");
                    s.execute("CREATE TABLE aid_requests(request_id INT,requester_name VARCHAR(40),email VARCHAR(60),aid_type VARCHAR(30),priority VARCHAR(20),description VARCHAR(80),status VARCHAR(20))");
                    s.execute("INSERT INTO aid_requests VALUES(1,'Test A',NULL,'Food','Urgent',NULL,'Pending'),(2,'Test B',NULL,'Water','Normal',NULL,'Pending'),(3,'Test C',NULL,'Shelter','Urgent',NULL,'Completed')");
                    s.execute("CREATE TABLE shelters(shelter_id INT,shelter_name VARCHAR(40),area VARCHAR(30),capacity INT,occupancy INT,status VARCHAR(20))");
                    s.execute("INSERT INTO shelters VALUES(1,'Test Hall','Ward 1',20,15,'Active'),(2,'Test School','Ward 2',10,10,'Active'),(3,'Inactive Hall','Ward 3',99,0,'Inactive')");
                    s.execute("CREATE TABLE donations(donation_id INT,donor_name VARCHAR(50),donor_contact VARCHAR(10),donation_type VARCHAR(10),item_name VARCHAR(30),unit VARCHAR(10),quantity DECIMAL(14,3),cash_amount DECIMAL(14,2),donation_date DATE,notes VARCHAR(40),created_at TIMESTAMP NULL)");
                    s.execute("CREATE TABLE donation_allocations(allocation_id INT,donation_id INT,allocated_to VARCHAR(40),quantity DECIMAL(14,3),cash_amount DECIMAL(14,2),allocation_date DATE,allocation_status VARCHAR(30),distributed_date DATE,created_at TIMESTAMP NULL)");
                    s.execute("INSERT INTO donations (donation_id,donation_type,item_name,unit) VALUES(1,'Goods','Rice','kg'),(2,'Goods','Water','L'),(3,'Cash',NULL,NULL)");
                    s.execute("INSERT INTO donation_allocations (allocation_id,donation_id,allocated_to,quantity,allocation_status) VALUES(1,1,'Ward 1',6,'DISTRIBUTED'),(2,1,'Ward 1',4,'ALLOCATED'),(3,2,'Ward 2',10,'DISTRIBUTED'),(4,3,'Ward 1',NULL,'DISTRIBUTED')");
                }
                DatabaseConnection db=()->{
                    try{return connect(schema,password);}
                    catch(SQLException e){throw new IllegalStateException("Test connection failed",e);}
                };
                DashboardDaoImpl dao=new DashboardDaoImpl(db,true);
                var summary=dao.getSummary();
                check(summary!=null,"Summary unavailable");
                check(summary.getActiveIncidents()==2,"Active must exclude closed incidents");
                check(summary.getPendingRequests()==2,"Pending must exclude completed");
                check(summary.getShelterSpaceLeft()==5,"Inactive shelter must not count toward capacity");
                check(summary.getItemsDistributed()==2,"Only distributed goods allocation records count");
                check(summary.getLowStockItems()==-1&&summary.getVolunteers()==-1,"Unverified counts must be unavailable");
                var urgent=dao.getUrgentRequests();
                check(urgent.size()==2&&urgent.stream().allMatch(a->"Urgent".equals(a.getPriority())),"Urgent-only rows");
                check(dao.getShelterOccupancy().size()==3&&dao.getShelterOccupancy().stream().anyMatch(s->"Inactive".equals(s.getStatus())),"All shelters including inactive");
                var distributions=dao.getDistributedItems();
                check(distributions.size()==2,"Separate mixed units, exclude cash and allocated rows");
                check(distributions.stream().anyMatch(d->"kg".equals(d.getUnit())&&d.getQuantity().intValue()==6),"Rice kg");
                check(distributions.stream().anyMatch(d->"L".equals(d.getUnit())&&d.getQuantity().intValue()==10),"Water L");
                check(dao.unavailableReason("Aid Requests")==null,"Compatible team schema readiness");
                try(Connection test=connect(schema,password);Statement s=test.createStatement()){
                    s.execute("ALTER TABLE aid_requests RENAME TO team_aid_requests");
                    s.execute("CREATE TABLE citizens(citizen_id INT,full_name VARCHAR(40),is_demo BOOLEAN)");
                    s.execute("INSERT INTO citizens VALUES(1,'Demo learner',TRUE),(2,'Synthetic real citizen',FALSE)");
                    s.execute("CREATE TABLE aid_requests(request_id INT,citizen_id INT,request_type VARCHAR(30),urgency VARCHAR(20),status VARCHAR(20))");
                    s.execute("INSERT INTO aid_requests VALUES(10,1,'Food','URGENT','PENDING'),(11,2,'Shelter','URGENT','PENDING')");
                }
                check(dao.getSummary().getPendingRequests()==1&&dao.getUrgentRequests().get(0).getRequestId()==10,"Preview shows only demo");
                DashboardDaoImpl authenticated=new DashboardDaoImpl(db,false);
                check(authenticated.getSummary().getPendingRequests()==1&&authenticated.getUrgentRequests().get(0).getRequestId()==11,"Authenticated data excludes demo");
                check(dao.unavailableReason("Aid Requests")!=null,"Incompatible teammate schema must not open");
                System.out.println("PASS dashboard fixture: active/pending/urgent, shelter capacity, mixed units, demo isolation and module readiness.");
            } finally {
                if(!schema.matches("resqdesk_dashboard_test_[0-9a-f]{16}"))throw new IllegalStateException("Refusing unexpected cleanup target.");
                admin.execute("DROP DATABASE "+schema);
                System.out.println("Disposable test schema removed.");
            }
        }
    }
}