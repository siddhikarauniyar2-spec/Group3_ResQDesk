/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package dao;
import java.util.List;
import model.ReportRow;
/**
 * What the reports screen can read from the database.
 *
 * @author Nawaraj
 */
public interface ReportDao {
    List<ReportRow> getAidRequestReport(String fromDate, String toDate, String area);
}
