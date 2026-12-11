import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

public class ResourceListingModule {

    public enum ListingType {
        LEND, SELL, DONATE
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
        private int id;
        private String name;
        private String description;
        private String category;
        private String condition;
        private User owner;
        private boolean available = true;

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public String getCategory() {
            return category;
        }

        public String getCondition() {
            return condition;
        }

        public User getOwner() {
            return owner;
        }

        public boolean isAvailable() {
            return available;
        }
    }

    public static class Listing {
        private int id;
        private Resource resource;
        private ListingType type;
        private String status;
        private LocalDate dateCreated;

        public int getId() {
            return id;
        }

        public Resource getResource() {
            return resource;
        }

        public ListingType getType() {
            return type;
        }

        public String getStatus() {
            return status;
        }

        public LocalDate getDateCreated() {
            return dateCreated;
        }
    }

    private final List<Listing> listings = new ArrayList<>();
    private int nextResourceId = 1;
    private int nextListingId = 1;

    public Listing createListing(User owner, ListingType type, String name,
            String description, String category, String condition) {
        if (owner == null) {
            throw new SecurityException("User must be logged in");
        }
        validate(type, name, description, category, condition);

        Resource resource = new Resource();
        resource.id = nextResourceId++;
        resource.name = name.trim();
        resource.description = description.trim();
        resource.category = category.trim();
        resource.condition = condition.trim();
        resource.owner = owner;

        Listing listing = new Listing();
        listing.id = nextListingId++;
        listing.resource = resource;
        listing.type = type;
        listing.status = "Available";
        listing.dateCreated = LocalDate.now();

        listings.add(listing);
        return listing;
    }

    public Listing updateListing(User user, int listingId, String name,
            String description, String category, String condition) {
        Listing listing = findListing(listingId);
        checkOwner(user, listing);
        validate(listing.type, name, description, category, condition);

        listing.resource.name = name.trim();
        listing.resource.description = description.trim();
        listing.resource.category = category.trim();
        listing.resource.condition = condition.trim();
        return listing;
    }

    public void removeListing(User user, int listingId) {
        Listing listing = findListing(listingId);
        checkOwner(user, listing);
        listings.remove(listing);
    }

    public Listing getListing(int listingId) {
        return findListing(listingId);
    }

    public void setAvailability(int listingId, boolean available) {
        Listing listing = findListing(listingId);
        listing.resource.available = available;
        listing.status = available ? "Available" : "Unavailable";
    }

    public List<Listing> search(String keyword) {
        return search(keyword, null);
    }

    public List<Listing> search(String keyword, String category) {
        List<Listing> result = new ArrayList<>();
        String k = keyword == null ? "" : keyword.trim().toLowerCase();
        for (Listing l : listings) {
            if (!l.status.equals("Available")) {
                continue;
            }
            boolean keywordMatch = l.resource.name.toLowerCase().contains(k)
                    || l.resource.description.toLowerCase().contains(k);
            boolean categoryMatch = category == null
                    || l.resource.category.equalsIgnoreCase(category.trim());
            if (keywordMatch && categoryMatch) {
                result.add(l);
            }
        }
        return result;
    }

    public List<Listing> getListingsOf(User owner) {
        List<Listing> result = new ArrayList<>();
        for (Listing l : listings) {
            if (l.resource.owner == owner) {
                result.add(l);
            }
        }
        return result;
    }

    private Listing findListing(int listingId) {
        for (Listing l : listings) {
            if (l.id == listingId) {
                return l;
            }
        }
        throw new NoSuchElementException("Listing not found");
    }

    private void checkOwner(User user, Listing listing) {
        if (user == null || listing.resource.owner != user) {
            throw new SecurityException("Users can modify only their own listings");
        }
    }

    private void validate(ListingType type, String name, String description,
            String category, String condition) {
        if (type == null || isBlank(name) || isBlank(description)
                || isBlank(category) || isBlank(condition)) {
            throw new IllegalArgumentException("Required information is missing");
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public static void main(String[] args) {
        ResourceListingModule module = new ResourceListingModule();

        User owner = new User(1, "Alice");
        Listing listing = module.createListing(
                owner,
                ListingType.LEND,
                "Cordless Drill",
                "18V cordless drill with battery pack",
                "Tools",
                "Good");

        System.out.println("Created listing #" + listing.getId() + ": "
                + listing.getResource().getName() + " [" + listing.getType() + "] - "
                + listing.getStatus());

        List<Listing> results = module.search("drill", "Tools");
        System.out.println("Search matches for 'drill' in 'Tools': " + results.size());
    }
}
