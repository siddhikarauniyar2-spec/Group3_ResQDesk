package controller;

import model.PillRenderer;
import view.ShelterManagement;

public class ShelterController {

    private final ShelterManagement view;

    public ShelterController(ShelterManagement view) {
        this.view = view;
        view.tblShelterList.getColumnModel().getColumn(4).setCellRenderer(new PillRenderer());
    }

    public static void main(String[] args) {
        ShelterManagement view = new ShelterManagement();
        new ShelterController(view);
        view.setVisible(true);
    }
}