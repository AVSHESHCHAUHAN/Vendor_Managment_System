package model;

import enums.UserRole;
import java.util.ArrayList;
import java.util.List;

/**
 * INHERITANCE: Vendor extends User, reusing common identity fields.
 *
 * ENCAPSULATION: businessName, gstNumber, products and ratings are
 * private; controlled only through public methods (addProduct,
 * addRating etc.) so invalid data can never sneak in from outside.
 *
 * ASSOCIATION/AGGREGATION:
 * A Vendor "HAS-A" list of Products and a list of VendorRatings.
 * These objects can exist independently of the Vendor conceptually
 * (a Product row could theoretically outlive being linked), which is
 * why this is modeled as aggregation rather than tight composition.
 */
public class Vendor extends User {

    private String businessName;
    private String gstNumber;
    private String category;          // e.g. "Electronics", "Raw Material"
    private final List<Product> products = new ArrayList<>();
    private final List<VendorRating> ratings = new ArrayList<>();

    public Vendor(String name, String email, String password,
                   String businessName, String gstNumber, String category) {
        super(name, email, password, UserRole.VENDOR);
        this.businessName = businessName;
        this.gstNumber = gstNumber;
        this.category = category;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getGstNumber() {
        return gstNumber;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    // ----- Aggregation: Vendor <-> Product -----
    public void addProduct(Product product) {
        products.add(product);
    }

    public List<Product> getProducts() {
        return new ArrayList<>(products); // defensive copy - protects encapsulation
    }

    // ----- Aggregation: Vendor <-> VendorRating -----
    public void addRating(VendorRating rating) {
        ratings.add(rating);
    }

    public List<VendorRating> getRatings() {
        return new ArrayList<>(ratings);
    }

    public double getAverageRating() {
        if (ratings.isEmpty()) return 0.0;
        double sum = 0;
        for (VendorRating r : ratings) {
            sum += r.getScore();
        }
        return Math.round((sum / ratings.size()) * 10.0) / 10.0;
    }

    @Override
    public String getDashboardSummary() {
        return "Vendor Dashboard -> " + businessName + " | Category: " + category
                + " | Products: " + products.size()
                + " | Avg Rating: " + getAverageRating() + "/5";
    }

    @Override
    public void notifyUser(String message) {
        System.out.println("[VENDOR SMS to " + getName() + "]: " + message);
    }
}
