package controller;

import dao.DonationDao;
import dao.DonationDaoImpl;
import database.MySqlConnection;
import java.awt.Component;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import model.DonationAllocation;
import model.DonationRecord;
import view.Donation;

public class DonationController {
    private final Donation view;
    private DonationDao dao;
    private List<DonationRecord> donations = new ArrayList<>();
    private List<DonationAllocation> allocations = new ArrayList<>();
    private final List<DonationRecord> visibleRows = new ArrayList<>();
    private boolean busy;
    private boolean syncingSearch;

    public DonationController(Donation view) {
        this.view = view;
        view.addSaveListener(new SaveListener());
        view.addClearListener(e -> clearForm());
        view.addAllocateListener(new AllocateListener());
        view.addDistributedListener(new DistributedListener());
        view.addRefreshListener(e -> refresh());
        view.addTypeListener(e -> updateType());
        view.addCalendarListener(new CalendarListener());
        view.addPaymentQrListener(new PaymentQrListener());
        view.addFilterListener(e -> render());
        view.addSearchListener(new SearchListener(false));
        view.addHeaderSearchListener(new SearchListener(true));
        view.addHeaderFilterListener(e -> {
            view.getFilterTypeBox().requestFocusInWindow();
            view.getFilterTypeBox().showPopup();
        });
        view.addDonationNavigationListener(e -> refresh());
        view.addPageListener(e -> showPage(e.getActionCommand()));
        view.addBellListener(e -> showPage("Notifications"));
        view.addProfileListener(e -> showPage("Profile & Settings"));
        view.addLogoutListener(e -> logout());
    }

    public void open() {
        view.getAllocatedToBox().setEditable(false);
        prepareTable();
        // The real name and unread notifications come from the team login after the merge.
        view.getUsernameLabel().setText("Coordinator");
        view.getRoleLabel().setText("Not logged in");
        view.getNotificationBadge().setVisible(false);
        clearForm();
        view.setVisible(true);
        dao = new DonationDaoImpl(new MySqlConnection());
        refresh();
    }

    public void close() {
        view.dispose();
    }

    /** The other pages belong to teammates and are connected when the team merges. */
    private void showPage(String page) {
        JOptionPane.showMessageDialog(view, page.trim() + " will open here after the team's screens are merged.");
    }

    private void logout() {
        int answer = JOptionPane.showConfirmDialog(view, "Do you want to log out?", "Log Out", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) close();
    }

    private void prepareTable() {
        // Nirmala UI comes with Windows and shows both English and Nepali letters.
        useNepaliFont(view.getDonationsTable());
        useNepaliFont(view.getDonorNameField());
        useNepaliFont(view.getItemNameField());
        useNepaliFont(view.getNotesArea());
        useNepaliFont(view.getSearchDonationField());
        useNepaliFont(view.getHeaderSearchField());
        int[] widths = {115, 85, 70, 105, 80, 155};
        for (int i = 0; i < widths.length; i++) {
            view.getDonationsTable().getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        // Point at a cell to read text that is too long for its column.
        view.getDonationsTable().setDefaultRenderer(String.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean selected, boolean focus, int row, int column) {
                setToolTipText(value == null ? null : value.toString());
                return super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            }
        });
    }

    private void useNepaliFont(JComponent component) {
        Font font = component.getFont();
        component.setFont(new Font("Nirmala UI", font.getStyle(), font.getSize()));
    }

    private boolean isCash(DonationRecord d) {
        return "Cash".equals(d.getDonationType());
    }

    private BigDecimal received(DonationRecord d) {
        return isCash(d) ? d.getCashAmount() : d.getQuantity();
    }

    private List<DonationAllocation> allocationsFor(DonationRecord d) {
        return allocations.stream().filter(a -> a.getDonationId() == d.getDonationId()).toList();
    }

    private BigDecimal sum(DonationRecord d, boolean distributedOnly) {
        return allocationsFor(d).stream()
                .filter(a -> !distributedOnly || "DISTRIBUTED".equals(a.getAllocationStatus()))
                .map(a -> isCash(d) ? a.getCashAmount() : a.getQuantity())
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String amountText(DonationRecord d, BigDecimal amount) {
        return isCash(d) ? "NPR " + amount.setScale(2).toPlainString()
                : amount.stripTrailingZeros().toPlainString() + " " + d.getUnit();
    }

    private void setBusy(boolean value) {
        busy = value;
        view.getSaveButton().setEnabled(!busy);
        view.getAllocateButton().setEnabled(!busy);
        view.getDistributedButton().setEnabled(!busy);
        view.getRefreshButton().setEnabled(!busy);
        view.getPaymentQrButton().setEnabled(!busy && "Cash".equals(view.getDonationTypeBox().getSelectedItem()));
    }

    private void refresh() {
        if (busy || dao == null) return;
        setBusy(true);
        new SwingWorker<Snapshot, Void>() {
            @Override protected Snapshot doInBackground() throws Exception {
                return new Snapshot(dao.getAll(), dao.getAllocations());
            }

            @Override protected void done() {
                try {
                    Snapshot result = get();
                    donations = result.donations();
                    allocations = result.allocations();
                    render();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    databaseError(e.getCause());
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private record Snapshot(List<DonationRecord> donations, List<DonationAllocation> allocations) {}

    private void render() {
        String search = view.getSearchDonationField().getText().trim().toLowerCase(Locale.ROOT);
        String filterType = String.valueOf(view.getFilterTypeBox().getSelectedItem());
        String filterStatus = String.valueOf(view.getFilterStatusBox().getSelectedItem());
        DefaultTableModel model = (DefaultTableModel) view.getDonationsTable().getModel();
        model.setRowCount(0);
        visibleRows.clear();

        for (DonationRecord d : donations) {
            boolean allocated = !allocationsFor(d).isEmpty();
            String destination = allocated ? String.join(", ", allocationsFor(d).stream()
                    .map(DonationAllocation::getAllocatedTo).distinct().toList()) : "Unallocated";
            if (!filterType.equals("All types") && !filterType.equals(d.getDonationType())) continue;
            if (filterStatus.equals("Allocated") && !allocated) continue;
            BigDecimal left = received(d).subtract(sum(d, false));
            if (filterStatus.equals("Unallocated") && left.signum() <= 0) continue;
            String item = isCash(d) ? "Cash" : d.getItemName();
            String searchable = (d.getDonorName() + " " + Objects.toString(d.getDonorContact(), "") + " " + item + " " + destination).toLowerCase(Locale.ROOT);
            if (!searchable.contains(search)) continue;
            visibleRows.add(d);
            model.addRow(new Object[]{d.getDonorName(), Objects.toString(d.getDonorContact(), "-"), item, amountText(d, received(d)), d.getDonationDate().toString(),
                allocated && left.signum() > 0 ? destination + " (" + amountText(d, left) + " left)" : destination});
        }
        long fullyDistributed = donations.stream().filter(d -> sum(d, true).compareTo(received(d)) >= 0).count();
        view.getReceivedLabel().setText(String.valueOf(donations.size()));
        view.getDistributedLabel().setText(String.valueOf(fullyDistributed));
        view.getRemainingLabel().setText(String.valueOf(donations.size() - fullyDistributed));
        view.getTableFooter().setText(visibleRows.size() + " of " + donations.size() + " records");
    }

    private void updateType() {
        boolean cash = "Cash".equals(view.getDonationTypeBox().getSelectedItem());
        view.getItemNameField().setEnabled(!cash);
        view.getUnitField().setEnabled(!cash);
        view.getAmountField().setToolTipText(cash ? "Cash amount in NPR" : "Quantity of goods");
        view.getPaymentQrButton().setEnabled(cash && !busy);
        if (cash) {
            view.getItemNameField().setText("");
            view.getUnitField().setText("");
        }
    }

    private void clearForm() {
        view.getDonorNameField().setText("");
        view.getDonorContactField().setText("");
        view.getDonationTypeBox().setSelectedItem("Goods");
        view.getItemNameField().setText("");
        view.getUnitField().setText("");
        view.getAmountField().setText("");
        view.getDonationDateField().setText(LocalDate.now().toString());
        view.getAllocatedToBox().setSelectedItem("Unallocated");
        view.getNotesArea().setText("");
        updateType();
    }

    private String required(String text, String name, int max) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) throw new IllegalArgumentException(name + " is required.");
        if (value.length() > max) throw new IllegalArgumentException(name + " is too long (maximum " + max + " characters).");
        return value;
    }

    private BigDecimal positiveAmount(String text, boolean cash) {
        try {
            BigDecimal amount = new BigDecimal(text.trim());
            int scale = cash ? 2 : 3;
            BigDecimal limit = BigDecimal.TEN.pow(14 - scale);
            if (amount.compareTo(limit) >= 0) {
                throw new IllegalArgumentException("The amount is too large. It must be less than " + String.format(Locale.ENGLISH, "%,.0f", limit) + ".");
            }
            if (amount.signum() <= 0 || amount.stripTrailingZeros().scale() > scale) {
                throw new IllegalArgumentException("Enter a positive amount with up to " + scale + " decimal places.");
            }
            return amount.setScale(scale);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a valid numeric amount.");
        }
    }

    private LocalDate readDate(String text) {
        try {
            LocalDate date = LocalDate.parse(text.trim());
            if (date.isAfter(LocalDate.now())) throw new IllegalArgumentException("Donation date cannot be in the future.");
            return date;
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Use the date format YYYY-MM-DD.");
        }
    }

    private DonationRecord selected() {
        int row = view.getDonationsTable().getSelectedRow();
        if (row < 0) throw new IllegalArgumentException("Select a donation in the table first.");
        return visibleRows.get(view.getDonationsTable().convertRowIndexToModel(row));
    }

    private void warning(String message) {
        JOptionPane.showMessageDialog(view, message, "Check donation details", JOptionPane.WARNING_MESSAGE);
    }

    private void databaseError(Throwable e) {
        JOptionPane.showMessageDialog(view, e == null ? "Database operation failed." : e.getMessage(),
                "Donation database error", JOptionPane.ERROR_MESSAGE);
    }

    @FunctionalInterface
    private interface WriteAction {
        boolean run() throws Exception;
    }

    private void write(WriteAction action, String message, boolean clear) {
        if (busy || dao == null) return;
        setBusy(true);
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() throws Exception { return action.run(); }

            @Override protected void done() {
                boolean ok = false;
                try {
                    ok = get();
                    if (ok) {
                        if (clear) clearForm();
                        JOptionPane.showMessageDialog(view, message);
                    } else {
                        warning("Nothing was saved. Please refresh and try again.");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    databaseError(e.getCause());
                } finally {
                    setBusy(false);
                }
                if (ok) refresh();
            }
        }.execute();
    }

    class CalendarListener implements ActionListener {
        @Override public void actionPerformed(ActionEvent e) {
            LocalDate initial;
            try {
                initial = LocalDate.parse(view.getDonationDateField().getText().trim());
            } catch (DateTimeParseException ex) {
                initial = LocalDate.now();
            }
            LocalDate chosen = DonationDatePicker.chooseDate(view, initial);
            if (chosen != null) view.getDonationDateField().setText(chosen.toString());
        }
    }

    static boolean isValidDonorContact(String number) {
        return number != null && number.matches("(?:97|98)[0-9]{8}");
    }

    class PaymentQrListener implements ActionListener {
        @Override public void actionPerformed(ActionEvent event) {
            if (!"Cash".equals(view.getDonationTypeBox().getSelectedItem())) {
                warning("Choose Cash for digital payment.");
                return;
            }
            Object choice = view.getAllocatedToBox().getSelectedItem();
            DonationPaymentQr.show(view, choice == null ? null : choice.toString());
        }
    }

    class SaveListener implements ActionListener {
        @Override public void actionPerformed(ActionEvent e) {
            try {
                String donor = required(view.getDonorNameField().getText(), "Donor full name", 150);
                if (donor.codePoints().noneMatch(Character::isLetter)) {
                    throw new IllegalArgumentException("Donor full name must contain letters, not only numbers.");
                }
                String contact = view.getDonorContactField().getText().trim();
                if (!isValidDonorContact(contact)) {
                    view.getDonorContactField().requestFocusInWindow();
                    throw new IllegalArgumentException("Contact number must be exactly 10 digits and start with 97 or 98.");
                }
                String type = String.valueOf(view.getDonationTypeBox().getSelectedItem());
                boolean cash = "Cash".equals(type);
                String item = cash ? null : required(view.getItemNameField().getText(), "Item name", 150);
                String unit = cash ? null : required(view.getUnitField().getText(), "Unit (kg, L or pcs)", 30);
                BigDecimal amount = positiveAmount(view.getAmountField().getText(), cash);
                LocalDate date = readDate(view.getDonationDateField().getText());
                String notes = view.getNotesArea().getText().trim();
                if (notes.length() > 500) throw new IllegalArgumentException("Notes can contain up to 500 characters.");
                DonationRecord donation = new DonationRecord(donor, type, item, unit,
                        cash ? null : amount, cash ? amount : null, date, notes.isEmpty() ? null : notes);
                donation.setDonorContact(contact);

                Object chosen = view.getAllocatedToBox().getSelectedItem();
                String destination = chosen == null ? "" : chosen.toString().trim();
                DonationAllocation allocation = destination.isBlank() || destination.equalsIgnoreCase("Unallocated")
                        ? null : new DonationAllocation(0, required(destination, "Allocated to", 150),
                        cash ? null : amount, cash ? amount : null, LocalDate.now(), "ALLOCATED", null);
                write(() -> dao.save(donation, allocation), "Donation saved successfully.", true);
            } catch (IllegalArgumentException ex) {
                warning(ex.getMessage());
            }
        }
    }

    class AllocateListener implements ActionListener {
        @Override public void actionPerformed(ActionEvent e) {
            try {
                DonationRecord donation = selected();
                BigDecimal available = received(donation).subtract(sum(donation, false));
                if (available.signum() <= 0) {
                    warning("This donation is already fully allocated.");
                    return;
                }
                String[] wardOptions = java.util.stream.IntStream.rangeClosed(1, 13)
                        .mapToObj(number -> "Ward " + number).toArray(String[]::new);
                Object selectedWard = JOptionPane.showInputDialog(view, "Choose the ward receiving this donation:",
                        "Allocate Donation", JOptionPane.QUESTION_MESSAGE, null, wardOptions, wardOptions[0]);
                if (selectedWard == null) return;
                String destination = selectedWard.toString();
                String value = JOptionPane.showInputDialog(view,
                        "Available: " + amountText(donation, available) + "\nEnter amount to allocate:",
                        available.stripTrailingZeros().toPlainString());
                if (value == null) return;
                BigDecimal amount = positiveAmount(value, isCash(donation));
                if (amount.compareTo(available) > 0) throw new IllegalArgumentException("Amount exceeds what remains unallocated.");
                DonationAllocation allocation = new DonationAllocation(donation.getDonationId(), destination,
                        isCash(donation) ? null : amount, isCash(donation) ? amount : null,
                        LocalDate.now(), "ALLOCATED", null);
                write(() -> dao.allocate(allocation), "Donation allocated successfully.", false);
            } catch (IllegalArgumentException ex) {
                warning(ex.getMessage());
            }
        }
    }

    class DistributedListener implements ActionListener {
        @Override public void actionPerformed(ActionEvent e) {
            try {
                DonationRecord donation = selected();
                List<DonationAllocation> pending = allocationsFor(donation).stream()
                        .filter(a -> "ALLOCATED".equals(a.getAllocationStatus())).toList();
                if (pending.isEmpty()) {
                    warning("No pending allocation for this donation.");
                    return;
                }
                String[] choices = pending.stream().map(a -> "#" + a.getAllocationId() + " - "
                        + a.getAllocatedTo() + " - "
                        + amountText(donation, isCash(donation) ? a.getCashAmount() : a.getQuantity())).toArray(String[]::new);
                Object choice = JOptionPane.showInputDialog(view, "Select the allocation actually distributed.",
                        "Mark Distributed", JOptionPane.QUESTION_MESSAGE, null, choices, choices[0]);
                if (choice == null) return;
                int index = Arrays.asList(choices).indexOf(choice.toString());
                if (index < 0) return;
                DonationAllocation selected = pending.get(index);
                write(() -> dao.markDistributed(selected.getAllocationId(), LocalDate.now()),
                        "Distribution recorded.", false);
            } catch (IllegalArgumentException ex) {
                warning(ex.getMessage());
            }
        }
    }

    class SearchListener implements DocumentListener {
        private final boolean header;
        SearchListener(boolean header) { this.header = header; }
        private void changed() {
            if (syncingSearch) return;
            syncingSearch = true;
            try {
                JTextField source = header ? view.getHeaderSearchField() : view.getSearchDonationField();
                JTextField other = header ? view.getSearchDonationField() : view.getHeaderSearchField();
                if (!source.getText().equals(other.getText())) other.setText(source.getText());
                render();
            } finally {
                syncingSearch = false;
            }
        }
        @Override public void insertUpdate(DocumentEvent e) { changed(); }
        @Override public void removeUpdate(DocumentEvent e) { changed(); }
        @Override public void changedUpdate(DocumentEvent e) { changed(); }
    }
}
