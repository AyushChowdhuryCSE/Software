import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;

public class CrmsApp extends JFrame {

    private static final String[] USERS = { "Sreeja", "Ayush", "Rahul" };
    private static final String[] CATEGORIES = { "Textbooks", "Electronics", "Laboratory Equipment",
            "Sports Items", "Hostel Essentials", "Other" };
    private static final String[] CONDITIONS = { "New", "Good", "Fair", "Poor" };

    private final ResourceListingModule listingModule = new ResourceListingModule();
    private final BorrowingLendingModule borrowingModule = new BorrowingLendingModule();

    private final Map<String, ResourceListingModule.User> listingUsers = new HashMap<>();
    private final Map<String, BorrowingLendingModule.User> borrowUsers = new HashMap<>();
    private final Map<Integer, BorrowingLendingModule.Resource> borrowResources = new HashMap<>();
    private final Map<Integer, Integer> resourceToListing = new HashMap<>();
    private final List<BorrowingLendingModule.Transaction> transactionRows = new ArrayList<>();

    private String currentUser = USERS[0];

    private JComboBox<String> userBox;

    private JComboBox<ResourceListingModule.ListingType> typeBox;
    private JTextField nameField;
    private JTextArea descArea;
    private JComboBox<String> categoryBox;
    private JComboBox<String> conditionBox;
    private JLabel createMessage;

    private JTextField keywordField;
    private JComboBox<String> filterBox;
    private DefaultTableModel searchModel;
    private JTable searchTable;

    private DefaultTableModel myModel;
    private JTable myTable;

    private DefaultTableModel requestModel;
    private JTable requestTable;
    private JTextField returnDateField;

    private DefaultTableModel transactionModel;
    private JTable transactionTable;

    private DefaultListModel<String> notificationModel;

    public CrmsApp() {
        super("Campus Resource Management System - Prototype");

        int id = 1;
        for (String name : USERS) {
            listingUsers.put(name, new ResourceListingModule.User(id, name));
            borrowUsers.put(name, new BorrowingLendingModule.User(id, name));
            id++;
        }

        addListing("Sreeja", ResourceListingModule.ListingType.LEND, "Scientific Calculator",
                "Casio fx-991EX, works well", "Electronics", "Good");
        addListing("Ayush", ResourceListingModule.ListingType.LEND, "Engineering Mathematics Textbook",
                "Higher Engineering Mathematics, 2nd year", "Textbooks", "Fair");
        addListing("Rahul", ResourceListingModule.ListingType.LEND, "Digital Multimeter",
                "Useful for electronics lab", "Laboratory Equipment", "Good");

        setLayout(new BorderLayout());
        add(buildTopBar(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Create Listing", buildCreatePanel());
        tabs.addTab("Search Resources", buildSearchPanel());
        tabs.addTab("My Listings", buildMyListingsPanel());
        tabs.addTab("Borrow Requests", buildRequestsPanel());
        tabs.addTab("Transactions", buildTransactionsPanel());
        tabs.addTab("Notifications", buildNotificationsPanel());
        add(tabs, BorderLayout.CENTER);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000, 640);
        setLocationRelativeTo(null);
        refreshAll();
    }

    private ResourceListingModule.User listingUser() {
        return listingUsers.get(currentUser);
    }

    private BorrowingLendingModule.User borrowUser() {
        return borrowUsers.get(currentUser);
    }

    private ResourceListingModule.Listing addListing(String owner, ResourceListingModule.ListingType type,
            String name, String description,
            String category, String condition) {
        ResourceListingModule.Listing listing = listingModule.createListing(
                listingUsers.get(owner), type, name, description, category, condition);
        if (type == ResourceListingModule.ListingType.LEND) {
            int resourceId = listing.getResource().getId();
            borrowResources.put(listing.getId(), new BorrowingLendingModule.Resource(
                    resourceId, listing.getResource().getName(), borrowUsers.get(owner)));
            resourceToListing.put(resourceId, listing.getId());
        }
        return listing;
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));
        JLabel title = new JLabel("CRMS");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        bar.add(title);
        bar.add(new JLabel("Logged in as:"));
        userBox = new JComboBox<>(USERS);
        userBox.addActionListener(e -> {
            currentUser = (String) userBox.getSelectedItem();
            createMessage.setText(" ");
            refreshAll();
        });
        bar.add(userBox);
        return bar;
    }

    private JPanel buildCreatePanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        typeBox = new JComboBox<>(ResourceListingModule.ListingType.values());
        nameField = new JTextField(30);
        descArea = new JTextArea(4, 30);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        categoryBox = new JComboBox<>(CATEGORIES);
        conditionBox = new JComboBox<>(CONDITIONS);
        createMessage = new JLabel(" ");

        addRow(p, c, 0, "Listing type", typeBox);
        addRow(p, c, 1, "Resource name", nameField);
        addRow(p, c, 2, "Description", new JScrollPane(descArea));
        addRow(p, c, 3, "Category", categoryBox);
        addRow(p, c, 4, "Condition", conditionBox);

        JButton submit = new JButton("Submit Listing");
        submit.addActionListener(e -> onCreateListing());
        c.gridx = 1;
        c.gridy = 5;
        c.fill = GridBagConstraints.NONE;
        p.add(submit, c);

        c.gridy = 6;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(createMessage, c);

        c.gridy = 7;
        c.weighty = 1;
        p.add(new JLabel(), c);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(p, BorderLayout.NORTH);
        return wrapper;
    }

    private void addRow(JPanel p, GridBagConstraints c, int row, String label, JComponent field) {
        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        p.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        p.add(field, c);
    }

    private JPanel buildSearchPanel() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        keywordField = new JTextField(20);
        filterBox = new JComboBox<>(withAll(CATEGORIES));
        JButton search = new JButton("Search");
        search.addActionListener(e -> refreshSearch());
        top.add(new JLabel("Keyword"));
        top.add(keywordField);
        top.add(new JLabel("Category"));
        top.add(filterBox);
        top.add(search);
        p.add(top, BorderLayout.NORTH);

        searchModel = newModel("Listing ID", "Name", "Category", "Condition", "Owner", "Type", "Status");
        searchTable = newTable(searchModel);
        p.add(new JScrollPane(searchTable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton borrow = new JButton("Request to Borrow");
        borrow.addActionListener(e -> onRequestBorrow());
        bottom.add(borrow);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildMyListingsPanel() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        myModel = newModel("Listing ID", "Name", "Category", "Condition", "Type", "Status");
        myTable = newTable(myModel);
        p.add(new JScrollPane(myTable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton edit = new JButton("Edit Selected");
        JButton remove = new JButton("Remove Selected");
        edit.addActionListener(e -> onEditListing());
        remove.addActionListener(e -> onRemoveListing());
        bottom.add(edit);
        bottom.add(remove);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildRequestsPanel() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        requestModel = newModel("Request ID", "Resource", "Borrower", "Status");
        requestTable = newTable(requestModel);
        p.add(new JScrollPane(requestTable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        returnDateField = new JTextField(LocalDate.now().plusDays(7).toString(), 10);
        JButton accept = new JButton("Accept");
        JButton reject = new JButton("Reject");
        accept.addActionListener(e -> onAccept());
        reject.addActionListener(e -> onReject());
        bottom.add(new JLabel("Return date (yyyy-MM-dd)"));
        bottom.add(returnDateField);
        bottom.add(accept);
        bottom.add(reject);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildTransactionsPanel() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        transactionModel = newModel("Transaction ID", "Resource", "Lender", "Borrower", "Return Date", "Status");
        transactionTable = newTable(transactionModel);
        p.add(new JScrollPane(transactionTable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton record = new JButton("Record Return");
        record.addActionListener(e -> onRecordReturn());
        bottom.add(record);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildNotificationsPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        notificationModel = new DefaultListModel<>();
        p.add(new JScrollPane(new JList<>(notificationModel)), BorderLayout.CENTER);
        return p;
    }

    private DefaultTableModel newModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable newTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }

    private String[] withAll(String[] values) {
        String[] out = new String[values.length + 1];
        out[0] = "All";
        System.arraycopy(values, 0, out, 1, values.length);
        return out;
    }

    private int selectedId(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) {
            return -1;
        }
        return (Integer) table.getValueAt(row, 0);
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(this, message, "CRMS", JOptionPane.INFORMATION_MESSAGE);
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "CRMS", JOptionPane.ERROR_MESSAGE);
    }

    private void onCreateListing() {
        try {
            ResourceListingModule.ListingType type = (ResourceListingModule.ListingType) typeBox.getSelectedItem();
            addListing(currentUser, type, nameField.getText(), descArea.getText(),
                    (String) categoryBox.getSelectedItem(), (String) conditionBox.getSelectedItem());
            createMessage.setForeground(new Color(0, 128, 0));
            createMessage.setText("Listing created successfully");
            nameField.setText("");
            descArea.setText("");
            refreshAll();
        } catch (RuntimeException ex) {
            createMessage.setForeground(Color.RED);
            createMessage.setText(ex.getMessage());
        }
    }

    private void onRequestBorrow() {
        int id = selectedId(searchTable);
        if (id < 0) {
            info("Select a listing first");
            return;
        }
        BorrowingLendingModule.Resource resource = borrowResources.get(id);
        if (resource == null) {
            error("Only lending listings can be borrowed");
            return;
        }
        try {
            borrowingModule.sendRequest(borrowUser(), resource);
            info("Borrowing request sent to the lender");
            refreshAll();
        } catch (RuntimeException ex) {
            error(ex.getMessage());
        }
    }

    private void onEditListing() {
        int id = selectedId(myTable);
        if (id < 0) {
            info("Select a listing first");
            return;
        }
        ResourceListingModule.Listing listing = listingModule.getListing(id);
        JTextField desc = new JTextField(listing.getResource().getDescription(), 25);
        JComboBox<String> category = new JComboBox<>(CATEGORIES);
        category.setSelectedItem(listing.getResource().getCategory());
        JComboBox<String> condition = new JComboBox<>(CONDITIONS);
        condition.setSelectedItem(listing.getResource().getCondition());

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Description"));
        form.add(desc);
        form.add(new JLabel("Category"));
        form.add(category);
        form.add(new JLabel("Condition"));
        form.add(condition);

        int choice = JOptionPane.showConfirmDialog(this, form, "Edit Listing",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            listingModule.updateListing(listingUser(), id, listing.getResource().getName(),
                    desc.getText(), (String) category.getSelectedItem(), (String) condition.getSelectedItem());
            refreshAll();
        } catch (RuntimeException ex) {
            error(ex.getMessage());
        }
    }

    private void onRemoveListing() {
        int id = selectedId(myTable);
        if (id < 0) {
            info("Select a listing first");
            return;
        }
        BorrowingLendingModule.Resource resource = borrowResources.get(id);
        if (resource != null && !resource.isAvailable()) {
            error("A resource that is currently borrowed cannot be removed");
            return;
        }
        try {
            listingModule.removeListing(listingUser(), id);
            borrowResources.remove(id);
            refreshAll();
        } catch (RuntimeException ex) {
            error(ex.getMessage());
        }
    }

    private void onAccept() {
        int id = selectedId(requestTable);
        if (id < 0) {
            info("Select a request first");
            return;
        }
        try {
            BorrowingLendingModule.BorrowRequest request = borrowingModule.getRequest(id);
            LocalDate returnDate = LocalDate.parse(returnDateField.getText().trim());
            borrowingModule.acceptRequest(borrowUser(), request, returnDate);
            listingModule.setAvailability(resourceToListing.get(request.getResource().getId()), false);
            info("Request accepted and transaction recorded");
            refreshAll();
        } catch (DateTimeParseException ex) {
            error("Enter the return date as yyyy-MM-dd");
        } catch (RuntimeException ex) {
            error(ex.getMessage());
        }
    }

    private void onReject() {
        int id = selectedId(requestTable);
        if (id < 0) {
            info("Select a request first");
            return;
        }
        try {
            borrowingModule.rejectRequest(borrowUser(), borrowingModule.getRequest(id));
            refreshAll();
        } catch (RuntimeException ex) {
            error(ex.getMessage());
        }
    }

    private void onRecordReturn() {
        int row = transactionTable.getSelectedRow();
        if (row < 0) {
            info("Select a transaction first");
            return;
        }
        BorrowingLendingModule.Transaction transaction = transactionRows.get(row);
        try {
            borrowingModule.recordReturn(borrowUser(), transaction);
            listingModule.setAvailability(resourceToListing.get(transaction.getResource().getId()), true);
            refreshAll();
        } catch (RuntimeException ex) {
            error(ex.getMessage());
        }
    }

    private void refreshAll() {
        refreshSearch();
        refreshMyListings();
        refreshRequests();
        refreshTransactions();
        refreshNotifications();
    }

    private void refreshSearch() {
        searchModel.setRowCount(0);
        String selected = (String) filterBox.getSelectedItem();
        String category = "All".equals(selected) ? null : selected;
        for (ResourceListingModule.Listing l : listingModule.search(keywordField.getText(), category)) {
            ResourceListingModule.Resource r = l.getResource();
            searchModel.addRow(new Object[] { l.getId(), r.getName(), r.getCategory(), r.getCondition(),
                    r.getOwner().getName(), l.getType(), l.getStatus() });
        }
    }

    private void refreshMyListings() {
        myModel.setRowCount(0);
        for (ResourceListingModule.Listing l : listingModule.getListingsOf(listingUser())) {
            ResourceListingModule.Resource r = l.getResource();
            myModel.addRow(new Object[] { l.getId(), r.getName(), r.getCategory(), r.getCondition(),
                    l.getType(), l.getStatus() });
        }
    }

    private void refreshRequests() {
        requestModel.setRowCount(0);
        for (BorrowingLendingModule.BorrowRequest r : borrowingModule.pendingRequestsFor(borrowUser())) {
            requestModel.addRow(new Object[] { r.getId(), r.getResource().getName(),
                    r.getBorrower().getName(), r.getStatus() });
        }
    }

    private void refreshTransactions() {
        transactionModel.setRowCount(0);
        transactionRows.clear();
        for (BorrowingLendingModule.Transaction t : borrowingModule.borrowingHistoryOf(borrowUser())) {
            transactionRows.add(t);
            transactionModel.addRow(new Object[] { t.getId(), t.getResource().getName(),
                    t.getGiver().getName(), t.getReceiver().getName(), t.getReturnDate(), t.getStatus() });
        }
    }

    private void refreshNotifications() {
        notificationModel.clear();
        for (BorrowingLendingModule.Notification n : borrowingModule.notificationsFor(borrowUser())) {
            notificationModel.addElement(n.getMessage());
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new CrmsApp().setVisible(true));
    }
}