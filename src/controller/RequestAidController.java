package controller;

import dao.AidRequestDAO;
import model.AidRequest;
import view.RequestAid;

import javax.swing.ButtonGroup;
import javax.swing.JOptionPane;
import java.awt.Color;

public class RequestAidController {

    private final RequestAid view;
    private final AidRequestDAO dao;

    public RequestAidController(RequestAid view) {

        this.view = view;
        this.dao = new AidRequestDAO();

        setupAidButtons();
        setupPriorityButtons();
        setupSubmitButton();
    }

    // Only one aid type can be selected
    private void setupAidButtons() {

        ButtonGroup aidGroup = new ButtonGroup();

        aidGroup.add(view.getFoodButton());
        aidGroup.add(view.getWaterButton());
        aidGroup.add(view.getMedicineButton());
        aidGroup.add(view.getShelterButton());
        aidGroup.add(view.getOtherButton());

        view.getFoodButton().addActionListener(e -> updateAidButtonColors());
        view.getWaterButton().addActionListener(e -> updateAidButtonColors());
        view.getMedicineButton().addActionListener(e -> updateAidButtonColors());
        view.getShelterButton().addActionListener(e -> updateAidButtonColors());
        view.getOtherButton().addActionListener(e -> updateAidButtonColors());

        updateAidButtonColors();
    }

    private void updateAidButtonColors() {

        Color selected = new Color(24, 94, 60);
        Color normal = Color.WHITE;

        view.getFoodButton().setOpaque(true);
        view.getWaterButton().setOpaque(true);
        view.getMedicineButton().setOpaque(true);
        view.getShelterButton().setOpaque(true);
        view.getOtherButton().setOpaque(true);

        view.getFoodButton().setBackground(
                view.getFoodButton().isSelected() ? selected : normal);
        view.getWaterButton().setBackground(
                view.getWaterButton().isSelected() ? selected : normal);
        view.getMedicineButton().setBackground(
                view.getMedicineButton().isSelected() ? selected : normal);
        view.getShelterButton().setBackground(
                view.getShelterButton().isSelected() ? selected : normal);
        view.getOtherButton().setBackground(
                view.getOtherButton().isSelected() ? selected : normal);
    }

    // Only one priority can be selected
    private void setupPriorityButtons() {

        ButtonGroup priorityGroup = new ButtonGroup();

        priorityGroup.add(view.getUrgentButton());
        priorityGroup.add(view.getNormalButton());
        priorityGroup.add(view.getLowButton());

        view.getUrgentButton().setOpaque(true);
        view.getNormalButton().setOpaque(true);
        view.getLowButton().setOpaque(true);

        view.getUrgentButton().setContentAreaFilled(true);
        view.getNormalButton().setContentAreaFilled(true);
        view.getLowButton().setContentAreaFilled(true);

        view.getUrgentButton().setBackground(new Color(253, 228, 222));
        view.getNormalButton().setBackground(new Color(254, 240, 205));
        view.getLowButton().setBackground(new Color(222, 243, 222));
    }

    private void setupSubmitButton() {
        view.getSubmitButton().addActionListener(e -> submitRequest());
    }

    private void submitRequest() {

        String name = view.getNameField().getText().trim();
        String location = view.getLocationField().getText().trim();
        String description = view.getDescriptionArea().getText().trim();

        String aidType = getSelectedAidType();
        String priority = getSelectedPriority();

        if (name.isEmpty() || location.isEmpty()
                || description.isEmpty()
                || aidType == null || priority == null) {

            JOptionPane.showMessageDialog(
                    view,
                    "Please complete all required fields.",
                    "Missing Information",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        AidRequest request = new AidRequest();

        request.setRequesterName(name);
        request.setEmail("");
        request.setLocation(location);
        request.setAidType(aidType);
        request.setPriority(priority);
        request.setDescription(description);
        request.setStatus("Pending");

        boolean success = dao.addCitizenRequest(request);

        if (success) {

            JOptionPane.showMessageDialog(
                    view,
                    "Your aid request has been submitted successfully!",
                    "Request Submitted",
                    JOptionPane.INFORMATION_MESSAGE
            );

            view.getNameField().setText("");
            view.getLocationField().setText("");
            view.getDescriptionArea().setText("");

            view.getFoodButton().setSelected(false);
            view.getWaterButton().setSelected(false);
            view.getMedicineButton().setSelected(false);
            view.getShelterButton().setSelected(false);
            view.getOtherButton().setSelected(false);

            view.getUrgentButton().setSelected(false);
            view.getNormalButton().setSelected(false);
            view.getLowButton().setSelected(false);

            updateAidButtonColors();

        } else {

            JOptionPane.showMessageDialog(
                    view,
                    "Could not submit your request. Please check the database connection.",
                    "Submission Failed",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private String getSelectedAidType() {

        if (view.getFoodButton().isSelected()) return "Food";
        if (view.getWaterButton().isSelected()) return "Water";
        if (view.getMedicineButton().isSelected()) return "Medicine";
        if (view.getShelterButton().isSelected()) return "Shelter";
        if (view.getOtherButton().isSelected()) return "Other";

        return null;
    }

    private String getSelectedPriority() {

        if (view.getUrgentButton().isSelected()) return "Urgent";
        if (view.getNormalButton().isSelected()) return "Normal";
        if (view.getLowButton().isSelected()) return "Low";

        return null;
    }
}
