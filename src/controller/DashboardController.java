package controller;

import dao.*;
import database.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import model.*;
import view.Dashbord_Resq;
import view.Notifications;

/** Coordinates data, filtering and navigation. View contains only presentation and listeners. */
public class DashboardController {
    private static final String SEARCH_TEXT = "Search...";
    private final Dashbord_Resq view;
    private final int userId;
    private final DashboardDao dao;
    private final NotificationDao notificationDao;
    private final DashboardNavigator navigator;
    private List<UrgentRequest> requests = List.of();
    private List<ShelterOccupancy> shelters = List.of();
    private String keyword = "", shelterStatus = "All", aidType = "All";
    private Notifications notifications;
    private boolean busy;

    private record Data(DashboardSummary summary,List<UrgentRequest> requests,
                        List<ShelterOccupancy> shelters,String source,int unread) { }

    /** Positive userId must come from the actual authenticated coordinator login. */
    public DashboardController(Dashbord_Resq view,int userId) {
        this(view,userId,new MySqlConnection());
    }

    public DashboardController(Dashbord_Resq view,int userId,DatabaseConnection database) {
        this.view=view;this.userId=userId;
        this.dao=new DashboardDaoImpl(database,userId<=0);
        this.notificationDao=new NotificationDaoImpl(database);
        this.navigator=new DashboardNavigator(view,dao,this::refresh,this::closeNotifications);
        view.addDashboardListener(e->resetAndRefresh());
        view.addLogoutListener(e->navigator.navigate("Log Out"));
        view.addPageListener(e->navigator.navigate(e.getActionCommand()));
        view.addFiltersListener(e->filter());
        view.addBellListener(e->showNotifications());
        view.addSearchListener(e->search());
        view.addSearchFocusListener(new FocusAdapter(){
            @Override public void focusGained(FocusEvent e){if(SEARCH_TEXT.equals(view.getSearchField().getText()))view.getSearchField().setText("");}
            @Override public void focusLost(FocusEvent e){if(view.getSearchField().getText().isBlank())view.getSearchField().setText(SEARCH_TEXT);}
        });
        view.getSearchField().getDocument().addDocumentListener(new DocumentListener(){
            @Override public void insertUpdate(DocumentEvent e){search();}
            @Override public void removeUpdate(DocumentEvent e){search();}
            @Override public void changedUpdate(DocumentEvent e){search();}
        });
        view.getViewAllRequestsLabel().addMouseListener(new MouseAdapter(){
            @Override public void mouseClicked(MouseEvent event){navigator.navigate("Aid Requests");}
        });
        view.getDistributedValueLabel().setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        view.getDistributedValueLabel().addMouseListener(new MouseAdapter(){
            @Override public void mouseClicked(MouseEvent event){showDistributions();}
        });
        view.getViewAllSheltersLabel().addMouseListener(new MouseAdapter(){
            @Override public void mouseClicked(MouseEvent event){navigator.navigate("Shelters");}
        });
    }

    public void open(){
        showNumbers(new DashboardSummary());
        showTables();
        view.getBadgeLabel().setVisible(false);
        if(userId<=0) {
            setLabel("lblUserName","Classroom preview");
            setLabel("lblUserRole","Demo coordinator");
            setLabel("lblAvatar","DE");
        }
        view.setLocationRelativeTo(null);
        view.setVisible(true);
        refresh();
    }

    private Component find(Component root,String name) {
        if(name.equals(root.getName()))return root;
        if(root instanceof Container p)for(Component child:p.getComponents()){
            Component match=find(child,name);if(match!=null)return match;
        }
        return null;
    }
    private void setLabel(String name,String text) {
        Component c=find(view.getContentPane(),name);
        if(c instanceof JLabel l){l.setText(text);l.setToolTipText(text);}
    }

    private void resetAndRefresh() {
        keyword="";shelterStatus="All";aidType="All";
        view.getSearchField().setText(SEARCH_TEXT);
        refresh();
    }

    /** Never block the event thread waiting for database queries. */
    private void refresh(){
        if(busy)return;
        busy=true;
        new SwingWorker<Data,Void>(){
            @Override protected Data doInBackground(){
                int unread=-1;
                if(userId>0)try{unread=notificationDao.getUnreadCount(userId);}catch(SQLException ignored){}
                return new Data(dao.getSummary(),dao.getUrgentRequests(),dao.getShelterOccupancy(),dao.requestSource(),unread);
            }
            @Override protected void done(){
                busy=false;
                if(!view.isDisplayable())return;
                try{
                    Data data=get();
                    showNumbers(data.summary()==null?new DashboardSummary():data.summary());
                    requests=data.requests()==null?List.of():List.copyOf(data.requests());
                    shelters=data.shelters()==null?List.of():List.copyOf(data.shelters());
                    showTables();
                    view.getRequestsValueLabel().setToolTipText(data.source()+"; all pending requests");
                    view.getUrgentRequestsTable().setToolTipText(data.requests()==null?"Request data unavailable":data.source()+"; urgent priority only");
                    view.getSheltersTable().setToolTipText(data.shelters()==null?"Shelter table unavailable":"All shelter occupancy records; inactive shelters excluded from the available-space total.");
                    view.getBadgeLabel().setText(data.unread()>9?"9+":String.valueOf(Math.max(0,data.unread())));
                    view.getBadgeLabel().setVisible(data.unread()>0);
                    setLabel("lblSubtitle",data.summary()==null?"MySQL unavailable - click Dashboard to retry":"Overview of relief operations");
                }catch(Exception ex){
                    showNumbers(new DashboardSummary());requests=List.of();shelters=List.of();showTables();
                    setLabel("lblSubtitle","Dashboard data unavailable - click Dashboard to retry");
                }
            }
        }.execute();
    }

    private void showNumbers(DashboardSummary summary){
        card(view.getIncidentsValueLabel(),summary.getActiveIncidents(),"Active incidents only; status not yet stored in the published Incident module.");
        card(view.getRequestsValueLabel(),summary.getPendingRequests(),"Pending aid requests.");
        card(view.getLowStockValueLabel(),summary.getLowStockItems(),"Unavailable: no verified persistent inventory quantity and reorder threshold.");
        card(view.getShelterValueLabel(),summary.getShelterSpaceLeft(),"Total remaining capacity in non-inactive shelters.");
        card(view.getVolunteersValueLabel(),summary.getVolunteers(),"Unavailable: volunteer assignment status is not stored.");
        card(view.getDistributedValueLabel(),summary.getItemsDistributed(),"Count of completed GOODS distribution allocations, excluding cash; click to see exact distributed quantities by ward, item and unit.");
    }
    private void card(JLabel label,int value,String hint){
        label.setText(value<0?"-":Integer.toString(value));
        label.setToolTipText(hint);
    }
    private void search(){
        String text=view.getSearchField().getText().trim();
        keyword=SEARCH_TEXT.equals(text)?"":text.toLowerCase(Locale.ROOT);
        showTables();
    }
    private boolean matches(String... values){
        if(keyword.isEmpty())return true;
        for(String value:values)if(value!=null&&value.toLowerCase(Locale.ROOT).contains(keyword))return true;
        return false;
    }

    private void showTables(){
        DefaultTableModel requestModel=(DefaultTableModel)view.getUrgentRequestsTable().getModel();
        requestModel.setRowCount(0);
        for(UrgentRequest r:requests) {
            if(("All".equals(aidType)||aidType.equalsIgnoreCase(r.getAidType()))
                && matches(r.getDisplayId(),r.getRequester(),r.getAidType(),r.getPriority())){
                requestModel.addRow(new Object[]{r.getDisplayId(),r.getRequester(),r.getAidType(),r.getPriority()});
            }
        }
        DefaultTableModel shelterModel=(DefaultTableModel)view.getSheltersTable().getModel();
        shelterModel.setRowCount(0);
        for(ShelterOccupancy s:shelters){
            String occupied=s.getOccupied()+" / "+s.getCapacity();
            if(("All".equals(shelterStatus)||shelterStatus.equals(s.getStatus()))
                &&matches(s.getShelterName(),s.getArea(),occupied,Integer.toString(s.getSpaceLeft()),s.getStatus())){
                shelterModel.addRow(new Object[]{s.getShelterName(),occupied,s.getSpaceLeft(),s.getStatus()});
            }
        }
    }

    private void filter(){
        TreeSet<String> values=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for(UrgentRequest r:requests)if(r.getAidType()!=null)values.add(r.getAidType());
        JComboBox<String> types=new JComboBox<>();
        types.addItem("All");values.forEach(types::addItem);types.setSelectedItem(aidType);
        JComboBox<String> statuses=new JComboBox<>(new String[]{"All","Available","Nearly Full","Full","Inactive"});
        statuses.setSelectedItem(shelterStatus);
        JPanel panel=new JPanel(new GridLayout(0,2,8,8));
        panel.add(new JLabel("Urgent aid type"));panel.add(types);
        panel.add(new JLabel("Shelter status"));panel.add(statuses);
        int answer=JOptionPane.showConfirmDialog(view,panel,"Dashboard filters",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE);
        if(answer==JOptionPane.OK_OPTION){
            aidType=(String)types.getSelectedItem();shelterStatus=(String)statuses.getSelectedItem();showTables();
        }
    }

    private void showDistributions(){
        new SwingWorker<List<DistributedItem>,Void>(){
            @Override protected List<DistributedItem> doInBackground(){return dao.getDistributedItems();}
            @Override protected void done(){
                if(!view.isShowing())return;
                try{
                    List<DistributedItem> items=get();
                    if(items==null){JOptionPane.showMessageDialog(view,"Distributed goods data unavailable.");return;}
                    if(items.isEmpty()){JOptionPane.showMessageDialog(view,"No completed goods distributions yet.");return;}
                    var model=new DefaultTableModel(new Object[]{"Ward","Item","Unit","Quantity distributed"},0){
                        @Override public boolean isCellEditable(int r,int c){return false;}
                    };
                    for(DistributedItem i:items)model.addRow(new Object[]{i.getWard(),i.getItem(),i.getUnit(),i.getQuantity()});
                    JScrollPane pane=new JScrollPane(new JTable(model));pane.setPreferredSize(new Dimension(620,250));
                    JOptionPane.showMessageDialog(view,pane,"Distributed goods by ward",JOptionPane.PLAIN_MESSAGE);
                }catch(Exception e){JOptionPane.showMessageDialog(view,"Could not read completed distributions.");}
            }
        }.execute();
    }

    private void showNotifications(){
        if(userId<=0){
            JOptionPane.showMessageDialog(view,"Notifications require the group's authenticated coordinator session. This is a classroom preview.");
            return;
        }
        if(notifications!=null&&notifications.isDisplayable()){notifications.toFront();return;}
        notifications=new Notifications();
        notifications.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        notifications.addWindowListener(new WindowAdapter(){
            @Override public void windowClosed(WindowEvent e){if(view.isDisplayable())refresh();}
        });
        new NotificationController(notifications,notificationDao,userId).open();
    }

    private void closeNotifications(){
        if(notifications!=null){notifications.dispose();notifications=null;}
    }

    public void close(){closeNotifications();view.dispose();}
}