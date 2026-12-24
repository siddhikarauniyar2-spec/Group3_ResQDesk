package controller;

import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;

final class DonationDatePicker {
    private DonationDatePicker() {}

    static boolean isSelectable(LocalDate date, LocalDate today) {
        return date != null && !date.isAfter(today);
    }

    static int firstColumn(YearMonth month) {
        return month.atDay(1).getDayOfWeek().getValue() % 7; // Sunday = 0
    }

    static LocalDate chooseDate(Window owner, LocalDate current) {
        LocalDate today = LocalDate.now();
        LocalDate initial = isSelectable(current, today) ? current : today;
        CalendarDialog picker = new CalendarDialog(owner, initial, today);
        picker.setVisible(true);
        return picker.selected;
    }

    static JButton dayButton(int number, boolean enabled, boolean chosen, boolean isToday) {
        JButton button = new JButton(String.valueOf(number));
        // BasicButtonUI avoids Nimbus's large button insets, which clipped two-digit dates.
        button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setFont(new Font("Segoe UI", isToday ? Font.BOLD : Font.PLAIN, 14));
        button.setPreferredSize(new Dimension(46, 36));
        button.setMinimumSize(new Dimension(46, 36));
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setBorder(BorderFactory.createLineBorder(new Color(218, 226, 219)));
        button.setHorizontalAlignment(SwingConstants.CENTER);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setFocusPainted(false);
        button.setEnabled(enabled);
        button.setBackground(chosen && enabled ? new Color(23, 94, 60)
                : enabled ? Color.WHITE : new Color(239, 242, 238));
        button.setForeground(chosen && enabled ? Color.WHITE
                : enabled ? new Color(30, 41, 34) : new Color(152, 161, 153));
        return button;
    }

    private static final class CalendarDialog extends JDialog {
        private static final Color GREEN = new Color(23, 94, 60);
        private static final DateTimeFormatter MONTH_TITLE =
                DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
        private final LocalDate today;
        private final LocalDate initial;
        private YearMonth month;
        private LocalDate selected;
        private final JLabel monthLabel = new JLabel("", SwingConstants.CENTER);
        private final JPanel days = new JPanel(new GridLayout(7, 7, 4, 4));
        private final JButton previous = new JButton("<");
        private final JButton next = new JButton(">");

        CalendarDialog(Window owner, LocalDate initial, LocalDate today) {
            super(owner, "Choose Donation Date", Dialog.ModalityType.APPLICATION_MODAL);
            this.today = today;
            this.initial = initial;
            this.month = YearMonth.from(initial);
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            JPanel content = new JPanel(new BorderLayout(12, 12));
            content.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
            JPanel navigation = new JPanel(new BorderLayout(8, 0));
            monthLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
            monthLabel.setForeground(GREEN);
            previous.setToolTipText("Previous month");
            next.setToolTipText("Next month");
            previous.addActionListener(e -> { month = month.minusMonths(1); render(); });
            next.addActionListener(e -> {
                if (month.isBefore(YearMonth.from(today))) {
                    month = month.plusMonths(1);
                    render();
                }
            });
            navigation.add(previous, BorderLayout.WEST);
            navigation.add(monthLabel, BorderLayout.CENTER);
            navigation.add(next, BorderLayout.EAST);
            content.add(navigation, BorderLayout.NORTH);
            content.add(days, BorderLayout.CENTER);
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton todayButton = new JButton("Today");
            JButton cancelButton = new JButton("Cancel");
            todayButton.addActionListener(e -> select(today));
            cancelButton.addActionListener(e -> dispose());
            actions.add(todayButton);
            actions.add(cancelButton);
            content.add(actions, BorderLayout.SOUTH);
            setContentPane(content);
            render();
            pack();
            setResizable(false);
            setLocationRelativeTo(owner);
        }

        private void select(LocalDate date) {
            if (isSelectable(date, today)) {
                selected = date;
                dispose();
            }
        }

        private void render() {
            monthLabel.setText(MONTH_TITLE.format(month.atDay(1)));
            next.setEnabled(month.isBefore(YearMonth.from(today)));
            days.removeAll();
            String[] headers = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
            for (String header : headers) {
                JLabel label = new JLabel(header, SwingConstants.CENTER);
                label.setFont(new Font("Segoe UI", Font.BOLD, 11));
                days.add(label);
            }
            int offset = firstColumn(month);
            for (int slot = 0; slot < 42; slot++) {
                int number = slot - offset + 1;
                if (number < 1 || number > month.lengthOfMonth()) {
                    days.add(new JLabel(""));
                    continue;
                }
                LocalDate date = month.atDay(number);
                JButton day = dayButton(number, isSelectable(date, today), date.equals(initial), date.equals(today));
                day.setToolTipText(date.toString());
                day.addActionListener(e -> select(date));
                days.add(day);
            }
            days.revalidate();
            days.repaint();
        }
    }
}
