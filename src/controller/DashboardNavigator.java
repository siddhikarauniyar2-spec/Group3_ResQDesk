package controller;

import dao.DashboardDao;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import view.Dashbord_Resq;

/** One navigation adapter for the Dashboard and the verified, unchanged teammate screens. */
final class DashboardNavigator {
    private static final Color GREEN = new Color(24,94,60);
    private static final Color DARK = new Color(37,44,41);
    private final Dashbord_Resq dashboard;
    private final DashboardDao dao;
    private final Runnable refresh, closeNotifications;
    private final Map<String,TeamModuleLoader> modules = new HashMap<>();
    private JFrame page;
    private String active = "Dashboard";
    private boolean loggedOut;

    DashboardNavigator(Dashbord_Resq dashboard, DashboardDao dao, Runnable refresh,
                       Runnable closeNotifications) {
        this.dashboard=dashboard; this.dao=dao;
        this.refresh=refresh; this.closeNotifications=closeNotifications;
    }

    static String destination(String text) {
        if(text==null) return null;
        String key=text.replaceAll("<[^>]+>","").trim().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");
        return switch(key) {
            case "dashboard","home" -> "Dashboard";
            case "incident","incidents" -> "Incident";
            case "aid request","aid requests" -> "Aid Requests";
            case "inventory" -> "Inventory";
            case "allocation","allocations" -> "Allocation";
            case "shelter","shelters" -> "Shelters";
            case "volunteer","volunteers" -> "Volunteers";
            case "donation","donations" -> "Donations";
            case "report","reports" -> "Reports";
            case "profile & settings","profile and settings","profile" -> "Profile & Settings";
            case "log out","logout" -> "Log Out";
            default -> null;
        };
    }

    private JFrame parent() { return page==null ? dashboard : page; }

    void navigate(String requested) {
        String name=destination(requested);
        if(name==null || loggedOut) return;
        if("Log Out".equals(name)) { logout(); return; }
        if("Dashboard".equals(name)) { returnDashboard(); return; }
        if(name.equals(active)) return;
        String reason=dao.unavailableReason(name);
        if(reason!=null) { message(name+" is not connected.\n"+reason); return; }
        try {
            JFrame next=switch(name) {
                case "Incident" -> create("incident","view.Incident","controller.IncidentController",true);
                case "Aid Requests" -> create("aid-shelter","view.AidRequestManagement","controller.AidRequestsController",false);
                case "Shelters" -> create("aid-shelter","view.ShelterManagement","controller.ShelterController",false);
                case "Donations" -> create("donation","view.Donation","controller.DonationController",true);
                default -> null;
            };
            if(next==null) { message(name+" has not passed verification."); return; }
            closeNotifications.run();
            JFrame previous=page;
            page=next; active=name;
            wireSidebar(next,name);
            next.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            next.addWindowListener(new WindowAdapter(){
                @Override public void windowClosed(WindowEvent event) {
                    if(page==next&&!loggedOut) {page=null;active="Dashboard";dashboard.setVisible(true);refresh.run();}
                }
            });
            next.setLocationRelativeTo(null);
            next.setVisible(true);
            dashboard.setVisible(false);
            if(previous!=null) previous.dispose();
            next.toFront();
        } catch(ReflectiveOperationException|java.io.IOException|RuntimeException|LinkageError ex) {
            System.err.println("Navigation could not open "+name+": "+ex.getClass().getSimpleName());
            message(name+" could not be opened safely. The Dashboard has not been closed.");
        }
    }

    private TeamModuleLoader loader(String module)throws java.io.IOException {
        TeamModuleLoader l=modules.get(module);
        if(l==null){l=TeamModuleLoader.open(module);modules.put(module,l);}
        return l;
    }

    private JFrame create(String module,String template,String controller,boolean open)
            throws ReflectiveOperationException,java.io.IOException {
        TeamModuleLoader l=loader(module);
        Class<?> type=l.loadClass(template);
        JFrame frame=(JFrame)type.getConstructor().newInstance();
        try {
            if(controller!=null) {
                Object c=l.loadClass(controller).getConstructor(type).newInstance(frame);
                if(open) c.getClass().getMethod("open").invoke(c);
                else frame.setVisible(true);
            }
            return frame;
        } catch(ReflectiveOperationException|RuntimeException|LinkageError e) {
            frame.dispose(); throw e;
        }
    }

    private void returnDashboard() {
        JFrame previous=page;page=null;active="Dashboard";
        if(previous!=null)previous.dispose();
        dashboard.setVisible(true);dashboard.toFront();refresh.run();
    }

    private void logout() {
        if(JOptionPane.showConfirmDialog(parent(),"Log out and return to the landing page?",
                "Log Out",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        try {
            JFrame landing=create("landing","view.LandingPage",null,false);
            loggedOut=true;
            closeNotifications.run();
            JFrame previous=page;page=null;
            if(previous!=null)previous.dispose();
            dashboard.dispose();
            landing.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            landing.setLocationRelativeTo(null);landing.setVisible(true);
        } catch(ReflectiveOperationException|java.io.IOException|RuntimeException|LinkageError ex) {
            message("The landing page could not be opened. Your current page is unchanged.");
        }
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(parent(),text,"ResQDesk",JOptionPane.INFORMATION_MESSAGE);
    }

    /** Only sidebar navigation is replaced at runtime; no SQL or form action is altered. */
    private void wireSidebar(JFrame frame,String selected) {
        Map<AbstractButton,String> named=new IdentityHashMap<>();
        for(Field field:frame.getClass().getDeclaredFields()) {
            if(!AbstractButton.class.isAssignableFrom(field.getType()))continue;
            try {
                field.setAccessible(true);
                AbstractButton button=(AbstractButton)field.get(frame);
                if(button==null)continue;
                String dest=destination(button.getText());
                if(dest==null) dest=destinationFromField(field.getName());
                if(dest!=null) named.put(button,dest);
            } catch(ReflectiveOperationException|RuntimeException ignored) { }
        }
        for(var entry:named.entrySet()){
            AbstractButton button=entry.getKey();String dest=entry.getValue();
            if(!SwingUtilities.isDescendingFrom(button,frame.getContentPane()))continue;
            Point point=SwingUtilities.convertPoint(button,0,0,frame.getContentPane());
            if(point.x>250 || point.x<0)continue;
            for(ActionListener old:button.getActionListeners())button.removeActionListener(old);
            button.addActionListener(e->navigate(dest));
            boolean isActive=selected.equals(dest);
            button.setUI(new SidebarUI(isActive));
            button.setContentAreaFilled(false);button.setOpaque(false);button.setBorderPainted(false);
            button.setForeground(isActive?Color.WHITE:DARK);
            button.setBackground(isActive?GREEN:Color.WHITE);
            button.setFocusPainted(false);
            if(isActive&&button.getIcon()!=null)button.setIcon(whiteIcon(button.getIcon()));
            button.setToolTipText(dest);
        }
    }

    private String destinationFromField(String field) {
        String n=field.toLowerCase(Locale.ROOT);
        if(n.equals("btndashboard2"))return "Incident";
        if(n.equals("tnprofile"))return "Log Out";
        if(n.equals("tnprofile1"))return "Profile & Settings";
        if(n.startsWith("btndashboard"))return "Dashboard";
        if(n.startsWith("btnincident"))return "Incident";
        if(n.startsWith("btnaidrequest"))return "Aid Requests";
        if(n.startsWith("btninventory"))return "Inventory";
        if(n.startsWith("btnallocation"))return "Allocation";
        if(n.startsWith("btnshel"))return "Shelters";
        if(n.startsWith("btnvolunteer"))return "Volunteers";
        if(n.startsWith("btndonation"))return "Donations";
        if(n.startsWith("btnreport"))return "Reports";
        if(n.startsWith("btnprofile"))return "Profile & Settings";
        if(n.startsWith("btnlogout"))return "Log Out";
        return null;
    }

    private Icon whiteIcon(Icon icon) {
        int w=icon.getIconWidth(),h=icon.getIconHeight();
        if(w<1||h<1||w>80||h>80)return icon;
        BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=image.createGraphics();icon.paintIcon(null,g,0,0);g.dispose();
        int transparent=0;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)if((image.getRGB(x,y)>>>24)<25)transparent++;
        if(transparent<w*h/10)return icon;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)image.setRGB(x,y,(image.getRGB(x,y)&0xff000000)|0xffffff);
        return new ImageIcon(image);
    }

    private static final class SidebarUI extends BasicButtonUI {
        private final boolean active;
        SidebarUI(boolean active){this.active=active;}
        @Override public void paint(Graphics g,JComponent c) {
            if(active){
                Graphics2D g2=(Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(GREEN);g2.fillRoundRect(0,0,c.getWidth(),c.getHeight(),12,12);g2.dispose();
            }
            super.paint(g,c);
        }
    }
}