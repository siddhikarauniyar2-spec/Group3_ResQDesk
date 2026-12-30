package controller;

import dao.CitizenHomeDao;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.*;
import model.*;
import view.HomeCitizen;
import util.RequestReceiptPdf;

public class HomeCitizenController {
    private static final Color GREEN = new Color(24, 94, 60);
    private static final Color GRAY = new Color(98, 110, 101);
    private static final Color RED = new Color(182, 39, 28);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd MMM");
    private static final String[] STAGES = {"PENDING", "APPROVED", "IN_PROGRESS", "COMPLETED"};
    private static final String[] PROGRESS = {"lblPendingProgress", "lblApprovedProgress",
            "lblInProgressBar", "lblCompletedProgress"};
    private static final String[] STAGE_LABELS = {"lblPendingStage", "lblApprovedStage",
            "lblInProgressStage", "lblCompletedStage"};
    private static final String[] ALERT_ROWS = {"lblWeatherAlert", "lblShelterAlert", "lblCompletedAlert"};
    private static final String[] ACTION_BUTTONS = {"btnFilter", "btnNavRequestAid", "btnNavMyRequests",
            "btnNotifications", "btnProfileSettings", "btnRequestAid", "btnMyRequests"};

    private final HomeCitizen view;
    private final CitizenHomeDao dao;
    private final CitizenHomeComponents ui;
    private final CitizenHomeDialogs dialogs;
    private final Integer authenticatedCitizenId;
    private final CitizenNavigation navigation;
    private Citizen citizen;
    private List<AidRequest> requests = List.of();
    private List<CitizenAlert> alerts = List.of();
    private List<CitizenNotification> notifications = List.of();
    private CitizenHomeDialogs.Filters filters = CitizenHomeDialogs.Filters.all();
    private boolean busy;

    private record RequestDetails(AidRequest request, List<AidRequestHistory> history) {}
    private record Dashboard(Citizen citizen, List<AidRequest> requests,
                             List<CitizenAlert> alerts, List<CitizenNotification> notifications) {}

    /** Standalone classroom preview: loads only the explicitly labelled demo citizen. */
    public HomeCitizenController(HomeCitizen view, CitizenHomeDao dao) {
        this(view, dao, null);
    }

    /** Future login integration passes the authenticated citizen's ID, not an arbitrary UI input. */
    public HomeCitizenController(HomeCitizen view, CitizenHomeDao dao, Integer authenticatedCitizenId) {
        this(view, dao, authenticatedCitizenId, null);
    }

    /** Team login supplies the authenticated ID and navigation to the other modules. */
    public HomeCitizenController(HomeCitizen view, CitizenHomeDao dao, Integer authenticatedCitizenId,
                                 CitizenNavigation navigation) {
        this.view = view;
        this.dao = dao;
        this.authenticatedCitizenId = authenticatedCitizenId;
        this.navigation = navigation;
        this.ui = new CitizenHomeComponents(view);
        this.dialogs = new CitizenHomeDialogs(view);
        registerListeners();
        clearDashboard();
        updateControls();
    }

    public void open() {
        view.setLocationRelativeTo(null);
        view.setVisible(true);
        refresh();
    }

    private void registerListeners() {
        ui.action("btnHome", this::goHome);
        ui.action("btnNavRequestAid", this::requestAid);
        ui.action("btnRequestAid", this::requestAid);
        ui.action("btnNavMyRequests", this::openMyRequests);
        ui.action("btnMyRequests", this::openMyRequests);
        ui.action("btnNotifications", this::showNotifications);
        ui.action("btnProfileSettings", this::editProfile);
        ui.action("btnLogout", this::logout);
        ui.action("btnFilter", this::showFilters);
        ui.action("btnViewDetails", this::latestDetails);
        ui.click("pnlRequestAidCard", this::requestAid);
        ui.click("pnlMyRequestsCard", this::openMyRequests);
        ui.click("pnlAlertsCard", this::showAlerts);
        ui.click("pnlEmergencyContactsCard", this::showEmergencyContacts);
        ui.click("lblBellIcon", this::showNotifications);
        ui.click("lblNotificationCount", this::showNotifications);
        ui.click("lblNotificationBadge", this::showNotifications);
        ui.click("lblAvatarInitials", this::editProfile);
        ui.click("lblAvatarBackground", this::editProfile);
        ui.click("lblUserName", this::editProfile);
        ui.click("lblRole", this::editProfile);
        ui.click("lblSearchIcon", this::search);
        for (int i = 0; i < ALERT_ROWS.length; i++) {
            int index = i;
            String prefix = ALERT_ROWS[i];
            ui.click(prefix + "Icon", () -> alertDetails(index));
            ui.click(prefix + "IconBackground", () -> alertDetails(index));
            ui.click(prefix + "Title", () -> alertDetails(index));
            ui.click(prefix + "Time", () -> alertDetails(index));
        }

        JTextField search = ui.field("txtSearch");
        search.addActionListener(e -> search());
        search.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                if ("Search...".equals(search.getText())) search.setText("");
            }
            @Override public void focusLost(FocusEvent e) {
                if (search.getText().isBlank()) search.setText("Search...");
            }
        });
    }

    private boolean ready() {
        if (busy) return false;
        if (citizen == null) { dialogs.info("Citizen data is not loaded. Click Home to refresh."); return false; }
        return true;
    }

    private void updateControls() {
        boolean enabled = !busy && citizen != null;
        for (String name : ACTION_BUTTONS) ui.button(name).setEnabled(enabled);
        ui.button("btnViewDetails").setEnabled(enabled && !requests.isEmpty());
        ui.button("btnViewDetails").setVisible(!requests.isEmpty());
        ui.label("lblViewDetailsBg").setVisible(!requests.isEmpty());
        ui.button("btnHome").setEnabled(!busy);
        ui.button("btnLogout").setEnabled(!busy);
        ui.field("txtSearch").setEnabled(enabled);
        view.setCursor(busy ? java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR)
                : java.awt.Cursor.getDefaultCursor());
    }

    private <T> void work(Callable<T> operation, Consumer<T> finished) {
        if (busy) return;
        busy = true;
        updateControls();
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return operation.call(); }
            @Override protected void done() {
                busy = false;
                updateControls();
                try {
                    T value = get();
                    if (view.isDisplayable()) finished.accept(value);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (cause instanceof IllegalStateException && cause.getMessage() != null
                            && cause.getMessage().contains("DB_PASSWORD")) {
                        dialogs.error("MySQL password is not configured locally. Restart NetBeans after the one-time database setup.");
                    } else if (cause instanceof IllegalStateException && cause.getMessage() != null
                            && (cause.getMessage().contains("Demo citizen")
                            || cause.getMessage().contains("Citizen profile"))) {
                        dialogs.error(cause.getMessage());
                    } else {
                        System.err.println("Citizen data operation failed: " + cause.getClass().getSimpleName());
                        dialogs.error("Unable to complete the operation. Check the MySQL connection and Citizen tables, then try again.");
                    }
                }
            }
        }.execute();
    }

    private Dashboard readDashboard() throws Exception {
        Citizen loaded = (authenticatedCitizenId == null ? dao.findDemoCitizen()
                : dao.findCitizen(authenticatedCitizenId))
                .orElseThrow(() -> new IllegalStateException(authenticatedCitizenId == null
                        ? "Demo citizen was not found. Run citizen_home_demo.sql first."
                        : "Citizen profile was not found."));
        return new Dashboard(loaded, dao.findRequests(loaded.citizenId()),
                dao.findAlerts(loaded), dao.findNotifications(loaded));
    }

    private void refresh() {
        work(this::readDashboard, data -> {
            citizen = data.citizen();
            requests = List.copyOf(data.requests());
            alerts = List.copyOf(data.alerts());
            notifications = List.copyOf(data.notifications());
            render();
            updateControls();
        });
    }

    private void goHome() {
        filters = CitizenHomeDialogs.Filters.all();
        ui.field("txtSearch").setText("Search...");
        refresh();
    }

    private void text(String name, String value) {
        JLabel label = ui.label(name);
        String actual = value == null ? "" : value;
        FontMetrics fm = label.getFontMetrics(label.getFont());
        int width = label.getWidth();
        String visible = actual;
        if (width > 0 && fm.stringWidth(actual) > width) {
            while (!visible.isEmpty() && fm.stringWidth(visible + "...") > width) {
                visible = visible.substring(0, visible.length() - 1);
            }
            visible += "...";
        }
        label.setText(visible);
        label.setToolTipText(actual.isBlank() ? null : actual);
    }

    private ImageIcon icon(String file) {
        return new ImageIcon(view.getClass().getResource("/images/" + file));
    }

    private void clearDashboard() {
        text("lblUserName", "Citizen");
        text("lblRole", "Connecting...");
        text("lblAvatarInitials", "--");
        showBadge(0);
        renderLatest(null);
        renderAlerts(List.of());
    }

    private void render() {
        text("lblUserName", citizen.demo() ? citizen.fullName().replace(" (Demo)", "") : citizen.fullName());
        text("lblRole", citizen.demo() ? "Citizen (Demo)" : "Citizen");
        ui.label("lblAlertsTitle").setToolTipText(citizen.wardNo() == null ? "General and personal alerts" : "Ward " + citizen.wardNo() + ", general and personal alerts");
        text("lblAvatarInitials", initials(citizen.fullName()));
        showBadge(notifications.stream().filter(n -> n.readAt() == null).count());
        renderLatest(requests.isEmpty() ? null : requests.get(0));
        renderAlerts(alerts);
    }

    private String initials(String name) {
        String clean = name.replace("(Demo)", "").trim();
        String[] words = clean.split("\\s+");
        if (words.length == 0 || words[0].isBlank()) return "--";
        return (words[0].substring(0, 1) + (words.length > 1
                ? words[words.length - 1].substring(0, 1) : "")).toUpperCase(Locale.ROOT);
    }

    private void showBadge(long unread) {
        ui.label("lblNotificationCount").setVisible(unread > 0);
        ui.label("lblNotificationBadge").setVisible(unread > 0);
        text("lblNotificationCount", unread > 9 ? "9+" : Long.toString(unread));
        ui.label("lblNotificationCount").setToolTipText(unread + " unread notifications");
        ui.label("lblBellIcon").setToolTipText(unread + " unread notifications");
    }

    private void renderLatest(AidRequest request) {
        boolean urgent = request != null && "URGENT".equals(request.urgency());
        ui.label("lblUrgent").setVisible(urgent);
        ui.label("lblUrgentBackground").setVisible(urgent);
        int activeStage = -1;
        if (request != null) {
            text("lblRequestReference", request.requestType() + " . " + CitizenHomeDialogs.reference(request.requestId()));
            text("lblRequestMetadata", "Submitted " + request.submittedAt().format(SHORT_DATE) + " . Ward "
                    + request.wardNo() + " . " + request.peopleCount() + (request.peopleCount() == 1 ? " person" : " people"));
            for (int i = 0; i < STAGES.length; i++) if (STAGES[i].equals(request.status())) activeStage = i;
            String message = switch (request.status()) {
                case "PENDING" -> "Your request is waiting for review by a coordinator.";
                case "APPROVED" -> "Your request has been approved.";
                case "IN_PROGRESS" -> "Your request is currently in progress.";
                case "COMPLETED" -> "Your request has been marked as completed.";
                default -> "Request status is not available.";
            };
            text("lblRequestHelp", message);
        } else {
            text("lblRequestReference", "No aid request yet");
            text("lblRequestMetadata", "Use Request Aid to create a new request.");
            text("lblRequestHelp", "Your latest request progress will appear here.");
        }
        for (int i = 0; i < STAGES.length; i++) {
            ui.label(PROGRESS[i]).setIcon(icon(i <= activeStage
                    ? "citizen-progress-active.png" : "citizen-progress-neutral.png"));
            ui.label(STAGE_LABELS[i]).setForeground(i <= activeStage ? GREEN : GRAY);
        }
    }

    private void renderAlerts(List<CitizenAlert> list) {
        for (int i = 0; i < ALERT_ROWS.length; i++) {
            String prefix = ALERT_ROWS[i];
            boolean present = i < list.size();
            ui.label(prefix + "Icon").setVisible(present);
            ui.label(prefix + "IconBackground").setVisible(present);
            ui.label(prefix + "Title").setVisible(present || i == 0);
            ui.label(prefix + "Time").setVisible(present);
            if (present) {
                CitizenAlert alert = list.get(i);
                text(prefix + "Title", alert.title());
                ui.label(prefix + "Title").setToolTipText(alert.title() + (alert.wardNo() == null ? "" : " (Ward " + alert.wardNo() + ")"));
                text(prefix + "Time", relativeTime(alert.createdAt()));
                String file = switch (alert.alertType()) {
                    case "WEATHER" -> "citizen-alert-warning.png";
                    case "SHELTER" -> "citizen-alert-shelter.png";
                    case "REQUEST" -> "citizen-alert-check.png";
                    default -> "citizen-alert-bell.png";
                };
                boolean warning = "WARNING".equals(alert.severity()) || "CRITICAL".equals(alert.severity());
                ui.label(prefix + "Icon").setIcon(icon(file));
                ui.label(prefix + "IconBackground").setIcon(icon(warning
                        ? "citizen-alert-circle.png" : "citizen-circle.png"));
                ui.label(prefix + "Title").setForeground(warning ? RED : GRAY);
            } else {
                text(prefix + "Title", i == 0 ? "No alerts available" : "");
                ui.label(prefix + "Title").setForeground(GRAY);
                text(prefix + "Time", "");
            }
        }
        ui.label("lblWeatherAlertSeparator").setVisible(list.size() > 1);
        ui.label("lblShelterAlertSeparator").setVisible(list.size() > 2);
    }

    private String relativeTime(LocalDateTime date) {
        long minutes = Math.max(0, Duration.between(date, LocalDateTime.now()).toMinutes());
        if (minutes < 1) return "Just now";
        if (minutes < 60) return minutes + (minutes == 1 ? " minute ago" : " minutes ago");
        long hours = minutes / 60;
        if (hours < 24) return hours + (hours == 1 ? " hour ago" : " hours ago");
        long days = hours / 24;
        return days + (days == 1 ? " day ago" : " days ago");
    }

    private void navigate(CitizenNavigation.Destination destination) {
        if (!ready()) return;
        if (navigation == null) {
            dialogs.info(destination.label() + " will be available after the team module is connected.");
            return;
        }
        navigation.open(destination, citizen);
    }

    private void requestAid() {
        navigate(CitizenNavigation.Destination.REQUEST_AID);
    }
    private boolean matchesFilters(AidRequest request) {
        return ("All".equals(filters.status()) || request.status().equals(filters.status()))
                && ("All".equals(filters.urgency()) || request.urgency().equals(filters.urgency()))
                && ("All".equals(filters.type()) || request.requestType().equalsIgnoreCase(filters.type()));
    }

    private void openMyRequests() {
        navigate(CitizenNavigation.Destination.MY_REQUESTS);
    }

    private void showFilteredRequests() {
        if (!ready()) return;
        work(() -> dao.findRequests(citizen.citizenId()), data -> {
            requests = List.copyOf(data); renderLatest(requests.isEmpty() ? null : requests.get(0));
            updateControls();
            dialogs.requests(requests.stream().filter(this::matchesFilters).toList(), this::openRequestDetails);
        });
    }

    private void latestDetails() {
        if (!ready()) return;
        if (requests.isEmpty()) { dialogs.info("No aid request yet."); return; }
        openRequestDetails(requests.get(0));
    }

    private void openRequestDetails(AidRequest selected) {
        if (!ready()) return;
        Citizen owner = citizen;
        int requestId = selected.requestId();
        work(() -> {
            AidRequest current = dao.findRequests(owner.citizenId()).stream()
                    .filter(r -> r.requestId() == requestId).findFirst()
                    .orElseThrow(() -> new IllegalStateException("Request was not found."));
            return new RequestDetails(current, dao.findRequestHistory(owner.citizenId(), requestId));
        }, data -> {
            if (!dialogs.requestDetails(data.request(), data.history())) return;
            CitizenHomeDialogs.ReceiptTarget destination = dialogs.chooseReceipt(requestId);
            if (destination == null) return;
            work(() -> {
                RequestReceiptPdf.save(destination.file(), owner, data.request(), destination.overwrite());
                return destination.file();
            }, file -> dialogs.info("PDF receipt saved to:\n" + file));
        });
    }

    private void showFilters() {
        if (!ready()) return;
        CitizenHomeDialogs.Filters selected = dialogs.filters(filters);
        if (selected != null) { filters = selected; showFilteredRequests(); }
    }

    private boolean contains(String content, String term) {
        return content != null && content.toLowerCase(Locale.ROOT).contains(term);
    }

    private void search() {
        if (!ready()) return;
        String input = ui.field("txtSearch").getText().trim();
        String term = "Search...".equals(input) ? "" : input.toLowerCase(Locale.ROOT);
        work(this::readDashboard, data -> {
            citizen = data.citizen(); requests = List.copyOf(data.requests()); alerts = List.copyOf(data.alerts());
            notifications = List.copyOf(data.notifications()); render(); updateControls();
            List<AidRequest> foundRequests = requests.stream().filter(r ->
                    contains(CitizenHomeDialogs.reference(r.requestId()), term)
                    || contains(r.requestType(), term) || contains("Ward " + r.wardNo(), term)
                    || contains(CitizenHomeDialogs.status(r.status()), term) || contains(r.urgency(), term)
                    || contains(r.description(), term)).toList();
            List<CitizenAlert> foundAlerts = alerts.stream().filter(a -> contains(a.title(), term)
                    || contains(a.message(), term) || contains(a.alertType(), term)
                    || (a.wardNo() != null && contains("Ward " + a.wardNo(), term))).toList();
            dialogs.search(foundRequests, foundAlerts, this::openRequestDetails);
        });
    }

    private void showAlerts() {
        if (!ready()) return;
        work(() -> dao.findAlerts(citizen), data -> { alerts = List.copyOf(data); renderAlerts(alerts); dialogs.alerts(alerts); });
    }

    private void alertDetails(int index) {
        if (!ready()) return;
        if (index >= 0 && index < alerts.size()) dialogs.alertDetails(alerts.get(index));
        else showAlerts();
    }

    private void showNotifications() {
        if (!ready()) return;
        work(() -> dao.findNotifications(citizen), data -> {
            notifications = List.copyOf(data);
            showBadge(notifications.stream().filter(n -> n.readAt() == null).count());
            CitizenHomeDialogs.NotificationAction action = dialogs.notifications(notifications);
            Citizen owner = citizen;
            if (action.markAll()) {
                work(() -> dao.markNotificationsRead(owner), count -> refresh());
            } else if (action.alertId() != null) {
                work(() -> dao.markNotificationRead(owner, action.alertId()), count -> refresh());
            }
        });
    }

    private void editProfile() {
        navigate(CitizenNavigation.Destination.PROFILE_SETTINGS);
    }
    private void showEmergencyContacts() {
        if (!ready()) return;
        work(() -> dao.findEmergencyContacts(citizen.wardNo()), dialogs::emergencyContacts);
    }

    /** Log Out must work even when the citizen could not be loaded. */
    private void logout() {
        if (busy) return;
        if (navigation == null) {
            dialogs.info("Log Out will be available after the team module is connected.");
            return;
        }
        navigation.open(CitizenNavigation.Destination.LOGOUT, citizen);
    }
}
