package view;

public class Report_Nawaraj extends javax.swing.JFrame {

    public Report_Nawaraj() {
        initComponents();
    }
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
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
        btnDonation1 = new javax.swing.JButton();
        tnProfile1 = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        pnltopbar = new javax.swing.JPanel();
        lblSearchicon = new javax.swing.JLabel();
        txtSerch = new javax.swing.JTextField();
        btnFilter = new javax.swing.JButton();
        lblFilter = new javax.swing.JLabel();
        btnbadge = new javax.swing.JButton();
        lblBell = new javax.swing.JLabel();
        jButton1 = new javax.swing.JButton();
        btnAvator = new javax.swing.JButton();
        lblUsername = new javax.swing.JLabel();
        lblRool = new javax.swing.JLabel();
        pnlcreatrReport = new javax.swing.JPanel();
        lblReportType = new javax.swing.JLabel();
        lblCreateTitle1 = new javax.swing.JLabel();
        jComboBox1 = new javax.swing.JComboBox<>();
        lblArea = new javax.swing.JLabel();
        txtTodate = new javax.swing.JTextField();
        lblFromDate1 = new javax.swing.JLabel();
        txtFromdate1 = new javax.swing.JTextField();
        lblToDate1 = new javax.swing.JLabel();
        jComboBox2 = new javax.swing.JComboBox<>();
        btnGenerateReport = new javax.swing.JButton();
        onlReportPreview = new javax.swing.JPanel();
        lblPreviewReport = new javax.swing.JLabel();
        lblPreviewRange = new javax.swing.JLabel();
        jButton2 = new javax.swing.JButton();
        jButton3 = new javax.swing.JButton();
        jScrollPane9 = new javax.swing.JScrollPane();
        yblReport = new javax.swing.JTable();
        lblTitle = new javax.swing.JLabel();
        lblSubtitle = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Disaster Relief Resource Management");
        setMaximumSize(new java.awt.Dimension(1280, 800));
        setMinimumSize(new java.awt.Dimension(1280, 800));
        setPreferredSize(new java.awt.Dimension(1280, 800));
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel1.setBackground(new java.awt.Color(237, 242, 236));
        jPanel1.setAlignmentX(0.0F);
        jPanel1.setAlignmentY(0.0F);
        jPanel1.setMaximumSize(new java.awt.Dimension(1280, 800));
        jPanel1.setMinimumSize(new java.awt.Dimension(1280, 800));
        jPanel1.setPreferredSize(new java.awt.Dimension(1280, 800));
        jPanel1.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        pnl_Sidebar.setBackground(new java.awt.Color(255, 255, 255));
        pnl_Sidebar.setPreferredSize(new java.awt.Dimension(210, 770));
        pnl_Sidebar.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        btnReport.setBackground(new java.awt.Color(23, 94, 60));
        btnReport.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnReport.setForeground(new java.awt.Color(255, 255, 255));
        btnReport.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/report icon .png"))); // NOI18N
        btnReport.setText("Reports");
        btnReport.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnReport, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 492, -1, -1));

        btnDashboard.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnDashboard.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/dashboard icon.png"))); // NOI18N
        btnDashboard.setText("Dashboard ");
        btnDashboard.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnDashboard, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 124, -1, -1));

        btnDashboard2.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnDashboard2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/incident icon.png"))); // NOI18N
        btnDashboard2.setText("Incident ");
        btnDashboard2.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnDashboard2, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 170, -1, -1));

        btnAidrequest1.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnAidrequest1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Aid request icon.png"))); // NOI18N
        btnAidrequest1.setText("Aid Requests");
        btnAidrequest1.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnAidrequest1, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 216, -1, -1));

        btnInventory.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnInventory.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/invrntory icon.png"))); // NOI18N
        btnInventory.setText("Inventory");
        btnInventory.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnInventory, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 262, -1, -1));

        btnAllocation.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnAllocation.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Alocation icon .png"))); // NOI18N
        btnAllocation.setText("Allocation ");
        btnAllocation.setPreferredSize(new java.awt.Dimension(186, 38));
        btnAllocation.addActionListener(this::btnAllocationActionPerformed);
        pnl_Sidebar.add(btnAllocation, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 308, -1, -1));

        btnShelers.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnShelers.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Sheletr icon.png"))); // NOI18N
        btnShelers.setText("Shelters ");
        btnShelers.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnShelers, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 354, -1, -1));

        btnVolunteer1.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnVolunteer1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/volunteer icon.png"))); // NOI18N
        btnVolunteer1.setText("Volunteers");
        btnVolunteer1.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnVolunteer1, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 400, -1, -1));

        tnProfile.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tnProfile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/logout icon.png"))); // NOI18N
        tnProfile.setText("LogOut ");
        tnProfile.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(tnProfile, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 712, -1, -1));

        btnDonation1.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        btnDonation1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/donation icon.png"))); // NOI18N
        btnDonation1.setText("Donation ");
        btnDonation1.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(btnDonation1, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 446, -1, -1));

        tnProfile1.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tnProfile1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/profile and seeting icon.png"))); // NOI18N
        tnProfile1.setText("Profile & Settings");
        tnProfile1.setPreferredSize(new java.awt.Dimension(186, 38));
        pnl_Sidebar.add(tnProfile1, new org.netbeans.lib.awtextra.AbsoluteConstraints(12, 548, -1, -1));

        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/logo.png"))); // NOI18N
        pnl_Sidebar.add(jLabel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 10, -1, -1));

        jPanel1.add(pnl_Sidebar, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, -1, 800));

        pnltopbar.setBackground(new java.awt.Color(255, 255, 255));
        pnltopbar.setPreferredSize(new java.awt.Dimension(1069, 60));
        pnltopbar.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblSearchicon.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/searchicon.png"))); // NOI18N
        pnltopbar.add(lblSearchicon, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 20, 30, -1));

        txtSerch.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 1, true), javax.swing.BorderFactory.createEmptyBorder(1, 34, 1, 8)));
        txtSerch.setPreferredSize(new java.awt.Dimension(336, 36));
        txtSerch.addActionListener(this::txtSerchActionPerformed);
        pnltopbar.add(txtSerch, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 12, -1, -1));

        btnFilter.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnFilter.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/bell icon .png"))); // NOI18N
        btnFilter.setText("Filters");
        btnFilter.setPreferredSize(new java.awt.Dimension(92, 36));
        pnltopbar.add(btnFilter, new org.netbeans.lib.awtextra.AbsoluteConstraints(370, 16, -1, 30));

        lblFilter.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Vector (5).png"))); // NOI18N
        lblFilter.setPreferredSize(new java.awt.Dimension(20, 20));
        pnltopbar.add(lblFilter, new org.netbeans.lib.awtextra.AbsoluteConstraints(370, 20, -1, -1));

        btnbadge.setFont(new java.awt.Font("Segoe UI", 1, 10)); // NOI18N
        btnbadge.setText("2");
        btnbadge.setPreferredSize(new java.awt.Dimension(16, 16));
        pnltopbar.add(btnbadge, new org.netbeans.lib.awtextra.AbsoluteConstraints(900, 10, -1, -1));

        lblBell.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/Group (1).png"))); // NOI18N
        lblBell.setPreferredSize(new java.awt.Dimension(28, 28));
        pnltopbar.add(lblBell, new org.netbeans.lib.awtextra.AbsoluteConstraints(842, 18, -1, -1));

        jButton1.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jButton1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/bell icon.png"))); // NOI18N
        jButton1.setText("KA");
        jButton1.setPreferredSize(new java.awt.Dimension(32, 32));
        jButton1.addActionListener(this::jButton1ActionPerformed);
        pnltopbar.add(jButton1, new org.netbeans.lib.awtextra.AbsoluteConstraints(850, 10, 50, 40));

        btnAvator.setBackground(new java.awt.Color(225, 250, 221));
        btnAvator.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnAvator.setForeground(new java.awt.Color(19, 82, 55));
        btnAvator.setText("KA");
        btnAvator.setPreferredSize(new java.awt.Dimension(32, 32));
        btnAvator.addActionListener(this::btnAvatorActionPerformed);
        pnltopbar.add(btnAvator, new org.netbeans.lib.awtextra.AbsoluteConstraints(920, 20, -1, -1));

        lblUsername.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblUsername.setForeground(new java.awt.Color(29, 33, 32));
        lblUsername.setText("Kiran Adhikari");
        pnltopbar.add(lblUsername, new org.netbeans.lib.awtextra.AbsoluteConstraints(960, 0, -1, -1));

        lblRool.setForeground(new java.awt.Color(98, 104, 98));
        lblRool.setText("  Coordinator");
        pnltopbar.add(lblRool, new org.netbeans.lib.awtextra.AbsoluteConstraints(960, 30, 80, -1));

        jPanel1.add(pnltopbar, new org.netbeans.lib.awtextra.AbsoluteConstraints(211, 0, -1, -1));

        pnlcreatrReport.setBackground(new java.awt.Color(255, 255, 255));
        pnlcreatrReport.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(223, 226, 222), 1, true));
        pnlcreatrReport.setPreferredSize(new java.awt.Dimension(347, 458));
        pnlcreatrReport.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblReportType.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblReportType.setForeground(new java.awt.Color(19, 82, 55));
        lblReportType.setText("Report Type *");
        lblReportType.setPreferredSize(new java.awt.Dimension(200, 20));
        pnlcreatrReport.add(lblReportType, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 56, -1, -1));

        lblCreateTitle1.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblCreateTitle1.setForeground(new java.awt.Color(19, 82, 55));
        lblCreateTitle1.setText("Create report");
        lblCreateTitle1.setPreferredSize(new java.awt.Dimension(200, 24));
        pnlcreatrReport.add(lblCreateTitle1, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 18, -1, -1));

        jComboBox1.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All area (Districts)", "- Achham", "- Arghakhanchi", "- Baglung", "- Baitadi", "- Bajhang", "- Bajura", "- Banke", "- Bara", "- Bardiya", "- Bhaktapur", "- Bhojpur", "- Chitwan", "- Dadeldhura", "- Dailekh", "- Dang", "- Darchula", "- Dhading", "- Dhankuta", "- Dhanusha", "- Dolakha", "- Dolpa", "- Doti", "- Gorkha", "- Gulmi", "- Humla", "- Ilam", "- Jajarkot", "- Jhapa", "- Jumla", "- Kailali", "- Kalikot", "- Kanchanpur", "- Kapilvastu", "- Kaski", "- Kathmandu", "- Kavrepalanchok", "- Khotang", "- Lalitpur", "- Lamjung", "- Mahottari", "- Makwanpur", "- Manang", "- Morang", "- Mugu", "- Mustang", "- Myagdi", "- Nawalparasi (West)", "- Nawalpur", "- Nuwakot", "- Okhaldhunga", "- Palpa", "- Panchthar", "- Parbat", "- Parsa", "- Pyuthan", "- Ramechhap", "- Rasuwa", "- Rautahat", "- Rolpa", "- Rukum (East)", "- Rukum (West)", "- Rupandehi", "- Salyan", "- Sankhuwasabha", "- Saptari", "- Sarlahi", "- Sindhuli", "- Sindhupalchok", "- Siraha", "- Solukhumbu", "- Sunsari", "- Surkhet", "- Syangja", "- Tanahun", "- Taplejung", "- Terhathum", "- Udayapur", " ", " ", " ", "- Achham", "- Arghakhanchi", "- Baglung", "- Baitadi", "- Bajhang", "- Bajura", "- Banke", "- Bara", "- Bardiya", "- Bhaktapur", "- Bhojpur", "- Chitwan", "- Dadeldhura", "- Dailekh", "- Dang", "- Darchula", "- Dhading", "- Dhankuta", "- Dhanusha", "- Dolakha", "- Dolpa", "- Doti", "- Gorkha", "- Gulmi", "- Humla", "- Ilam", "- Jajarkot", "- Jhapa", "- Jumla", "- Kailali", "- Kalikot", "- Kanchanpur", "- Kapilvastu", "- Kaski", "- Kathmandu", "- Kavrepalanchok", "- Khotang", "- Lalitpur", "- Lamjung", "- Mahottari", "- Makwanpur", "- Manang", "- Morang", "- Mugu", "- Mustang", "- Myagdi", "- Nawalparasi (West)", "- Nawalpur", "- Nuwakot", "- Okhaldhunga", "- Palpa", "- Panchthar", "- Parbat", "- Parsa", "- Pyuthan", "- Ramechhap", "- Rasuwa", "- Rautahat", "- Rolpa", "- Rukum (East)", "- Rukum (West)", "- Rupandehi", "- Salyan", "- Sankhuwasabha", "- Saptari", "- Sarlahi", "- Sindhuli", "- Sindhupalchok", "- Siraha", "- Solukhumbu", "- Sunsari", "- Surkhet", "- Syangja", "- Tanahun", "- Taplejung", "- Terhathum", "- Udayapur" }));
        jComboBox1.setPreferredSize(new java.awt.Dimension(307, 36));
        pnlcreatrReport.add(jComboBox1, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 270, -1, -1));

        lblArea.setText("Area");
        lblArea.setPreferredSize(new java.awt.Dimension(200, 20));
        pnlcreatrReport.add(lblArea, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 245, -1, -1));

        txtTodate.setText("DD/MM/YYYY");
        txtTodate.setPreferredSize(new java.awt.Dimension(307, 36));
        txtTodate.addActionListener(this::txtTodateActionPerformed);
        pnlcreatrReport.add(txtTodate, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 206, -1, -1));

        lblFromDate1.setText("From date *");
        lblFromDate1.setPreferredSize(new java.awt.Dimension(200, 20));
        pnlcreatrReport.add(lblFromDate1, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 120, -1, -1));

        txtFromdate1.setText("DD/MM/YYYY");
        txtFromdate1.setPreferredSize(new java.awt.Dimension(307, 36));
        txtFromdate1.addActionListener(this::txtFromdate1ActionPerformed);
        pnlcreatrReport.add(txtFromdate1, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 142, -1, -1));

        lblToDate1.setText("To date *");
        lblToDate1.setPreferredSize(new java.awt.Dimension(200, 20));
        pnlcreatrReport.add(lblToDate1, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 184, -1, -1));

        jComboBox2.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Select report type ", "Aid Requests ", "Disaster Incidents", "Resource Inventory & Low Stock", "Resource Allocation & Distribution", "Shelter Occupancy", "Volunteer Assignments", "Donations Summary" }));
        jComboBox2.setPreferredSize(new java.awt.Dimension(307, 36));
        pnlcreatrReport.add(jComboBox2, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 78, -1, -1));

        btnGenerateReport.setBackground(new java.awt.Color(23, 94, 60));
        btnGenerateReport.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnGenerateReport.setForeground(new java.awt.Color(255, 255, 255));
        btnGenerateReport.setText("Generate Report ");
        btnGenerateReport.setPreferredSize(new java.awt.Dimension(307, 40));
        btnGenerateReport.addActionListener(this::btnGenerateReportActionPerformed);
        pnlcreatrReport.add(btnGenerateReport, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 350, -1, -1));

        jPanel1.add(pnlcreatrReport, new org.netbeans.lib.awtextra.AbsoluteConstraints(230, 160, -1, -1));

        onlReportPreview.setBackground(new java.awt.Color(255, 255, 255));
        onlReportPreview.setPreferredSize(new java.awt.Dimension(627, 458));
        onlReportPreview.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblPreviewReport.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblPreviewReport.setForeground(new java.awt.Color(19, 82, 55));
        lblPreviewReport.setText("Report Preview");
        lblPreviewReport.setPreferredSize(new java.awt.Dimension(250, 22));
        onlReportPreview.add(lblPreviewReport, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 14, -1, -1));

        lblPreviewRange.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        lblPreviewRange.setText("Aid Requests Summary ");
        lblPreviewRange.setPreferredSize(new java.awt.Dimension(300, 16));
        onlReportPreview.add(lblPreviewRange, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 40, -1, -1));

        jButton2.setForeground(new java.awt.Color(29, 33, 32));
        jButton2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/print icon.png"))); // NOI18N
        jButton2.setText("Print");
        jButton2.setPreferredSize(new java.awt.Dimension(72, 32));
        jButton2.addActionListener(this::jButton2ActionPerformed);
        onlReportPreview.add(jButton2, new org.netbeans.lib.awtextra.AbsoluteConstraints(412, 16, -1, -1));

        jButton3.setBackground(new java.awt.Color(23, 94, 60));
        jButton3.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        jButton3.setForeground(new java.awt.Color(255, 255, 255));
        jButton3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/download png.png"))); // NOI18N
        jButton3.setText("Download");
        jButton3.setPreferredSize(new java.awt.Dimension(112, 32));
        onlReportPreview.add(jButton3, new org.netbeans.lib.awtextra.AbsoluteConstraints(494, 12, 120, -1));

        yblReport.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        yblReport.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {"Food", "24", "18", "6"},
                {"Medicine", "18", "12", "6"},
                {"Shelter", "15", "9", "6"},
                {"Water", "12", "10", "2"},
                {"Total", "69", "49", "20"}
            },
            new String [] {
                "Aid Type ", "Request", "Completed ", "pending "
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        yblReport.setFillsViewportHeight(true);
        yblReport.setFocusable(false);
        yblReport.setGridColor(new java.awt.Color(226, 229, 225));
        yblReport.setIntercellSpacing(new java.awt.Dimension(0, 1));
        yblReport.setRowHeight(72);
        yblReport.setRowSelectionAllowed(false);
        yblReport.setShowHorizontalLines(true);
        jScrollPane9.setViewportView(yblReport);

        onlReportPreview.add(jScrollPane9, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 70, 640, 390));

        jPanel1.add(onlReportPreview, new org.netbeans.lib.awtextra.AbsoluteConstraints(600, 160, 640, 460));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(30, 90, 56));
        lblTitle.setText("Reports");
        lblTitle.setPreferredSize(new java.awt.Dimension(320, 32));
        jPanel1.add(lblTitle, new org.netbeans.lib.awtextra.AbsoluteConstraints(250, 80, -1, -1));

        lblSubtitle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(107, 114, 110));
        lblSubtitle.setText("Generate, download and print reports");
        lblSubtitle.setPreferredSize(new java.awt.Dimension(420, 20));
        jPanel1.add(lblSubtitle, new org.netbeans.lib.awtextra.AbsoluteConstraints(250, 120, -1, -1));

        getContentPane().add(jPanel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(-5, 15, 1280, 800));

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void txtTodateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtTodateActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtTodateActionPerformed

    private void txtFromdate1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtFromdate1ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtFromdate1ActionPerformed

    private void jButton2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton2ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jButton2ActionPerformed

    private void btnAvatorActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAvatorActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnAvatorActionPerformed

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jButton1ActionPerformed

    private void btnGenerateReportActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGenerateReportActionPerformed


    }//GEN-LAST:event_btnGenerateReportActionPerformed

    private void btnAllocationActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAllocationActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnAllocationActionPerformed

    private void txtSerchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSerchActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtSerchActionPerformed



    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAidrequest1;
    private javax.swing.JButton btnAllocation;
    private javax.swing.JButton btnAvator;
    private javax.swing.JButton btnDashboard;
    private javax.swing.JButton btnDashboard2;
    private javax.swing.JButton btnDonation1;
    private javax.swing.JButton btnFilter;
    private javax.swing.JButton btnGenerateReport;
    private javax.swing.JButton btnInventory;
    private javax.swing.JButton btnReport;
    private javax.swing.JButton btnShelers;
    private javax.swing.JButton btnVolunteer1;
    private javax.swing.JButton btnbadge;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JButton jButton3;
    private javax.swing.JComboBox<String> jComboBox1;
    private javax.swing.JComboBox<String> jComboBox2;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane9;
    private javax.swing.JLabel lblArea;
    private javax.swing.JLabel lblBell;
    private javax.swing.JLabel lblCreateTitle1;
    private javax.swing.JLabel lblFilter;
    private javax.swing.JLabel lblFromDate1;
    private javax.swing.JLabel lblPreviewRange;
    private javax.swing.JLabel lblPreviewReport;
    private javax.swing.JLabel lblReportType;
    private javax.swing.JLabel lblRool;
    private javax.swing.JLabel lblSearchicon;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblToDate1;
    private javax.swing.JLabel lblUsername;
    private javax.swing.JPanel onlReportPreview;
    private javax.swing.JPanel pnl_Sidebar;
    private javax.swing.JPanel pnlcreatrReport;
    private javax.swing.JPanel pnltopbar;
    private javax.swing.JButton tnProfile;
    private javax.swing.JButton tnProfile1;
    private javax.swing.JTextField txtFromdate1;
    private javax.swing.JTextField txtSerch;
    private javax.swing.JTextField txtTodate;
    private javax.swing.JTable yblReport;
    // End of variables declaration//GEN-END:variables
   public void addGenerateListener(java.awt.event.ActionListener listener) {
        btnGenerateReport.addActionListener(listener);
    }
    public void addPrintListener(java.awt.event.ActionListener listener) {
        jButton2.addActionListener(listener);
    }
    public void addDownloadListener(java.awt.event.ActionListener listener) {
        jButton3.addActionListener(listener);
    }
    public javax.swing.JComboBox<String> getReportTypeBox() { return jComboBox2; }
    public javax.swing.JComboBox<String> getAreaBox() { return jComboBox1; }
    public javax.swing.JTextField getFromDateField() { return txtFromdate1; }
    public javax.swing.JTextField getToDateField() { return txtTodate; }
    public javax.swing.JLabel getPreviewLabel() { return lblPreviewRange; }
    public javax.swing.JTable getReportTable() { return yblReport; }