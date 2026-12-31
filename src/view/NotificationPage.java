package view;

/** What the Citizen and the Volunteer Notifications screens have in common. */
public interface NotificationPage {

    javax.swing.JPanel getSidebarPanel();

    javax.swing.JPanel getCardPanel();

    javax.swing.JPanel getListPanel();

    javax.swing.JToggleButton getNotificationsButton();

    javax.swing.JTextField getSearchField();

    javax.swing.JButton getFiltersButton();

    javax.swing.JButton getBellButton();

    javax.swing.JButton getMarkAllButton();

    javax.swing.JLabel getAvatarLabel();

    javax.swing.JLabel getUserNameLabel();
}
