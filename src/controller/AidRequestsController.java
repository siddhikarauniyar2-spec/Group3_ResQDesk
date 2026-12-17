package controller;

import model.PillRenderer;
import view.AidRequestManagement;

public class AidRequestsController {

    private final AidRequestManagement view;

    public AidRequestsController(AidRequestManagement view) {
        this.view = view;
        view.tblAidRequests.getColumnModel().getColumn(3).setCellRenderer(new PillRenderer());
        view.tblAidRequests.getColumnModel().getColumn(4).setCellRenderer(new PillRenderer());
    }
        public static void main(String[] args) {
        AidRequestManagement view = new AidRequestManagement();
        new AidRequestsController(view);
        view.setVisible(true);
    }
}