package controller;

import dao.AidRequestDAO;
import dao.CitizenHomeDao;
import model.AidRequest;
import model.Citizen;
import model.CitizenAidRequest;
import model.IconColorUtil;
import view.RequestAid;

import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JToggleButton;
import javax.swing.JRadioButton;
import javax.swing.JOptionPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.BorderFactory;
import javax.swing.border.LineBorder;

import java.awt.Color;
import java.awt.Dimension;
import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RequestAidController {

    private final RequestAid view;
    private final AidRequestDAO dao;

    // These are null when Request Aid is opened alone.
    private Citizen citizen;
    private CitizenHomeDao citizenDao;
    private Runnable goHome;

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

    // Opened from Citizen Home: the request belongs to this citizen.
    public RequestAidController(RequestAid view, Citizen citizen,
            CitizenHomeDao citizenDao, Runnable goHome) {

        this(view);

        this.citizen = citizen;
        this.citizenDao = citizenDao;
        this.goHome = goHome;

        showCitizen();
    }

    private void showCitizen() {

        String name = citizen.fullName().trim();
        String[] parts = name.split("\\s+");
        String initials = parts[0].substring(0, 1);

        if (parts.length > 1) {
            initials += parts[parts.length - 1].substring(0, 1);
        }

        view.getUserNameLabel().setText(name);
        view.getAvatarLabel().setText(initials.toUpperCase());
        view.getRoleLabel().setText(
            citizen.demo() ? "Citizen (Demo)" : "Citizen"
        );
        view.getNotificationBadge().setVisible(false);

        view.getNameField().setText(name);
        view.getNameField().setEditable(false);

        if (citizen.wardNo() != null) {
            view.getLocationField().setText("Ward " + citizen.wardNo());
        }

        // The database has only NORMAL and URGENT.
        view.getLowButton().setVisible(false);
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

        if (citizen != null) {
            submitCitizenRequest(location, description, aidType, priority);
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

    private void submitCitizenRequest(String location, String description,
            String aidType, String priority) {

        int wardNo = findWard(location);

        if (wardNo == 0) {
            showWarning("Please write your ward number from 1 to 13, "
                    + "for example: Ward 5");
            return;
        }

        // Keep the rest of the address for the relief team.
        if (!location.matches("(?i)(ward\\D{0,5})?\\d+")) {
            description = "Location: " + location + ". " + description;
        }

        if (description.length() > 500) {
            showWarning("The description is too long. "
                    + "Please use less than 500 letters.");
            return;
        }

        int people = askPeople();

        if (people == 0) {
            return;
        }

        try {
            boolean saved = citizenDao.addRequest(new CitizenAidRequest(
                    0, citizen.citizenId(), databaseType(aidType), wardNo,
                    people, description, priority.toUpperCase(),
                    "PENDING", null));

            if (!saved) {
                throw new SQLException("The request was not saved.");
            }

        } catch (SQLException e) {
            System.out.println("Error submitting citizen aid request!");
            e.printStackTrace();

            JOptionPane.showMessageDialog(
                view,
                "Could not submit your request. Please check the database connection.",
                "Submission Failed",
                JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        JOptionPane.showMessageDialog(
            view,
            "Your aid request has been submitted successfully!",
            "Request Submitted",
            JOptionPane.INFORMATION_MESSAGE
        );

        goHome.run();
    }

    // Reads 5 from "5", "Ward 5" or "Ram Tole, Ward 5". 0 means not found.
    private int findWard(String location) {

        Matcher ward = Pattern.compile("(?i)ward\\D{0,5}(\\d+)|^(\\d+)$")
                .matcher(location);

        if (!ward.find()) {
            return 0;
        }

        String number = ward.group(1) != null ? ward.group(1) : ward.group(2);

        if (number.length() > 2) {
            return 0;
        }

        int wardNo = Integer.parseInt(number);
        return wardNo >= 1 && wardNo <= 13 ? wardNo : 0;
    }

    // The form has no box for this, so it is asked here. 0 means Cancel.
    private int askPeople() {

        JSpinner people = new JSpinner(
                new SpinnerNumberModel(1, 1, 10000, 1));

        int choice = JOptionPane.showConfirmDialog(
            view,
            new Object[]{"How many people need this help?", people},
            "Number of People",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );

        return choice == JOptionPane.OK_OPTION
                ? (Integer) people.getValue() : 0;
    }

    // Citizen Home and Reports use these names.
    private String databaseType(String aidType) {

        switch (aidType) {
            case "Food":
                return "Food Aid";
            case "Medicine":
                return "Medical Aid";
            default:
                return aidType;
        }
    }

    private void showWarning(String message) {

        JOptionPane.showMessageDialog(
            view,
            message,
            "Missing Information",
            JOptionPane.WARNING_MESSAGE
        );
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
