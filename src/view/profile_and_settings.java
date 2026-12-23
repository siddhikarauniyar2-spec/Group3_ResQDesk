/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package view;
import dao.UserDAO;
import java.awt.Image;
import java.io.File;
import java.util.Arrays;
import javax.swing.ImageIcon;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import model.User;

/**
 *
 * @author Dell
 */
public class profile_and_settings extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(profile_and_settings.class.getName());
private final UserDAO userDAO = new UserDAO();
    private User currentUser;
    private boolean syncingPreferences = false;
    /**
     * Creates new form profile_and_settings
     */
    public profile_and_settings() {
        this(1);
    }
    
public profile_and_settings(int userId) {
        initComponents();
        setLocationRelativeTo(null);
        initCustomActions();
        loadUserProfile(userId);
    }
private void initCustomActions() {
    btnupdatedetails.addActionListener(evt -> handleUpdateDetails());
        btnupdatepassword.addActionListener(evt -> handleUpdatePassword());
        btndelete.addActionListener(evt -> handleDeleteAccount());
        jButton3.addActionListener(evt -> handleChangePhoto());
btnlogout.addActionListener(evt -> handleLogout());
        btnonoff.addActionListener(evt -> handlePreferencesChanged());
        btnonoff1.addActionListener(evt -> handlePreferencesChanged());
        btnonoff2.addActionListener(evt -> handlePreferencesChanged());
    }

    private void loadUserProfile(int userId) {
        User user = userDAO.getUserById(userId);
        if (user == null) {
            JOptionPane.showMessageDialog(this,
                    "No user record found for ID " + userId + ". Check resqdesk_db.users.",
                    "Profile Not Found",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        this.currentUser = user;

        btnfirstname.setText(user.getFirstName());
        btnlastname.setText(user.getLastName());
        btnemailaddress.setText(user.getEmail());
        btnlocation.setText(user.getLocation() == null ? "" : user.getLocation());

        String fullName = user.getFullName();
        String roleText = formatRoleLabel(user);
        String initials = computeInitials(fullName);

        jTextField2.setText(fullName);
        jLabel31.setText(initials);
        jButton10.setText(roleText);

        jLabel25.setText(fullName);
        jLabel26.setText(roleText);
        jLabel29.setText(initials);

        btnnewpassword.setText("");
        btnconfirmpassword.setText("");

        syncingPreferences = true;
        try {
            btnonoff.setSelected(user.isNotificationsEnabled());
            btnonoff1.setSelected(user.isEmailAlerts());
            btnonoff2.setSelected(user.isSmsAlerts());
            updateToggleLabels();
        } finally {
            syncingPreferences = false;
        }

        applyProfilePhoto(user.getProfilePhoto());
    }

    private void updateToggleLabels() {
        btnonoff.setText(btnonoff.isSelected() ? "ON" : "OFF");
        btnonoff1.setText(btnonoff1.isSelected() ? "ON" : "OFF");
        btnonoff2.setText(btnonoff2.isSelected() ? "ON" : "OFF");
    }

    private String formatRoleLabel(User user) {
        if (user == null || user.getRole() == null) {
            return "User";
        }
        String raw = user.getRole().name().toLowerCase().replace('_', ' ');
        String[] words = raw.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        }
        return sb.toString();
    }

    private String computeInitials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "U";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    private void applyProfilePhoto(String photoPath) {
        if (photoPath == null || photoPath.trim().isEmpty()) {
            jLabel31.setVisible(true);
            return;
        }
        File file = new File(photoPath.trim());
        if (!file.exists() || !file.isFile()) {
            jLabel31.setVisible(true);
            return;
        }

        ImageIcon rawIcon = new ImageIcon(file.getAbsolutePath());
        if (rawIcon.getIconWidth() > 0) {
            Image scaled = rawIcon.getImage().getScaledInstance(78, 78, Image.SCALE_SMOOTH);
            jLabel28.setIcon(new ImageIcon(scaled));
            jLabel31.setVisible(false);

            Image smallScaled = rawIcon.getImage().getScaledInstance(34, 34, Image.SCALE_SMOOTH);
            jLabel27.setIcon(new ImageIcon(smallScaled));
            jLabel29.setVisible(false);
        }
    }

    private void handleChangePhoto() {
        if (currentUser == null) return;

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Profile Photo");
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Image Files (JPG, JPEG, PNG)", "jpg", "jpeg", "png"));

        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File selected = chooser.getSelectedFile();
            try {
                boolean updated = userDAO.updateProfilePhoto(currentUser.getId(), selected.getAbsolutePath());
                if (updated) {
                    currentUser.setProfilePhoto(selected.getAbsolutePath());
                    applyProfilePhoto(selected.getAbsolutePath());
                    JOptionPane.showMessageDialog(this,
                            "Profile photo updated.",
                            "Success",
                            JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(this,
                        ex.getMessage(),
                        "Photo Update Failed",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }
private void handleUpdateDetails() {
        if (currentUser == null) return;

        String firstName = btnfirstname.getText().trim();
        String lastName = btnlastname.getText().trim();
        String fullName = (firstName + " " + lastName).trim();
        String email = btnemailaddress.getText().trim();
        String location = btnlocation.getText().trim();

        try {
            boolean updated = userDAO.updateProfileDetails(currentUser.getId(), fullName, email, location);
            if (updated) {
                currentUser.setFullName(fullName);
                currentUser.setEmail(email);
                currentUser.setLocation(location.isEmpty() ? null : location);

                String updatedFullName = currentUser.getFullName();
                String updatedInitials = computeInitials(updatedFullName);

                jTextField2.setText(updatedFullName);
                jLabel25.setText(updatedFullName);
                jLabel31.setText(updatedInitials);
                jLabel29.setText(updatedInitials);

                JOptionPane.showMessageDialog(this,
                        "Profile details updated successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "Update Failed",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
    private void handleUpdatePassword() {
        if (currentUser == null) return;

        char[] newPass = btnnewpassword.getPassword();
        char[] confirmPass = btnconfirmpassword.getPassword();

        try {
            if (newPass.length < 8) {
                JOptionPane.showMessageDialog(this,
                        "New password must be at least 8 characters long.",
                        "Validation Error",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!Arrays.equals(newPass, confirmPass)) {
                JOptionPane.showMessageDialog(this,
                        "New password and confirm password do not match.",
                        "Validation Error",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            boolean updated = userDAO.updatePasswordById(currentUser.getId(), newPass);
            if (updated) {
                btnnewpassword.setText("");
                btnconfirmpassword.setText("");
                JOptionPane.showMessageDialog(this,
                        "Password updated successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
            }
     } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "Password Update Failed",
                    JOptionPane.ERROR_MESSAGE);
        } finally {
            Arrays.fill(newPass, '\0');
            Arrays.fill(confirmPass, '\0');
        }
    }

    private void handlePreferencesChanged() {
        updateToggleLabels();
        if (syncingPreferences || currentUser == null) return;

        boolean notifications = btnonoff.isSelected();
        boolean emailAlerts = btnonoff1.isSelected();
        boolean smsAlerts = btnonoff2.isSelected();

        try {
            userDAO.updatePreferences(currentUser.getId(), notifications, emailAlerts, smsAlerts);
            currentUser.setNotificationsEnabled(notifications);
            currentUser.setEmailAlerts(emailAlerts);
            currentUser.setSmsAlerts(smsAlerts);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "Preferences Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDeleteAccount() {
        if (currentUser == null) return;

        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to permanently delete this account?",
                "Confirm Delete Account",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;

        try {
            if (userDAO.deleteUserById(currentUser.getId())) {
                currentUser = null;
                JOptionPane.showMessageDialog(this,
                        "Account deleted successfully.",
                        "Account Deleted",
                        JOptionPane.INFORMATION_MESSAGE);
                this.dispose();
                new SignIn().setVisible(true);
            }
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "Delete Failed",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
    private void handleLogout() {
        currentUser = null;
        this.dispose();
        LandingPage landingPage = new LandingPage();
        landingPage.setLocationRelativeTo(null);
        landingPage.setVisible(true);
    }
    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        btnfirstname = new javax.swing.JTextField();
        btnlastname = new javax.swing.JTextField();
        btnemailaddress = new javax.swing.JTextField();
        jTextField42 = new javax.swing.JTextField();
        jLabel8 = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();
        jLabel11 = new javax.swing.JLabel();
        jButton1 = new javax.swing.JButton();
        jButton9 = new javax.swing.JButton();
        jButton3 = new javax.swing.JButton();
        jButton10 = new javax.swing.JButton();
        jLabel6 = new javax.swing.JLabel();
        btnlocation = new javax.swing.JTextField();
        btnupdatedetails = new javax.swing.JButton();
        jLabel30 = new javax.swing.JLabel();
        btndelete = new javax.swing.JButton();
        jTextField2 = new javax.swing.JTextField();
        jLabel31 = new javax.swing.JLabel();
        jLabel28 = new javax.swing.JLabel();
        jPanel2 = new javax.swing.JPanel();
        btnnewpassword = new javax.swing.JPasswordField();
        btnconfirmpassword = new javax.swing.JPasswordField();
        btnupdatepassword = new javax.swing.JButton();
        jLabel12 = new javax.swing.JLabel();
        jLabel13 = new javax.swing.JLabel();
        jLabel14 = new javax.swing.JLabel();
        jPanel3 = new javax.swing.JPanel();
        jTextField25 = new javax.swing.JTextField();
        jTextField26 = new javax.swing.JTextField();
        jTextField27 = new javax.swing.JTextField();
        jTextField28 = new javax.swing.JTextField();
        jTextField29 = new javax.swing.JTextField();
        jTextField30 = new javax.swing.JTextField();
        jTextField31 = new javax.swing.JTextField();
        btnonoff = new javax.swing.JToggleButton();
        btnonoff1 = new javax.swing.JToggleButton();
        btnonoff2 = new javax.swing.JToggleButton();
        jPanel5 = new javax.swing.JPanel();
        jLabel23 = new javax.swing.JLabel();
        btnsearch = new javax.swing.JTextField();
        jLabel24 = new javax.swing.JLabel();
        btnfilters = new javax.swing.JButton();
        jLabel21 = new javax.swing.JLabel();
        jLabel25 = new javax.swing.JLabel();
        jLabel26 = new javax.swing.JLabel();
        jLabel29 = new javax.swing.JLabel();
        jLabel27 = new javax.swing.JLabel();
        btnnotification = new javax.swing.JLabel();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jPanel6 = new javax.swing.JPanel();
        jLabel7 = new javax.swing.JLabel();
        jLabel32 = new javax.swing.JLabel();
        btnlogout = new javax.swing.JButton();
        jLabel22 = new javax.swing.JLabel();
        btnprofilensettings = new javax.swing.JButton();
        jLabel3 = new javax.swing.JLabel();
        btndashboard = new javax.swing.JButton();
        jLabel4 = new javax.swing.JLabel();
        btnincident = new javax.swing.JButton();
        jLabel5 = new javax.swing.JLabel();
        btnaidrequests = new javax.swing.JButton();
        jLabel15 = new javax.swing.JLabel();
        btninventory = new javax.swing.JButton();
        jLabel16 = new javax.swing.JLabel();
        btnallocations = new javax.swing.JButton();
        jLabel17 = new javax.swing.JLabel();
        btnshelters = new javax.swing.JButton();
        jLabel18 = new javax.swing.JLabel();
        btnvolunteers = new javax.swing.JButton();
        jLabel19 = new javax.swing.JLabel();
        btndonation = new javax.swing.JButton();
        jLabel20 = new javax.swing.JLabel();
        btnreports = new javax.swing.JButton();
        jLabel35 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setBackground(new java.awt.Color(204, 204, 204));
        setPreferredSize(new java.awt.Dimension(1200, 800));
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel1.setBackground(new java.awt.Color(255, 255, 255));
        jPanel1.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());
        jPanel1.add(btnfirstname, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 192, 220, 36));
        jPanel1.add(btnlastname, new org.netbeans.lib.awtextra.AbsoluteConstraints(266, 192, 220, 36));
        jPanel1.add(btnemailaddress, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 268, 462, 36));
        jPanel1.add(jTextField42, new org.netbeans.lib.awtextra.AbsoluteConstraints(6, 857, 314, -1));

        jLabel8.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        jLabel8.setText("First Name");
        jPanel1.add(jLabel8, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 168, 150, 20));

        jLabel9.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        jLabel9.setText("Last Name");
        jPanel1.add(jLabel9, new org.netbeans.lib.awtextra.AbsoluteConstraints(266, 168, 150, 20));

        jLabel10.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        jLabel10.setText("Email Address");
        jPanel1.add(jLabel10, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 244, 150, 20));

        jLabel11.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        jLabel11.setText("Location");
        jPanel1.add(jLabel11, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 320, 150, 20));

        jButton1.setBackground(new java.awt.Color(0, 102, 0));
        jButton1.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        jButton1.setForeground(new java.awt.Color(255, 255, 255));
        jButton1.setText("Update Details");
        jPanel1.add(jButton1, new org.netbeans.lib.awtextra.AbsoluteConstraints(6, 897, 314, -1));

        jButton9.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jButton9.setForeground(new java.awt.Color(255, 0, 0));
        jButton9.setText("Delete Account");
        jButton9.setBorder(null);
        jPanel1.add(jButton9, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 926, 109, -1));

        jButton3.setFont(new java.awt.Font("Segoe UI", 1, 10)); // NOI18N
        jButton3.setForeground(new java.awt.Color(0, 102, 0));
        jButton3.setText("Change Photo");
        jButton3.setBorder(null);
        jPanel1.add(jButton3, new org.netbeans.lib.awtextra.AbsoluteConstraints(232, 104, 105, 24));

        jButton10.setBackground(new java.awt.Color(204, 204, 255));
        jButton10.setFont(new java.awt.Font("Segoe UI", 1, 10)); // NOI18N
        jButton10.setForeground(new java.awt.Color(51, 51, 255));
        jButton10.setText("Coordinator");
        jPanel1.add(jButton10, new org.netbeans.lib.awtextra.AbsoluteConstraints(126, 104, 95, 24));

        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(0, 102, 0));
        jLabel6.setText("Personal Details");
        jPanel1.add(jLabel6, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 20, 200, 24));
        jPanel1.add(btnlocation, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 344, 462, 36));

        btnupdatedetails.setBackground(new java.awt.Color(0, 102, 0));
        btnupdatedetails.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        btnupdatedetails.setForeground(new java.awt.Color(255, 255, 255));
        btnupdatedetails.setText("Update Details");
        btnupdatedetails.addActionListener(this::btnupdatedetailsActionPerformed);
        jPanel1.add(btnupdatedetails, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 410, 462, 42));

        jLabel30.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/ep_delete.png"))); // NOI18N
        jPanel1.add(jLabel30, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 510, 30, 30));

        btndelete.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btndelete.setForeground(new java.awt.Color(255, 0, 0));
        btndelete.setText("Delete");
        btndelete.setBorder(null);
        jPanel1.add(btndelete, new org.netbeans.lib.awtextra.AbsoluteConstraints(80, 510, 90, 24));

        jTextField2.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jTextField2.setText("Kiran Adhikari");
        jTextField2.setBorder(null);
        jTextField2.addActionListener(this::jTextField2ActionPerformed);
        jPanel1.add(jTextField2, new org.netbeans.lib.awtextra.AbsoluteConstraints(130, 70, -1, -1));

        jLabel31.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        jLabel31.setForeground(new java.awt.Color(0, 102, 0));
        jLabel31.setText("KA");
        jPanel1.add(jLabel31, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 90, 52, 54));

        jLabel28.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Ellipse 31.png"))); // NOI18N
        jPanel1.add(jLabel28, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 80, 78, 78));

        getContentPane().add(jPanel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(260, 145, 510, 620));

        jPanel2.setBackground(new java.awt.Color(255, 255, 255));
        jPanel2.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        btnnewpassword.setText("jPasswordField1");
        jPanel2.add(btnnewpassword, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 82, 198, 36));

        btnconfirmpassword.setText("jPasswordField2");
        jPanel2.add(btnconfirmpassword, new org.netbeans.lib.awtextra.AbsoluteConstraints(230, 80, 198, 36));

        btnupdatepassword.setBackground(new java.awt.Color(0, 102, 0));
        btnupdatepassword.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        btnupdatepassword.setForeground(new java.awt.Color(255, 255, 255));
        btnupdatepassword.setText("Update Password");
        jPanel2.add(btnupdatepassword, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 140, 412, 42));

        jLabel12.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        jLabel12.setForeground(new java.awt.Color(0, 102, 0));
        jLabel12.setText("Set Password");
        jPanel2.add(jLabel12, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 20, 200, 24));

        jLabel13.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        jLabel13.setText("New Password");
        jPanel2.add(jLabel13, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 58, 150, 20));

        jLabel14.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        jLabel14.setText("Confirm Password");
        jPanel2.add(jLabel14, new org.netbeans.lib.awtextra.AbsoluteConstraints(238, 58, 150, 20));

        getContentPane().add(jPanel2, new org.netbeans.lib.awtextra.AbsoluteConstraints(790, 145, 460, 215));

        jPanel3.setBackground(new java.awt.Color(255, 255, 255));
        jPanel3.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jTextField25.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        jTextField25.setForeground(new java.awt.Color(0, 102, 0));
        jTextField25.setText("Preferences");
        jTextField25.setBorder(null);
        jPanel3.add(jTextField25, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 22, 200, 24));

        jTextField26.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        jTextField26.setText("Enable Notifications");
        jTextField26.setBorder(null);
        jTextField26.addActionListener(this::jTextField26ActionPerformed);
        jPanel3.add(jTextField26, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 74, 240, 22));

        jTextField27.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        jTextField27.setText("Email Alerts");
        jTextField27.setBorder(null);
        jTextField27.addActionListener(this::jTextField27ActionPerformed);
        jPanel3.add(jTextField27, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 172, 240, 22));

        jTextField28.setFont(new java.awt.Font("Segoe UI Black", 1, 12)); // NOI18N
        jTextField28.setText("SMS Alerts");
        jTextField28.setBorder(null);
        jTextField28.addActionListener(this::jTextField28ActionPerformed);
        jPanel3.add(jTextField28, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 270, 240, 22));

        jTextField29.setFont(new java.awt.Font("Segoe UI", 0, 10)); // NOI18N
        jTextField29.setText("Turn app notifications app and alert on or off");
        jTextField29.setBorder(null);
        jTextField29.addActionListener(this::jTextField29ActionPerformed);
        jPanel3.add(jTextField29, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 98, 310, 18));

        jTextField30.setFont(new java.awt.Font("Segoe UI", 0, 10)); // NOI18N
        jTextField30.setText("Get mportant updates by email");
        jTextField30.setBorder(null);
        jPanel3.add(jTextField30, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 196, 310, 18));

        jTextField31.setFont(new java.awt.Font("Segoe UI", 0, 10)); // NOI18N
        jTextField31.setText("Get urgent alerts by text message ");
        jTextField31.setBorder(null);
        jPanel3.add(jTextField31, new org.netbeans.lib.awtextra.AbsoluteConstraints(24, 294, 310, 18));

        btnonoff.setText("jToggleButton1");
        jPanel3.add(btnonoff, new org.netbeans.lib.awtextra.AbsoluteConstraints(376, 80, 60, 30));

        btnonoff1.setText("jToggleButton2");
        jPanel3.add(btnonoff1, new org.netbeans.lib.awtextra.AbsoluteConstraints(376, 178, 60, 30));

        btnonoff2.setText("jToggleButton3");
        jPanel3.add(btnonoff2, new org.netbeans.lib.awtextra.AbsoluteConstraints(376, 276, 60, 30));

        getContentPane().add(jPanel3, new org.netbeans.lib.awtextra.AbsoluteConstraints(790, 380, 460, 385));

        jPanel5.setBackground(new java.awt.Color(255, 255, 255));
        jPanel5.setForeground(new java.awt.Color(255, 255, 255));
        jPanel5.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel23.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/akar-icons_search.png"))); // NOI18N
        jPanel5.add(jLabel23, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 20, 20, 20));

        btnsearch.setText("        Search");
        btnsearch.addActionListener(this::btnsearchActionPerformed);
        jPanel5.add(btnsearch, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 15, 340, 35));

        jLabel24.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Vector.png"))); // NOI18N
        jPanel5.add(jLabel24, new org.netbeans.lib.awtextra.AbsoluteConstraints(390, 20, 20, 20));

        btnfilters.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnfilters.setText("        Filters");
        jPanel5.add(btnfilters, new org.netbeans.lib.awtextra.AbsoluteConstraints(382, 15, 95, 35));

        jLabel21.setText("jLabel21");
        jPanel5.add(jLabel21, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 20, -1, -1));

        jLabel25.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel25.setText("Kiran Adhikari");
        jPanel5.add(jLabel25, new org.netbeans.lib.awtextra.AbsoluteConstraints(950, 10, -1, -1));

        jLabel26.setText("Coordinator");
        jPanel5.add(jLabel26, new org.netbeans.lib.awtextra.AbsoluteConstraints(950, 30, -1, -1));

        jLabel29.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel29.setText("KA");
        jPanel5.add(jLabel29, new org.netbeans.lib.awtextra.AbsoluteConstraints(920, 20, 20, -1));

        jLabel27.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Ellipse 8.png"))); // NOI18N
        jPanel5.add(jLabel27, new org.netbeans.lib.awtextra.AbsoluteConstraints(910, 10, 34, 34));

        btnnotification.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/iconamoon_notification.png"))); // NOI18N
        jPanel5.add(btnnotification, new org.netbeans.lib.awtextra.AbsoluteConstraints(880, 10, -1, 30));

        getContentPane().add(jPanel5, new org.netbeans.lib.awtextra.AbsoluteConstraints(220, 0, 1060, 65));

        jLabel1.setFont(new java.awt.Font("Segoe UI Black", 1, 14)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(0, 102, 0));
        jLabel1.setText("Profile & Settings ");
        getContentPane().add(jLabel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(260, 80, 300, 30));

        jLabel2.setFont(new java.awt.Font("Segoe UI", 0, 10)); // NOI18N
        jLabel2.setText("Manage your data , password and preferences");
        getContentPane().add(jLabel2, new org.netbeans.lib.awtextra.AbsoluteConstraints(260, 110, 420, 20));

        jPanel6.setBackground(new java.awt.Color(255, 255, 255));
        jPanel6.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel7.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Gemini_Generated_Image_2vb2y12vb2y12vb2 (1).jpg"))); // NOI18N
        jLabel7.setText("jLabel7");
        jPanel6.add(jLabel7, new org.netbeans.lib.awtextra.AbsoluteConstraints(35, 12, 160, 115));

        jLabel32.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/energy-icons_log-out-48-bold.png"))); // NOI18N
        jPanel6.add(jLabel32, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 622, 20, 20));

        btnlogout.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnlogout.setText("Log Out");
        btnlogout.setBorder(null);
        btnlogout.addActionListener(this::btnlogoutActionPerformed);
        jPanel6.add(btnlogout, new org.netbeans.lib.awtextra.AbsoluteConstraints(16, 615, 190, 32));

        jLabel22.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/material-symbols_manage-accounts-outline.png"))); // NOI18N
        jPanel6.add(jLabel22, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 525, 18, 18));

        btnprofilensettings.setText("Profile & Settings");
        btnprofilensettings.setBorder(null);
        btnprofilensettings.addActionListener(this::btnprofilensettingsActionPerformed);
        jPanel6.add(btnprofilensettings, new org.netbeans.lib.awtextra.AbsoluteConstraints(16, 518, 190, 32));

        jLabel3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/mdi_view-dashboard-outline.png"))); // NOI18N
        jPanel6.add(jLabel3, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 182, 18, 18));

        btndashboard.setText("Dashboard");
        btndashboard.setBorder(null);
        jPanel6.add(btndashboard, new org.netbeans.lib.awtextra.AbsoluteConstraints(16, 175, 190, 32));

        jLabel4.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/mdi_alert-outline (1).png"))); // NOI18N
        jPanel6.add(jLabel4, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 224, 18, 18));

        btnincident.setText("Incident");
        btnincident.setBorder(null);
        btnincident.addActionListener(this::btnincidentActionPerformed);
        jPanel6.add(btnincident, new org.netbeans.lib.awtextra.AbsoluteConstraints(16, 217, 190, 32));

        jLabel5.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/material-symbols-light_volunteer-activism-outline-rounded.png"))); // NOI18N
        jPanel6.add(jLabel5, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 260, 18, 20));

        btnaidrequests.setText("Aid Request");
        btnaidrequests.setBorder(null);
        jPanel6.add(btnaidrequests, new org.netbeans.lib.awtextra.AbsoluteConstraints(16, 253, 190, 32));

        jLabel15.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/iconoven_package-off.png"))); // NOI18N
        jPanel6.add(jLabel15, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 296, 18, 20));

        btninventory.setText("Inventory");
        btninventory.setBorder(null);
        jPanel6.add(btninventory, new org.netbeans.lib.awtextra.AbsoluteConstraints(16, 289, 190, 32));

        jLabel16.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/mdi_truck-delivery-outline.png"))); // NOI18N
        jPanel6.add(jLabel16, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 332, 18, 18));

        btnallocations.setText("Allocation");
        btnallocations.setBorder(null);
        btnallocations.addActionListener(this::btnallocationsActionPerformed);
        jPanel6.add(btnallocations, new org.netbeans.lib.awtextra.AbsoluteConstraints(16, 325, 190, 32));

        jLabel17.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/andrsrxn_tent.png"))); // NOI18N
        jPanel6.add(jLabel17, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 368, 18, 18));

        btnshelters.setText("Shelters");
        btnshelters.setBorder(null);
        jPanel6.add(btnshelters, new org.netbeans.lib.awtextra.AbsoluteConstraints(16, 361, 190, 32));

        jLabel18.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/mdi_account-group-outline.png"))); // NOI18N
        jPanel6.add(jLabel18, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 404, 18, 18));

        btnvolunteers.setText("Voluneers");
        btnvolunteers.setBorder(null);
        btnvolunteers.addActionListener(this::btnvolunteersActionPerformed);
        jPanel6.add(btnvolunteers, new org.netbeans.lib.awtextra.AbsoluteConstraints(16, 397, 190, 32));

        jLabel19.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/ant-design_gift-outlined.png"))); // NOI18N
        jPanel6.add(jLabel19, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 440, 18, 18));

        btndonation.setText("Donations");
        btndonation.setBorder(null);
        jPanel6.add(btndonation, new org.netbeans.lib.awtextra.AbsoluteConstraints(16, 433, 190, 32));

        jLabel20.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/healthicons_chart-bar.png"))); // NOI18N
        jPanel6.add(jLabel20, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 476, 18, 20));

        btnreports.setText("Reports");
        btnreports.setBorder(null);
        jPanel6.add(btnreports, new org.netbeans.lib.awtextra.AbsoluteConstraints(16, 469, 190, 32));

        jLabel35.setBackground(new java.awt.Color(0, 102, 0));
        jLabel35.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/material-symbols-light_shield-person-outline.png"))); // NOI18N
        jPanel6.add(jLabel35, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 208, 20, 20));

        getContentPane().add(jPanel6, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 220, 710));

        setBounds(0, 0, 1296, 722);
    }// </editor-fold>//GEN-END:initComponents

    private void jTextField26ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jTextField26ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jTextField26ActionPerformed

    private void jTextField27ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jTextField27ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jTextField27ActionPerformed

    private void jTextField28ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jTextField28ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jTextField28ActionPerformed

    private void jTextField29ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jTextField29ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jTextField29ActionPerformed

    private void jTextField2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jTextField2ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jTextField2ActionPerformed

    private void btnsearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnsearchActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnsearchActionPerformed

    private void btnupdatedetailsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnupdatedetailsActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnupdatedetailsActionPerformed

    private void btnlogoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnlogoutActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnlogoutActionPerformed

    private void btnprofilensettingsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnprofilensettingsActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnprofilensettingsActionPerformed

    private void btnincidentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnincidentActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnincidentActionPerformed

    private void btnallocationsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnallocationsActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnallocationsActionPerformed

    private void btnvolunteersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnvolunteersActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnvolunteersActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new profile_and_settings().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnaidrequests;
    private javax.swing.JButton btnallocations;
    private javax.swing.JPasswordField btnconfirmpassword;
    private javax.swing.JButton btndashboard;
    private javax.swing.JButton btndelete;
    private javax.swing.JButton btndonation;
    private javax.swing.JTextField btnemailaddress;
    private javax.swing.JButton btnfilters;
    private javax.swing.JTextField btnfirstname;
    private javax.swing.JButton btnincident;
    private javax.swing.JButton btninventory;
    private javax.swing.JTextField btnlastname;
    private javax.swing.JTextField btnlocation;
    private javax.swing.JButton btnlogout;
    private javax.swing.JPasswordField btnnewpassword;
    private javax.swing.JLabel btnnotification;
    private javax.swing.JToggleButton btnonoff;
    private javax.swing.JToggleButton btnonoff1;
    private javax.swing.JToggleButton btnonoff2;
    private javax.swing.JButton btnprofilensettings;
    private javax.swing.JButton btnreports;
    private javax.swing.JTextField btnsearch;
    private javax.swing.JButton btnshelters;
    private javax.swing.JButton btnupdatedetails;
    private javax.swing.JButton btnupdatepassword;
    private javax.swing.JButton btnvolunteers;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton10;
    private javax.swing.JButton jButton3;
    private javax.swing.JButton jButton9;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel17;
    private javax.swing.JLabel jLabel18;
    private javax.swing.JLabel jLabel19;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel20;
    private javax.swing.JLabel jLabel21;
    private javax.swing.JLabel jLabel22;
    private javax.swing.JLabel jLabel23;
    private javax.swing.JLabel jLabel24;
    private javax.swing.JLabel jLabel25;
    private javax.swing.JLabel jLabel26;
    private javax.swing.JLabel jLabel27;
    private javax.swing.JLabel jLabel28;
    private javax.swing.JLabel jLabel29;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel30;
    private javax.swing.JLabel jLabel31;
    private javax.swing.JLabel jLabel32;
    private javax.swing.JLabel jLabel35;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JTextField jTextField2;
    private javax.swing.JTextField jTextField25;
    private javax.swing.JTextField jTextField26;
    private javax.swing.JTextField jTextField27;
    private javax.swing.JTextField jTextField28;
    private javax.swing.JTextField jTextField29;
    private javax.swing.JTextField jTextField30;
    private javax.swing.JTextField jTextField31;
    private javax.swing.JTextField jTextField42;
    // End of variables declaration//GEN-END:variables
}
