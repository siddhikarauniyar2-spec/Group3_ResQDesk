package controller;

import dao.AidRequestDAO;
import model.AidRequest;
import model.IconColorUtil;
import view.RequestAid;

import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JToggleButton;
import javax.swing.JRadioButton;
import javax.swing.JOptionPane;
import javax.swing.BorderFactory;
import javax.swing.border.LineBorder;

import java.awt.Color;
import java.awt.Dimension;

public class RequestAidController {

    private final RequestAid view;
    private final AidRequestDAO dao;

    private Icon[] originalAidIcons;

    private final ButtonGroup aidGroup = new ButtonGroup();
    private final ButtonGroup priorityGroup = new ButtonGroup();

    public RequestAidController(RequestAid view) {

        this.view = view;
        this.dao = new AidRequestDAO();

        setupAidButtons();
        setupPriorityButtons();
        setupSubmitButton();
    }

    // Rounded priority button styling
    private void makeRounded(JRadioButton button, Color color) {

        // Keep Swing's original radio button UI
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setFocusPainted(false);
        button.setBorderPainted(true);

        button.setBackground(color);
        button.setForeground(Color.BLACK);

        button.setHorizontalAlignment(JRadioButton.CENTER);

        button.setBorder(
    BorderFactory.createCompoundBorder(
        new LineBorder(color, 1, true),
        BorderFactory.createEmptyBorder(2, 5, 2, 5)
    )
        );

        button.setPreferredSize(null);
        button.setMinimumSize(null);
    }

    // Aid Type buttons
    private void setupAidButtons() {

        JToggleButton[] buttons = {
            view.getFoodButton(),
            view.getWaterButton(),
            view.getMedicineButton(),
            view.getShelterButton(),
            view.getOtherButton()
        };

        originalAidIcons = new Icon[buttons.length];

        for (int i = 0; i < buttons.length; i++) {

            aidGroup.add(buttons[i]);

            originalAidIcons[i] = buttons[i].getIcon();

            buttons[i].addActionListener(
                e -> updateAidButtonColors()
            );
        }

        updateAidButtonColors();
    }

    private void updateAidButtonColors() {

        Color selectedBackground = Color.decode("#D5E8C5");
        Color normalBackground = Color.WHITE;

        Color selectedForeground = Color.decode("#185E3C");
        Color normalForeground = Color.BLACK;

        Color selectedIconColor = Color.decode("#1E692D");
        Color normalIconColor = Color.decode("#647069");

        JToggleButton[] buttons = {
            view.getFoodButton(),
            view.getWaterButton(),
            view.getMedicineButton(),
            view.getShelterButton(),
            view.getOtherButton()
        };

        for (int i = 0; i < buttons.length; i++) {

            JToggleButton button = buttons[i];

            button.setOpaque(true);
            button.setContentAreaFilled(true);

            if (button.isSelected()) {

                button.setBackground(selectedBackground);
                button.setForeground(selectedForeground);

                if (originalAidIcons[i] != null) {
                    button.setIcon(
                        IconColorUtil.makeColored(
                            originalAidIcons[i],
                            selectedIconColor
                        )
                    );
                }

            } else {

                button.setBackground(normalBackground);
                button.setForeground(normalForeground);

                if (originalAidIcons[i] != null) {
                    button.setIcon(
                        IconColorUtil.makeColored(
                            originalAidIcons[i],
                            normalIconColor
                        )
                    );
                }
            }
        }
    }

    // Priority buttons
    private void setupPriorityButtons() {

        JRadioButton[] priorityButtons = {
            view.getUrgentButton(),
            view.getNormalButton(),
            view.getLowButton()
        };

        String[] priorityNames = {
            "Urgent",
            "Normal",
            "Low"
        };

        Color[] priorityColors = {
            new Color(253, 228, 222),
            new Color(254, 240, 205),
            new Color(222, 243, 222)
        };

        for (int i = 0; i < priorityButtons.length; i++) {

            JRadioButton button = priorityButtons[i];

            priorityGroup.add(button);

            button.setText(priorityNames[i]);

            makeRounded(button, priorityColors[i]);
        }
    }

    // Submit button
    private void setupSubmitButton() {

        view.getSubmitButton().addActionListener(
            e -> submitRequest()
        );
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

            aidGroup.clearSelection();
            priorityGroup.clearSelection();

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
