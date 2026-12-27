package dao;

import java.util.List;
import model.ReportRow;

public interface ReportDao {

    List<ReportRow> getAidRequestReport(
            String fromDate,
            String toDate,
            String area
    );
}
