import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

public class BorrowingLendingModule {

    public enum RequestStatus {
        PENDING, ACCEPTED, REJECTED
    }

    public static class User {
        private final int id;
        private final String name;

        public User(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }
    }

    public static class Resource {
        private final int id;
        private final String name;
        private final User owner;
        private boolean available = true;

        public Resource(int id, String name, User owner) {
            this.id = id;
            this.name = name;
            this.owner = owner;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public User getOwner() {
            return owner;
        }

        public boolean isAvailable() {
            return available;
        }
    }

    public static class BorrowRequest {
        private int id;
        private User borrower;
        private Resource resource;
        private RequestStatus status = RequestStatus.PENDING;
        private LocalDate returnDate;

        public int getId() {
            return id;
        }

        public User getBorrower() {
            return borrower;
        }

        public Resource getResource() {
            return resource;
        }

        public RequestStatus getStatus() {
            return status;
        }

        public LocalDate getReturnDate() {
            return returnDate;
        }
    }

    public static class Transaction {
        private int id;
        private Resource resource;
        private User giver;
        private User receiver;
        private String type = "BORROW";
        private LocalDate returnDate;
        private String status = "ACTIVE";

        public int getId() {
            return id;
        }

        public Resource getResource() {
            return resource;
        }

        public User getGiver() {
            return giver;
        }

        public User getReceiver() {
            return receiver;
        }

        public String getType() {
            return type;
        }

        public LocalDate getReturnDate() {
            return returnDate;
        }

        public String getStatus() {
            return status;
        }
    }

    public static class Notification {
        private final User to;
        private final String message;

        public Notification(User to, String message) {
            this.to = to;
            this.message = message;
        }

        public User getTo() {
            return to;
        }

        public String getMessage() {
            return message;
        }
    }

    private final List<BorrowRequest> requests = new ArrayList<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private final List<Notification> notifications = new ArrayList<>();
    private int nextRequestId = 1;
    private int nextTransactionId = 1;

    public BorrowRequest sendRequest(User borrower, Resource resource) {
        if (borrower == null) {
            throw new SecurityException("User must be logged in");
        }
        if (resource.owner == borrower) {
            throw new IllegalArgumentException("Cannot borrow your own resource");
        }
        if (!resource.available) {
            throw new IllegalStateException("Resource is unavailable");
        }

        BorrowRequest request = new BorrowRequest();
        request.id = nextRequestId++;
        request.borrower = borrower;
        request.resource = resource;
        requests.add(request);

        notify(resource.owner, "New borrowing request for " + resource.name);
        return request;
    }

    public List<BorrowRequest> pendingRequestsFor(User lender) {
        List<BorrowRequest> result = new ArrayList<>();
        for (BorrowRequest r : requests) {
            if (r.resource.owner == lender && r.status == RequestStatus.PENDING) {
                result.add(r);
            }
        }
        return result;
    }

    public Transaction acceptRequest(User lender, BorrowRequest request, LocalDate returnDate) {
        checkLender(lender, request);
        if (request.status != RequestStatus.PENDING) {
            throw new IllegalStateException("Request is already processed");
        }
        if (!request.resource.available) {
            throw new IllegalStateException("Resource is unavailable");
        }
        if (returnDate == null || !returnDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Return date must be in the future");
        }

        request.status = RequestStatus.ACCEPTED;
        request.returnDate = returnDate;

        Transaction transaction = new Transaction();
        transaction.id = nextTransactionId++;
        transaction.resource = request.resource;
        transaction.giver = lender;
        transaction.receiver = request.borrower;
        transaction.returnDate = returnDate;
        transactions.add(transaction);

        request.resource.available = false;

        notify(request.borrower, "Your request for " + request.resource.name + " was accepted");
        return transaction;
    }

    public void rejectRequest(User lender, BorrowRequest request) {
        checkLender(lender, request);
        if (request.status != RequestStatus.PENDING) {
            throw new IllegalStateException("Request is already processed");
        }
        request.status = RequestStatus.REJECTED;
        notify(request.borrower, "Your request for " + request.resource.name + " was rejected");
    }

    public void recordReturn(User lender, Transaction transaction) {
        if (transaction.giver != lender) {
            throw new SecurityException("Only the lender can record the return");
        }
        if (!transaction.status.equals("ACTIVE")) {
            throw new IllegalStateException("Transaction is not active");
        }
        transaction.status = "COMPLETED";
        transaction.resource.available = true;
        notify(transaction.receiver, "Return of " + transaction.resource.name + " has been recorded");
    }

    public List<Transaction> activeTransactionsOf(User user) {
        return transactionsOf(user, true);
    }

    public List<Transaction> borrowingHistoryOf(User user) {
        return transactionsOf(user, false);
    }

    public List<Notification> notificationsFor(User user) {
        List<Notification> result = new ArrayList<>();
        for (Notification n : notifications) {
            if (n.to == user) {
                result.add(n);
            }
        }
        return result;
    }

    public BorrowRequest getRequest(int requestId) {
        for (BorrowRequest r : requests) {
            if (r.id == requestId) {
                return r;
            }
        }
        throw new NoSuchElementException("Request not found");
    }

    private List<Transaction> transactionsOf(User user, boolean activeOnly) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : transactions) {
            boolean involved = t.giver == user || t.receiver == user;
            if (involved && (!activeOnly || t.status.equals("ACTIVE"))) {
                result.add(t);
            }
        }
        return result;
    }

    private void checkLender(User lender, BorrowRequest request) {
        if (lender == null || request.resource.owner != lender) {
            throw new SecurityException("Only the lender can accept or reject this request");
        }
    }

    private void notify(User to, String message) {
        notifications.add(new Notification(to, message));
    }

    public static void main(String[] args) {
        BorrowingLendingModule module = new BorrowingLendingModule();

        User lender = new User(1, "Alice");
        User borrower = new User(2, "Bob");
        Resource drill = new Resource(1, "Cordless Drill", lender);

        BorrowRequest request = module.sendRequest(borrower, drill);
        System.out.println("Request #" + request.getId() + " status: " + request.getStatus());

        Transaction tx = module.acceptRequest(lender, request, LocalDate.now().plusDays(7));
        System.out.println("Transaction #" + tx.getId() + " (" + tx.getStatus() + "), resource available: "
                + drill.isAvailable());

        module.recordReturn(lender, tx);
        System.out.println("Transaction #" + tx.getId() + " after return (" + tx.getStatus()
                + "), resource available: " + drill.isAvailable());

        System.out.println("Notifications for " + borrower.getName() + ": "
                + module.notificationsFor(borrower).size());
    }
}
