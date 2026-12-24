package controller;

import java.awt.*;
import java.net.URL;
import java.util.Locale;
import javax.swing.*;

/** Displays ward-specific informational QR codes, not payment or bank-account credentials. */
final class DonationPaymentQr {
    private DonationPaymentQr() {}

    static boolean isWard(String ward) {
        return ward != null && ward.matches("Ward (?:[1-9]|1[0-3])");
    }

    static String instructions(String ward) {
        if (!isWard(ward)) throw new IllegalArgumentException("Choose Ward 1 to Ward 13.");
        return "ResQDesk - " + ward + "\nContact the official " + ward
                + " office or coordinator to request its payment QR code or bank details. Verify the recipient before paying.";
    }

    static String resourcePath(String ward) {
        if (!isWard(ward)) throw new IllegalArgumentException("Choose Ward 1 to Ward 13.");
        int number = Integer.parseInt(ward.substring(5));
        return String.format(Locale.ROOT, "/images/ward-%02d-payment-instructions.png", number);
    }

    static void show(Window owner, String ward) {
        if (!isWard(ward)) {
            JOptionPane.showMessageDialog(owner, "Choose a ward from Ward 1 to Ward 13 first.",
                    "Digital Payment", JOptionPane.WARNING_MESSAGE);
            return;
        }
        URL resource = DonationPaymentQr.class.getResource(resourcePath(ward));
        if (resource == null) {
            JOptionPane.showMessageDialog(owner, "The QR resource for " + ward + " is missing.",
                    "QR Code", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(owner, "Payment Instructions - " + ward,
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        panel.setBackground(Color.WHITE);

        JLabel title = new JLabel("<html><center><b>" + ward
                + " Donation</b><br>Scan the QR for payment instructions.</center></html>", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        title.setForeground(new Color(23, 94, 60));
        panel.add(title, BorderLayout.NORTH);

        // Display the original high-contrast PNG at native size, including its quiet zone.
        JLabel code = new JLabel(new ImageIcon(resource), SwingConstants.CENTER);
        code.setOpaque(true);
        code.setBackground(Color.WHITE);
        panel.add(code, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setBackground(Color.WHITE);
        JTextArea message = new JTextArea(instructions(ward), 5, 34);
        message.setEditable(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        message.setBackground(new Color(238, 246, 239));
        message.setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9));
        bottom.add(message, BorderLayout.CENTER);

        JButton close = new JButton("Close");
        close.addActionListener(e -> dialog.dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.setOpaque(false);
        buttons.add(close);
        bottom.add(buttons, BorderLayout.SOUTH);
        panel.add(bottom, BorderLayout.SOUTH);
        dialog.setContentPane(panel);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}
