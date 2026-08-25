package service;

import enums.OrderStatus;
import exception.VendorNotFoundException;
import interfaces.Reportable;
import model.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * This is the "hub" of the application.
 *
 * AGGREGATION:
 * VendorManagementService HAS-A collection of Admins, Vendors,
 * Products, PurchaseOrders and Invoices. These objects are created
 * elsewhere and simply held/managed here - classic aggregation.
 *
 * ABSTRACTION:
 * Implements Reportable so it can be used anywhere a generic
 * "reportable" object is expected (e.g. a future ReportExporter).
 */
public class VendorManagementService implements Reportable {

    private final List<Admin> admins = new ArrayList<>();
    private final List<Vendor> vendors = new ArrayList<>();
    private final List<PurchaseOrder> purchaseOrders = new ArrayList<>();
    private final List<Invoice> invoices = new ArrayList<>();
    private final List<Payment> payments = new ArrayList<>();

    // ---------------- Admin ----------------
    public void registerAdmin(Admin admin) {
        admins.add(admin);
    }

    // ---------------- Vendor management ----------------
    public void registerVendor(Vendor vendor) {
        vendors.add(vendor);
        System.out.println("Vendor registered: " + vendor);
    }

    public Vendor findVendorById(int vendorId) throws VendorNotFoundException {
        return vendors.stream()
                .filter(v -> v.getUserId() == vendorId)
                .findFirst()
                .orElseThrow(() -> new VendorNotFoundException("No vendor found with id " + vendorId));
    }

    // Search/Filter: by category (case-insensitive partial match)
    public List<Vendor> searchVendorsByCategory(String keyword) {
        return vendors.stream()
                .filter(v -> v.getCategory().toLowerCase().contains(keyword.toLowerCase()))
                .collect(Collectors.toList());
    }

    // Search/Filter: vendors with rating >= minScore
    public List<Vendor> filterVendorsByMinRating(double minScore) {
        return vendors.stream()
                .filter(v -> v.getAverageRating() >= minScore)
                .collect(Collectors.toList());
    }

    public List<Vendor> getAllVendors() {
        return new ArrayList<>(vendors);
    }

    public List<Admin> getAllAdmins() {
        return new ArrayList<>(admins);
    }

    // ---------------- Product management ----------------
    public void addProductToVendor(int vendorId, Product product) throws VendorNotFoundException {
        Vendor vendor = findVendorById(vendorId);
        vendor.addProduct(product);
    }

    // Used by the web UI to render a flat product table across all vendors
    public List<Product> getAllProducts() {
        List<Product> all = new ArrayList<>();
        for (Vendor v : vendors) {
            all.addAll(v.getProducts());
        }
        return all;
    }

    public Product findProductById(int productId) {
        for (Vendor v : vendors) {
            for (Product p : v.getProducts()) {
                if (p.getProductId() == productId) return p;
            }
        }
        return null;
    }

    public List<Product> searchProductsByName(String keyword) {
        List<Product> result = new ArrayList<>();
        for (Vendor v : vendors) {
            for (Product p : v.getProducts()) {
                if (p.getName().toLowerCase().contains(keyword.toLowerCase())) {
                    result.add(p);
                }
            }
        }
        return result;
    }

    // ---------------- Purchase Orders ----------------
    public PurchaseOrder createPurchaseOrder(int vendorId) throws VendorNotFoundException {
        findVendorById(vendorId); // validates vendor exists
        PurchaseOrder po = new PurchaseOrder(vendorId);
        purchaseOrders.add(po);
        return po;
    }

    public void updateOrderStatus(int orderId, OrderStatus status) {
        for (PurchaseOrder po : purchaseOrders) {
            if (po.getOrderId() == orderId) {
                po.setStatus(status);
                return;
            }
        }
        throw new NoSuchElementException("Purchase order not found: " + orderId);
    }

    public List<PurchaseOrder> getOrdersByVendor(int vendorId) {
        return purchaseOrders.stream()
                .filter(po -> po.getVendorId() == vendorId)
                .collect(Collectors.toList());
    }

    public List<PurchaseOrder> getAllOrders() {
        return new ArrayList<>(purchaseOrders);
    }

    public PurchaseOrder getOrderById(int orderId) {
        return purchaseOrders.stream()
                .filter(po -> po.getOrderId() == orderId)
                .findFirst()
                .orElse(null);
    }

    // ---------------- Invoices & Payments ----------------
    public Invoice generateInvoice(PurchaseOrder po, int dueInDays) {
        Invoice invoice = new Invoice(po.getOrderId(), po.getVendorId(), po.getTotalOrderValue(), dueInDays);
        invoices.add(invoice);
        return invoice;
    }

    public void recordPayment(Invoice invoice, double amount, Payment.Mode mode) {
        invoice.makePayment(amount);              // Payable interface method
        Payment payment = new Payment(invoice.getInvoiceId(), amount, mode);
        invoice.linkPayment(payment);
        payments.add(payment);

        // POLYMORPHISM in action: notifyUser() runs the VENDOR's version
        // automatically because the object's actual runtime type is Vendor.
        try {
            Vendor vendor = findVendorById(invoice.getVendorId());
            vendor.notifyUser("Payment of Rs." + amount + " received for Invoice#" + invoice.getInvoiceId());
        } catch (VendorNotFoundException e) {
            System.out.println("Warning: " + e.getMessage());
        }
    }

    public List<Invoice> getPendingInvoices() {
        return invoices.stream()
                .filter(inv -> !inv.isFullyPaid())
                .collect(Collectors.toList());
    }

    public List<Invoice> getAllInvoices() {
        return new ArrayList<>(invoices);
    }

    public Invoice getInvoiceById(int invoiceId) {
        return invoices.stream()
                .filter(inv -> inv.getInvoiceId() == invoiceId)
                .findFirst()
                .orElse(null);
    }

    // ---------------- Vendor Rating ----------------
    public void rateVendor(int vendorId, int score, String remark) throws VendorNotFoundException {
        Vendor vendor = findVendorById(vendorId);
        vendor.addRating(new VendorRating(vendorId, score, remark));
    }

    /**
     * Notify EVERY user (Admins and Vendors) about something.
     * POLYMORPHISM: this single loop calls notifyUser() on a mixed list
     * of User objects. Java automatically runs Admin's or Vendor's own
     * overridden version depending on each object's actual type -
     * we don't need if/else checks for the type at all.
     */
    public void broadcastNotification(String message) {
        List<User> allUsers = new ArrayList<>();
        allUsers.addAll(admins);
        allUsers.addAll(vendors);
        for (User u : allUsers) {
            u.notifyUser(message); // runtime polymorphism
        }
    }

    // ---------------- Reports / Dashboard ----------------
    @Override
    public String generateReport() {
        double totalRevenue = invoices.stream().mapToDouble(Invoice::getTotalAmount).sum();
        double totalCollected = invoices.stream()
                .mapToDouble(inv -> inv.getTotalAmount() - inv.getPendingAmount())
                .sum();
        double totalPending = invoices.stream().mapToDouble(Invoice::getPendingAmount).sum();

        StringBuilder sb = new StringBuilder();
        sb.append("========== VENDOR MANAGEMENT DASHBOARD ==========\n");
        sb.append("Total Vendors        : ").append(vendors.size()).append("\n");
        sb.append("Total Purchase Orders: ").append(purchaseOrders.size()).append("\n");
        sb.append("Total Invoices       : ").append(invoices.size()).append("\n");
        sb.append(String.format("Total Invoiced Value : Rs.%.2f%n", totalRevenue));
        sb.append(String.format("Total Collected      : Rs.%.2f%n", totalCollected));
        sb.append(String.format("Total Pending Dues   : Rs.%.2f%n", totalPending));
        sb.append("\n-- Top Rated Vendors --\n");
        vendors.stream()
                .sorted((a, b) -> Double.compare(b.getAverageRating(), a.getAverageRating()))
                .limit(5)
                .forEach(v -> sb.append(v.getBusinessName())
                        .append(" -> ").append(v.getAverageRating()).append("/5\n"));
        sb.append("===================================================");
        return sb.toString();
    }
}
