import enums.OrderStatus;
import exception.VendorNotFoundException;
import model.*;
import service.VendorManagementService;

import java.util.List;
import java.util.Scanner;

/**
 * Entry point. Also runs a DEMO seed sequence at startup so the
 * project can be evaluated instantly without manual data entry,
 * then drops into an interactive menu.
 */
public class Main {

    private static final VendorManagementService service = new VendorManagementService();
    private static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        seedDemoData();

        int choice;
        do {
            printMenu();
            choice = readInt("Enter choice: ");
            handleChoice(choice);
        } while (choice != 0);

        System.out.println("Exiting Vendor Management System. Bye!");
    }

    // ---------------------------------------------------------------
    private static void seedDemoData() {
        System.out.println(">>> Seeding demo data...\n");

        Admin admin = new Admin("Rohit", "rohit@nextmove.ai", "admin123", "SUPER_ADMIN");
        service.registerAdmin(admin);

        Vendor v1 = new Vendor("Suresh Kumar", "suresh@rawmaterials.com", "pass1234",
                "Suresh Raw Materials", "GST111", "Raw Material");
        Vendor v2 = new Vendor("Anita Traders", "anita@electro.com", "pass1234",
                "Anita Electronics", "GST222", "Electronics");

        service.registerVendor(v1);
        service.registerVendor(v2);

        try {
            service.addProductToVendor(v1.getUserId(), new Product("Steel Rod", "12mm MS rod", 550.0, 200, v1.getUserId()));
            service.addProductToVendor(v1.getUserId(), new Product("Cement Bag", "50kg OPC", 380.0, 500, v1.getUserId()));
            service.addProductToVendor(v2.getUserId(), new Product("LED Panel", "18W panel light", 220.0, 150, v2.getUserId()));

            PurchaseOrder po1 = service.createPurchaseOrder(v1.getUserId());
            po1.addLine(v1.getProducts().get(0), 10);
            po1.addLine(v1.getProducts().get(1), 20);
            service.updateOrderStatus(po1.getOrderId(), OrderStatus.APPROVED);

            Invoice inv1 = service.generateInvoice(po1, 15);
            service.recordPayment(inv1, 3000.0, Payment.Mode.UPI);

            service.rateVendor(v1.getUserId(), 5, "On-time delivery, good quality");
            service.rateVendor(v1.getUserId(), 4, "Slightly delayed once");
            service.rateVendor(v2.getUserId(), 3, "Average packaging");

        } catch (VendorNotFoundException e) {
            System.out.println("Seed error: " + e.getMessage());
        }

        System.out.println(">>> Demo data ready.\n");
    }

    // ---------------------------------------------------------------
    private static void printMenu() {
        System.out.println("\n================ VENDOR MANAGEMENT SYSTEM ================");
        System.out.println("1.  Register Vendor");
        System.out.println("2.  View All Vendors");
        System.out.println("3.  Add Product to Vendor");
        System.out.println("4.  Search Vendors by Category");
        System.out.println("5.  Filter Vendors by Minimum Rating");
        System.out.println("6.  Search Products by Name");
        System.out.println("7.  Create Purchase Order");
        System.out.println("8.  Update Purchase Order Status");
        System.out.println("9.  View All Purchase Orders");
        System.out.println("10. Generate Invoice for a Purchase Order");
        System.out.println("11. Record Payment against Invoice");
        System.out.println("12. View Pending Invoices");
        System.out.println("13. Rate a Vendor");
        System.out.println("14. Broadcast Notification (Polymorphism demo)");
        System.out.println("15. View Dashboard / Report");
        System.out.println("0.  Exit");
    }

    private static void handleChoice(int choice) {
        try {
            switch (choice) {
                case 1 -> registerVendorFlow();
                case 2 -> service.getAllVendors().forEach(v -> System.out.println(v.getDashboardSummary()));
                case 3 -> addProductFlow();
                case 4 -> {
                    String kw = readString("Category keyword: ");
                    service.searchVendorsByCategory(kw).forEach(System.out::println);
                }
                case 5 -> {
                    double min = readDouble("Minimum rating (0-5): ");
                    service.filterVendorsByMinRating(min).forEach(v ->
                            System.out.println(v.getBusinessName() + " -> " + v.getAverageRating()));
                }
                case 6 -> {
                    String kw = readString("Product keyword: ");
                    service.searchProductsByName(kw).forEach(System.out::println);
                }
                case 7 -> createOrderFlow();
                case 8 -> updateOrderStatusFlow();
                case 9 -> service.getAllOrders().forEach(System.out::println);
                case 10 -> generateInvoiceFlow();
                case 11 -> recordPaymentFlow();
                case 12 -> service.getPendingInvoices().forEach(System.out::println);
                case 13 -> rateVendorFlow();
                case 14 -> {
                    String msg = readString("Broadcast message: ");
                    service.broadcastNotification(msg);
                }
                case 15 -> System.out.println(service.generateReport());
                case 0 -> { /* exit */ }
                default -> System.out.println("Invalid choice.");
            }
        } catch (VendorNotFoundException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Something went wrong: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------
    private static void registerVendorFlow() {
        String name = readString("Contact Name: ");
        String email = readString("Email: ");
        String password = readString("Password (min 4 chars): ");
        String business = readString("Business Name: ");
        String gst = readString("GST Number: ");
        String category = readString("Category: ");
        Vendor v = new Vendor(name, email, password, business, gst, category);
        service.registerVendor(v);
    }

    private static void addProductFlow() throws VendorNotFoundException {
        int vendorId = readInt("Vendor ID: ");
        String name = readString("Product Name: ");
        String desc = readString("Description: ");
        double price = readDouble("Price: ");
        int stock = readInt("Stock Quantity: ");
        service.addProductToVendor(vendorId, new Product(name, desc, price, stock, vendorId));
        System.out.println("Product added.");
    }

    private static void createOrderFlow() throws VendorNotFoundException {
        int vendorId = readInt("Vendor ID: ");
        Vendor vendor = service.findVendorById(vendorId);
        List<Product> products = vendor.getProducts();
        if (products.isEmpty()) {
            System.out.println("This vendor has no products yet.");
            return;
        }
        products.forEach(System.out::println);
        int productId = readInt("Enter Product ID to order: ");
        int qty = readInt("Quantity: ");

        Product chosen = products.stream()
                .filter(p -> p.getProductId() == productId)
                .findFirst()
                .orElse(null);
        if (chosen == null) {
            System.out.println("Invalid product id.");
            return;
        }

        PurchaseOrder po = service.createPurchaseOrder(vendorId);
        po.addLine(chosen, qty);
        System.out.println("Order created: " + po);
    }

    private static void updateOrderStatusFlow() {
        int orderId = readInt("Order ID: ");
        System.out.println("Statuses: PENDING, APPROVED, SHIPPED, DELIVERED, CANCELLED");
        String status = readString("New Status: ").toUpperCase();
        service.updateOrderStatus(orderId, OrderStatus.valueOf(status));
        System.out.println("Status updated.");
    }

    private static void generateInvoiceFlow() {
        int orderId = readInt("Purchase Order ID: ");
        PurchaseOrder po = service.getAllOrders().stream()
                .filter(p -> p.getOrderId() == orderId)
                .findFirst()
                .orElse(null);
        if (po == null) {
            System.out.println("Order not found.");
            return;
        }
        int dueDays = readInt("Payment due in how many days: ");
        Invoice invoice = service.generateInvoice(po, dueDays);
        System.out.println("Invoice generated: " + invoice);
    }

    private static void recordPaymentFlow() {
        int invoiceId = readInt("Invoice ID: ");
        Invoice invoice = service.getAllInvoices().stream()
                .filter(i -> i.getInvoiceId() == invoiceId)
                .findFirst()
                .orElse(null);
        if (invoice == null) {
            System.out.println("Invoice not found.");
            return;
        }
        double amount = readDouble("Payment amount: ");
        System.out.println("Modes: CASH, UPI, BANK_TRANSFER, CHEQUE");
        String mode = readString("Mode: ").toUpperCase();
        service.recordPayment(invoice, amount, Payment.Mode.valueOf(mode));
        System.out.println("Payment recorded. " + invoice);
    }

    private static void rateVendorFlow() throws VendorNotFoundException {
        int vendorId = readInt("Vendor ID: ");
        int score = readInt("Score (1-5): ");
        String remark = readString("Remark: ");
        service.rateVendor(vendorId, score, remark);
        System.out.println("Rating added.");
    }

    // ---------------------------------------------------------------
    private static String readString(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private static int readInt(String prompt) {
        System.out.print(prompt);
        while (!sc.hasNextInt()) {
            System.out.print("Please enter a valid number: ");
            sc.next();
        }
        int val = sc.nextInt();
        sc.nextLine();
        return val;
    }

    private static double readDouble(String prompt) {
        System.out.print(prompt);
        while (!sc.hasNextDouble()) {
            System.out.print("Please enter a valid number: ");
            sc.next();
        }
        double val = sc.nextDouble();
        sc.nextLine();
        return val;
    }
}
