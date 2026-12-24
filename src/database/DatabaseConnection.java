package database;
import java.sql.Connection;

/** Shared database connection contract used by the team. */
public interface DatabaseConnection {
    Connection openConnection();
}
