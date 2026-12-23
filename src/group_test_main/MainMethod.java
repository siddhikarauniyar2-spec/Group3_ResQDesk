package group_test_main;

import javax.swing.SwingUtilities;

public class MainMethod {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            Donation donation = new Donation();

            donation.setLocationRelativeTo(null);
            donation.setVisible(true);

        });

    }
}