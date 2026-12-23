package view;

// Imports
import javax.swing.UIManager;
import javax.swing.SwingUtilities;
import java.awt.EventQueue;
import java.util.logging.Level;
import java.util.logging.Logger;

// JFrame class
public class Donation extends javax.swing.JFrame {

    // Constructor
    public Donation() {
        initComponents();

        setLocationRelativeTo(null);
    }

    // Main Method
    public static void main(String args[]) {

        // Set Nimbus Look and Feel
        try {
            for (UIManager.LookAndFeelInfo info :
                    UIManager.getInstalledLookAndFeels()) {

                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }

        } catch (Exception ex) {
            Logger.getLogger(Donation.class.getName())
                    .log(Level.SEVERE, null, ex);
        }

        // Open Donation JFrame
        EventQueue.invokeLater(() -> {
            new Donation().setVisible(true);
        });
    }

    // Keep your existing NetBeans-generated code below.
    // DO NOT delete initComponents() or other GUI Builder methods.

}
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnl_Sidebar = new javax.swing.JPanel();
        btnReport = new javax.swing.JButton();
        btnDashboard = new javax.swing.JButton();
        btnDashboard2 = new javax.swing.JButton();
        btnAidrequest1 = new javax.swing.JButton();
        btnInventory = new javax.swing.JButton();
        btnAllocation = new javax.swing.JButton();
        btnShelers = new javax.swing.JButton();
        btnVolunteer1 = new javax.swing.JButton();
        tnProfile = new javax.swing.JButton();
        btnDonation = new javax.swing.JButton();
        btnProfile = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        lblLogo = new javax.swing.JLabel();
        pnltopbar = new javax.swing.JPanel();
        txtSerch = new javax.swing.JTextField();
        lblSearchicon = new javax.swing.JLabel();
        btnFilter = new javax.swing.JButton();
        lblFilter = new javax.swing.JLabel();
        lblBell = new javax.swing.JLabel();
        lblUsername = new javax.swing.JLabel();
        lblRool = new javax.swing.JLabel();
        lblNitification = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        pnlContent = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblSubtitle = new javax.swing.JLabel();
        pnlRecentDonation = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblDonationList = new javax.swing.JTable();
        lblDonationList = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        pnlRemaing = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        lblNumberRemaining = new javax.swing.JLabel();
        lblRemaining = new javax.swing.JLabel();
        pnlTotalReived1 = new javax.swing.JPanel();
        lblTOtalRecivedLogo = new javax.swing.JLabel();
        lblRecivedDonation = new javax.swing.JLabel();
        lblTotalrecived = new javax.swing.JLabel();
        pnlTotaDistributed = new javax.swing.JPanel();
        lblDistributedicon = new javax.swing.JLabel();
        lblTotalDistributed = new javax.swing.JLabel();
        lblTOtalDistributed = new javax.swing.JLabel();
        pblLogDonation = new javax.swing.JPanel();
        lblTitlrLogDonation = new javax.swing.JLabel();
        lblAllocate = new javax.swing.JLabel();
        txtDonorName = new javax.swing.JTextField();
        jLabel5 = new javax.swing.JLabel();
        txtDonorName1 = new javax.swing.JTextField();
        lblItem = new javax.swing.JLabel();
        txtItemAmount = new javax.swing.JTextField();
        lbldate = new javax.swing.JLabel();
        TxtDate = new javax.swing.JTextField();
        jButton2 = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle(" Disaster Relief  Resource Management");
        setMinimumSize(new java.awt.Dimension(1280, 800));
        setResizable(false);
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        pnl_Sidebar.setBackground(new java.awt.Color(255, 255, 255));
        pnl_Sidebar.setPreferredSize(new java.awt.Dimension(210, 800));
        pnl_Sidebar.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        btnReport.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnReport.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/treport icon.png"))); // NOI18N
        btnReport.setText("Reports");
        btnReport.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnReport, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 492, -1, -1));

        btnDashboard.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnDashboard.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/dasboard icon.png"))); // NOI18N
        btnDashboard.setText("Dashboard ");
        btnDashboard.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnDashboard, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 124, -1, -1));

        btnDashboard2.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnDashboard2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/icident icon.png"))); // NOI18N
        btnDashboard2.setText("Incident ");
        btnDashboard2.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnDashboard2, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 170, -1, -1));

        btnAidrequest1.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnAidrequest1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Aid Request icon.png"))); // NOI18N
        btnAidrequest1.setText("Aid Requests");
        btnAidrequest1.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnAidrequest1, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 216, -1, -1));

        btnInventory.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnInventory.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/inventory icon.png"))); // NOI18N
        btnInventory.setText("Inventory");
        btnInventory.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnInventory, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 262, -1, -1));

        btnAllocation.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnAllocation.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Alocation icon .png"))); // NOI18N
        btnAllocation.setText("Allocation ");
        btnAllocation.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnAllocation, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 308, -1, -1));

        btnShelers.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnShelers.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Sheletr icon.png"))); // NOI18N
        btnShelers.setText("Shelters ");
        btnShelers.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnShelers, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 354, -1, -1));

        btnVolunteer1.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnVolunteer1.setText("Volunteers");
        btnVolunteer1.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnVolunteer1, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 400, -1, -1));

        tnProfile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/logout icon.png"))); // NOI18N
        tnProfile.setText("LogOut ");
        tnProfile.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(tnProfile, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 712, -1, -1));

        btnDonation.setBackground(new java.awt.Color(23, 94, 60));
        btnDonation.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnDonation.setForeground(new java.awt.Color(255, 255, 255));
        btnDonation.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/ant-design_gift-outlined (2).png"))); // NOI18N
        btnDonation.setText("Donation ");
        btnDonation.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnDonation, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 446, -1, -1));

        btnProfile.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnProfile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Profile & Settings icon.png"))); // NOI18N
        btnProfile.setText("Profile & Settings");
        btnProfile.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnProfile, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 548, -1, -1));

        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/logo.png"))); // NOI18N
        pnl_Sidebar.add(jLabel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 10, -1, -1));

        lblLogo.setBackground(new java.awt.Color(255, 255, 255));
        lblLogo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/logo.png"))); // NOI18N
        pnl_Sidebar.add(lblLogo, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 20, -1, -1));

        getContentPane().add(pnl_Sidebar, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, -1, -1));

        pnltopbar.setBackground(new java.awt.Color(255, 255, 255));
        pnltopbar.setPreferredSize(new java.awt.Dimension(1069, 60));
        pnltopbar.setVerifyInputWhenFocusTarget(false);
        pnltopbar.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        txtSerch.setText("Search");
        txtSerch.setPreferredSize(new java.awt.Dimension(336, 36));
        pnltopbar.add(txtSerch, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 12, -1, -1));

        lblSearchicon.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/searchicon.png"))); // NOI18N
        pnltopbar.add(lblSearchicon, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 20, 30, -1));

        btnFilter.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnFilter.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/bell icon .png"))); // NOI18N
        btnFilter.setText("Filters");
        btnFilter.setPreferredSize(new java.awt.Dimension(92, 36));
        pnltopbar.add(btnFilter, new org.netbeans.lib.awtextra.AbsoluteConstraints(400, 12, -1, -1));

        lblFilter.setPreferredSize(new java.awt.Dimension(20, 20));
        pnltopbar.add(lblFilter, new org.netbeans.lib.awtextra.AbsoluteConstraints(370, 20, -1, -1));

        lblBell.setPreferredSize(new java.awt.Dimension(28, 28));
        pnltopbar.add(lblBell, new org.netbeans.lib.awtextra.AbsoluteConstraints(842, 18, -1, -1));

        lblUsername.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblUsername.setForeground(new java.awt.Color(29, 33, 32));
        lblUsername.setText("Kiran Adhikari");
        pnltopbar.add(lblUsername, new org.netbeans.lib.awtextra.AbsoluteConstraints(960, 0, -1, -1));

        lblRool.setForeground(new java.awt.Color(98, 104, 98));
        lblRool.setText("  Coordinator");
        pnltopbar.add(lblRool, new org.netbeans.lib.awtextra.AbsoluteConstraints(960, 30, 80, -1));

        lblNitification.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/notification Icpn.png"))); // NOI18N
        pnltopbar.add(lblNitification, new org.netbeans.lib.awtextra.AbsoluteConstraints(870, 20, -1, -1));

        jLabel4.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/search icon.png"))); // NOI18N
        jLabel4.setPreferredSize(new java.awt.Dimension(20, 20));
        pnltopbar.add(jLabel4, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 20, -1, -1));

        jLabel8.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(24, 94, 60));
        jLabel8.setText("KA");
        jLabel8.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        pnltopbar.add(jLabel8, new org.netbeans.lib.awtextra.AbsoluteConstraints(920, 10, 40, 30));

        jLabel6.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Ellipse 16.png"))); // NOI18N
        pnltopbar.add(jLabel6, new org.netbeans.lib.awtextra.AbsoluteConstraints(900, 0, 50, 50));

        jLabel7.setForeground(new java.awt.Color(255, 255, 255));
        jLabel7.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Ellipse 9.png"))); // NOI18N
        jLabel7.setText("3");
        jLabel7.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        pnltopbar.add(jLabel7, new org.netbeans.lib.awtextra.AbsoluteConstraints(880, 10, -1, -1));

        getContentPane().add(pnltopbar, new org.netbeans.lib.awtextra.AbsoluteConstraints(210, 0, 1085, -1));

        pnlContent.setBackground(new java.awt.Color(238, 242, 237));
        pnlContent.setPreferredSize(new java.awt.Dimension(1054, 800));
        pnlContent.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(30, 90, 56));
        lblTitle.setText("Donation");
        lblTitle.setPreferredSize(new java.awt.Dimension(320, 32));
        pnlContent.add(lblTitle, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 30, -1, -1));

        lblSubtitle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(107, 114, 110));
        lblSubtitle.setText("Log donation and track where they go ");
        lblSubtitle.setPreferredSize(new java.awt.Dimension(420, 20));
        pnlContent.add(lblSubtitle, new org.netbeans.lib.awtextra.AbsoluteConstraints(28, 58, -1, -1));

        pnlRecentDonation.setBackground(new java.awt.Color(255, 255, 255));
        pnlRecentDonation.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));
        pnlRecentDonation.setPreferredSize(new java.awt.Dimension(627, 423));
        pnlRecentDonation.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        tblDonationList.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblDonationList.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {"Ram Hardware ", "Rice 100 kg ", "Oct 4", "Ward 1"},
                {"Nepal Trust ", "Rs. 50,000", "Oct 9", "Ward 6 "},
                {"Sita Rai", "Blanket 20  ", "Oct 8", "Ward 22"},
                {"Youth Club", "Water 200 L", "Oct 4", "Ward 7"},
                {"Local Bank ", "Rs. 1000,00", "Oct 5", "Not Allocated"},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Donor", "Item / Amount", "Date", "Allocated to "
            }
        ));
        tblDonationList.setPreferredSize(new java.awt.Dimension(627, 423));
        tblDonationList.setRowHeight(40);
        jScrollPane1.setViewportView(tblDonationList);

        pnlRecentDonation.add(jScrollPane1, new org.netbeans.lib.awtextra.AbsoluteConstraints(1, 42, 625, 380));

        lblDonationList.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblDonationList.setText("Donation list ");
        pnlRecentDonation.add(lblDonationList, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 10, 100, 30));

        jLabel3.setForeground(new java.awt.Color(24, 94, 60));
        jLabel3.setText("18 donations ");
        pnlRecentDonation.add(jLabel3, new org.netbeans.lib.awtextra.AbsoluteConstraints(540, 20, -1, -1));

        pnlContent.add(pnlRecentDonation, new org.netbeans.lib.awtextra.AbsoluteConstraints(25, 194, -1, -1));

        pnlRemaing.setBackground(new java.awt.Color(255, 255, 255));
        pnlRemaing.setPreferredSize(new java.awt.Dimension(328, 84));
        pnlRemaing.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jLabel2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/remaning icon.png"))); // NOI18N
        jLabel2.setText("jLabel2");
        jLabel2.setPreferredSize(new java.awt.Dimension(24, 24));
        pnlRemaing.add(jLabel2, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 30, -1, -1));

        lblNumberRemaining.setFont(new java.awt.Font("Segoe UI", 1, 26)); // NOI18N
        lblNumberRemaining.setForeground(new java.awt.Color(150, 95, 5));
        lblNumberRemaining.setText("110");
        lblNumberRemaining.setPreferredSize(new java.awt.Dimension(46, 36));
        pnlRemaing.add(lblNumberRemaining, new org.netbeans.lib.awtextra.AbsoluteConstraints(40, 10, -1, -1));

        lblRemaining.setFont(new java.awt.Font("Segoe UI", 0, 15)); // NOI18N
        lblRemaining.setForeground(new java.awt.Color(100, 112, 105));
        lblRemaining.setText("Remaining ");
        pnlRemaing.add(lblRemaining, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 50, -1, -1));

        pnlContent.add(pnlRemaing, new org.netbeans.lib.awtextra.AbsoluteConstraints(750, 90, -1, -1));

        pnlTotalReived1.setBackground(new java.awt.Color(255, 255, 255));
        pnlTotalReived1.setPreferredSize(new java.awt.Dimension(328, 84));
        pnlTotalReived1.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblTOtalRecivedLogo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/total recived icon.png"))); // NOI18N
        pnlTotalReived1.add(lblTOtalRecivedLogo, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 30, -1, -1));

        lblRecivedDonation.setFont(new java.awt.Font("Segoe UI", 1, 26)); // NOI18N
        lblRecivedDonation.setForeground(new java.awt.Color(24, 94, 60));
        lblRecivedDonation.setText("512");
        pnlTotalReived1.add(lblRecivedDonation, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 10, -1, -1));

        lblTotalrecived.setFont(new java.awt.Font("Segoe UI", 0, 15)); // NOI18N
        lblTotalrecived.setForeground(new java.awt.Color(100, 112, 105));
        lblTotalrecived.setText("Total Received ");
        pnlTotalReived1.add(lblTotalrecived, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 50, -1, 20));

        pnlContent.add(pnlTotalReived1, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 90, -1, -1));

        pnlTotaDistributed.setBackground(new java.awt.Color(255, 255, 255));
        pnlTotaDistributed.setPreferredSize(new java.awt.Dimension(328, 84));
        pnlTotaDistributed.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblDistributedicon.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Distributed icon.png"))); // NOI18N
        lblDistributedicon.setText("jLabel2");
        lblDistributedicon.setPreferredSize(new java.awt.Dimension(24, 24));
        pnlTotaDistributed.add(lblDistributedicon, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 30, -1, -1));

        lblTotalDistributed.setFont(new java.awt.Font("Segoe UI", 1, 26)); // NOI18N
        lblTotalDistributed.setForeground(new java.awt.Color(2, 76, 159));
        lblTotalDistributed.setText("412");
        lblTotalDistributed.setPreferredSize(new java.awt.Dimension(46, 36));
        pnlTotaDistributed.add(lblTotalDistributed, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 10, -1, -1));

        lblTOtalDistributed.setFont(new java.awt.Font("Segoe UI", 0, 15)); // NOI18N
        lblTOtalDistributed.setForeground(new java.awt.Color(100, 112, 105));
        lblTOtalDistributed.setText("Total Distributed ");
        lblTOtalDistributed.setToolTipText("");
        lblTOtalDistributed.setPreferredSize(new java.awt.Dimension(82, 16));
        pnlTotaDistributed.add(lblTOtalDistributed, new org.netbeans.lib.awtextra.AbsoluteConstraints(50, 50, 150, -1));

        pnlContent.add(pnlTotaDistributed, new org.netbeans.lib.awtextra.AbsoluteConstraints(390, 90, -1, -1));

        pblLogDonation.setBackground(new java.awt.Color(255, 255, 255));
        pblLogDonation.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));
        pblLogDonation.setPreferredSize(new java.awt.Dimension(344, 423));
        pblLogDonation.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblTitlrLogDonation.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblTitlrLogDonation.setForeground(new java.awt.Color(24, 94, 60));
        lblTitlrLogDonation.setText("Log donation");
        pblLogDonation.add(lblTitlrLogDonation, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 10, -1, -1));

        lblAllocate.setText("Allocated To");
        pblLogDonation.add(lblAllocate, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 260, -1, -1));

        txtDonorName.setForeground(new java.awt.Color(140, 152, 144));
        txtDonorName.setText("Select relief area ");
        txtDonorName.setPreferredSize(new java.awt.Dimension(331, 36));
        txtDonorName.addActionListener(this::txtDonorNameActionPerformed);
        pblLogDonation.add(txtDonorName, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 280, -1, -1));

        jLabel5.setText(" Donor Full Name *");
        pblLogDonation.add(jLabel5, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 50, -1, -1));

        txtDonorName1.setForeground(new java.awt.Color(140, 152, 144));
        txtDonorName1.setText("Enter donor name ");
        txtDonorName1.setPreferredSize(new java.awt.Dimension(331, 36));
        pblLogDonation.add(txtDonorName1, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 70, -1, -1));

        lblItem.setText("Item / Amount *");
        pblLogDonation.add(lblItem, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 120, -1, -1));

        txtItemAmount.setForeground(new java.awt.Color(140, 152, 144));
        txtItemAmount.setText("e.g Rice 50 kg  ");
        txtItemAmount.setPreferredSize(new java.awt.Dimension(331, 36));
        txtItemAmount.addActionListener(this::txtItemAmountActionPerformed);
        pblLogDonation.add(txtItemAmount, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 140, -1, -1));

        lbldate.setText("Date *");
        pblLogDonation.add(lbldate, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 190, -1, -1));

        TxtDate.setForeground(new java.awt.Color(140, 152, 144));
        TxtDate.setText("DD / MM / YYYY");
        TxtDate.setPreferredSize(new java.awt.Dimension(331, 36));
        TxtDate.addActionListener(this::TxtDateActionPerformed);
        pblLogDonation.add(TxtDate, new org.netbeans.lib.awtextra.AbsoluteConstraints(10, 210, -1, -1));

        jButton2.setBackground(new java.awt.Color(24, 94, 60));
        jButton2.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jButton2.setForeground(new java.awt.Color(255, 255, 255));
        jButton2.setText("Save Donation");
        jButton2.setPreferredSize(new java.awt.Dimension(301, 40));
        pblLogDonation.add(jButton2, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 360, -1, -1));

        pnlContent.add(pblLogDonation, new org.netbeans.lib.awtextra.AbsoluteConstraints(670, 190, -1, -1));

        getContentPane().add(pnlContent, new org.netbeans.lib.awtextra.AbsoluteConstraints(216, 64, 1050, 720));

        setBounds(0, 0, 1280, 800);
    }// </editor-fold>//GEN-END:initComponents

    private void txtDonorNameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtDonorNameActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtDonorNameActionPerformed

    private void txtItemAmountActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtItemAmountActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtItemAmountActionPerformed

    private void TxtDateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TxtDateActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_TxtDateActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTextField TxtDate;
    private javax.swing.JButton btnAidrequest1;
    private javax.swing.JButton btnAllocation;
    private javax.swing.JButton btnDashboard;
    private javax.swing.JButton btnDashboard2;
    private javax.swing.JButton btnDonation;
    private javax.swing.JButton btnFilter;
    private javax.swing.JButton btnInventory;
    private javax.swing.JButton btnProfile;
    private javax.swing.JButton btnReport;
    private javax.swing.JButton btnShelers;
    private javax.swing.JButton btnVolunteer1;
    private javax.swing.JButton jButton2;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblAllocate;
    private javax.swing.JLabel lblBell;
    private javax.swing.JLabel lblDistributedicon;
    private javax.swing.JLabel lblDonationList;
    private javax.swing.JLabel lblFilter;
    private javax.swing.JLabel lblItem;
    private javax.swing.JLabel lblLogo;
    private javax.swing.JLabel lblNitification;
    private javax.swing.JLabel lblNumberRemaining;
    private javax.swing.JLabel lblRecivedDonation;
    private javax.swing.JLabel lblRemaining;
    private javax.swing.JLabel lblRool;
    private javax.swing.JLabel lblSearchicon;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTOtalDistributed;
    private javax.swing.JLabel lblTOtalRecivedLogo;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTitlrLogDonation;
    private javax.swing.JLabel lblTotalDistributed;
    private javax.swing.JLabel lblTotalrecived;
    private javax.swing.JLabel lblUsername;
    private javax.swing.JLabel lbldate;
    private javax.swing.JPanel pblLogDonation;
    private javax.swing.JPanel pnlContent;
    private javax.swing.JPanel pnlRecentDonation;
    private javax.swing.JPanel pnlRemaing;
    private javax.swing.JPanel pnlTotaDistributed;
    private javax.swing.JPanel pnlTotalReived1;
    private javax.swing.JPanel pnl_Sidebar;
    private javax.swing.JPanel pnltopbar;
    private javax.swing.JTable tblDonationList;
    private javax.swing.JButton tnProfile;
    private javax.swing.JTextField txtDonorName;
    private javax.swing.JTextField txtDonorName1;
    private javax.swing.JTextField txtItemAmount;
    private javax.swing.JTextField txtSerch;
    // End of variables declaration//GEN-END:variables
}
