package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import enums.OrderStatus;
import exception.VendorNotFoundException;
import model.*;
import service.VendorManagementService;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Thin HTTP layer on top of VendorManagementService.
 * This class does NOT contain business logic - it only:
 *   1) parses incoming requests,
 *   2) calls the existing service/model classes (same OOP code as the
 *      console app in Main.java),
 *   3) serializes the result back as JSON.
 * This separation (UI layer vs service layer vs model layer) is itself
 * good OOP/software-design practice worth mentioning in a viva.
 */
public class WebServer {

    private static final VendorManagementService service = new VendorManagementService();
    private static final String PUBLIC_DIR = "public";

    public static void main(String[] args) throws IOException {
        seedDemoData();

        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // ---- API routes ----
        server.createContext("/api/vendors", WebServer::handleVendors);
        server.createContext("/api/products", WebServer::handleProducts);
        server.createContext("/api/orders", WebServer::handleOrders);
        server.createContext("/api/orders/status", WebServer::handleOrderStatus);
        server.createContext("/api/invoices", WebServer::handleInvoices);
        server.createContext("/api/payments", WebServer::handlePayments);
        server.createContext("/api/ratings", WebServer::handleRatings);
        server.createContext("/api/report", WebServer::handleReport);

        // ---- Static frontend (index.html, style.css, app.js) ----
        server.createContext("/", WebServer::handleStatic);

        server.setExecutor(null);
        server.start();
        System.out.println("Vendor Management System running at http://localhost:" + port);
    }

    // =========================================================
    private static void seedDemoData() {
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
    }

    // =========================================================
    // VENDORS: GET (list) / POST (register)
    private static void handleVendors(HttpExchange ex) throws IOException {
        try {
            if ("GET".equals(ex.getRequestMethod())) {
                List<String> items = new ArrayList<>();
                for (Vendor v : service.getAllVendors()) {
                    items.add(vendorJson(v));
                }
                sendJson(ex, 200, JsonUtil.arr(items));

            } else if ("POST".equals(ex.getRequestMethod())) {
                Map<String, String> f = parseForm(ex);
                Vendor v = new Vendor(
                        require(f, "name"), require(f, "email"), require(f, "password"),
                        require(f, "businessName"), require(f, "gstNumber"), require(f, "category"));
                service.registerVendor(v);
                sendJson(ex, 201, vendorJson(v));
            } else {
                sendJson(ex, 405, JsonUtil.errorJson("Method not allowed"));
            }
        } catch (Exception e) {
            sendJson(ex, 400, JsonUtil.errorJson(e.getMessage()));
        }
    }

    private static String vendorJson(Vendor v) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("id", String.valueOf(v.getUserId()));
        m.put("name", JsonUtil.str(v.getName()));
        m.put("email", JsonUtil.str(v.getEmail()));
        m.put("businessName", JsonUtil.str(v.getBusinessName()));
        m.put("gstNumber", JsonUtil.str(v.getGstNumber()));
        m.put("category", JsonUtil.str(v.getCategory()));
        m.put("productCount", String.valueOf(v.getProducts().size()));
        m.put("avgRating", String.valueOf(v.getAverageRating()));
        return JsonUtil.obj(m);
    }

    // =========================================================
    // PRODUCTS: GET (list, optional ?vendorId=) / POST (add)
    private static void handleProducts(HttpExchange ex) throws IOException {
        try {
            if ("GET".equals(ex.getRequestMethod())) {
                Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
                List<Product> products;
                if (q.containsKey("vendorId")) {
                    Vendor v = service.findVendorById(Integer.parseInt(q.get("vendorId")));
                    products = v.getProducts();
                } else {
                    products = service.getAllProducts();
                }
                List<String> items = new ArrayList<>();
                for (Product p : products) items.add(productJson(p));
                sendJson(ex, 200, JsonUtil.arr(items));

            } else if ("POST".equals(ex.getRequestMethod())) {
                Map<String, String> f = parseForm(ex);
                int vendorId = Integer.parseInt(require(f, "vendorId"));
                Product p = new Product(
                        require(f, "name"), f.getOrDefault("description", ""),
                        Double.parseDouble(require(f, "price")),
                        Integer.parseInt(require(f, "stock")), vendorId);
                service.addProductToVendor(vendorId, p);
                sendJson(ex, 201, productJson(p));
            } else {
                sendJson(ex, 405, JsonUtil.errorJson("Method not allowed"));
            }
        } catch (Exception e) {
            sendJson(ex, 400, JsonUtil.errorJson(e.getMessage()));
        }
    }

    private static String productJson(Product p) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("id", String.valueOf(p.getProductId()));
        m.put("name", JsonUtil.str(p.getName()));
        m.put("description", JsonUtil.str(p.getDescription()));
        m.put("price", String.valueOf(p.getPrice()));
        m.put("stock", String.valueOf(p.getStockQuantity()));
        m.put("vendorId", String.valueOf(p.getVendorId()));
        String vendorName = "";
        try {
            vendorName = service.findVendorById(p.getVendorId()).getBusinessName();
        } catch (Exception ignored) { }
        m.put("vendorName", JsonUtil.str(vendorName));
        return JsonUtil.obj(m);
    }

    // =========================================================
    // ORDERS: GET (list) / POST (create with one line item)
    private static void handleOrders(HttpExchange ex) throws IOException {
        try {
            if ("GET".equals(ex.getRequestMethod())) {
                List<String> items = new ArrayList<>();
                for (PurchaseOrder po : service.getAllOrders()) items.add(orderJson(po));
                sendJson(ex, 200, JsonUtil.arr(items));

            } else if ("POST".equals(ex.getRequestMethod())) {
                Map<String, String> f = parseForm(ex);
                int vendorId = Integer.parseInt(require(f, "vendorId"));
                int productId = Integer.parseInt(require(f, "productId"));
                int qty = Integer.parseInt(require(f, "quantity"));

                Product product = service.findProductById(productId);
                if (product == null) throw new IllegalArgumentException("Product not found");

                PurchaseOrder po = service.createPurchaseOrder(vendorId);
                po.addLine(product, qty);
                sendJson(ex, 201, orderJson(po));
            } else {
                sendJson(ex, 405, JsonUtil.errorJson("Method not allowed"));
            }
        } catch (Exception e) {
            sendJson(ex, 400, JsonUtil.errorJson(e.getMessage()));
        }
    }

    // separate small route: POST /api/orders/status  (orderId, status)
    private static void handleOrderStatus(HttpExchange ex) throws IOException {
        try {
            if (!"POST".equals(ex.getRequestMethod())) {
                sendJson(ex, 405, JsonUtil.errorJson("Method not allowed"));
                return;
            }
            Map<String, String> f = parseForm(ex);
            int orderId = Integer.parseInt(require(f, "orderId"));
            OrderStatus status = OrderStatus.valueOf(require(f, "status").toUpperCase());
            service.updateOrderStatus(orderId, status);
            sendJson(ex, 200, orderJson(service.getOrderById(orderId)));
        } catch (Exception e) {
            sendJson(ex, 400, JsonUtil.errorJson(e.getMessage()));
        }
    }

    private static String orderJson(PurchaseOrder po) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("id", String.valueOf(po.getOrderId()));
        m.put("vendorId", String.valueOf(po.getVendorId()));
        String vendorName = "";
        try {
            vendorName = service.findVendorById(po.getVendorId()).getBusinessName();
        } catch (Exception ignored) { }
        m.put("vendorName", JsonUtil.str(vendorName));
        m.put("status", JsonUtil.str(po.getStatus().toString()));
        m.put("date", JsonUtil.str(po.getOrderDate().toString()));
        m.put("total", String.valueOf(po.getTotalOrderValue()));

        List<String> lines = new ArrayList<>();
        for (PurchaseOrder.OrderLine line : po.getOrderLines()) {
            Map<String, String> lm = new LinkedHashMap<>();
            lm.put("productName", JsonUtil.str(line.getProduct().getName()));
            lm.put("quantity", String.valueOf(line.getQuantity()));
            lm.put("lineTotal", String.valueOf(line.getLineTotal()));
            lines.add(JsonUtil.obj(lm));
        }
        m.put("lines", JsonUtil.arr(lines));
        return JsonUtil.obj(m);
    }

    // =========================================================
    // INVOICES: GET (list) / POST (generate from an order)
    private static void handleInvoices(HttpExchange ex) throws IOException {
        try {
            if ("GET".equals(ex.getRequestMethod())) {
                List<String> items = new ArrayList<>();
                for (Invoice inv : service.getAllInvoices()) items.add(invoiceJson(inv));
                sendJson(ex, 200, JsonUtil.arr(items));

            } else if ("POST".equals(ex.getRequestMethod())) {
                Map<String, String> f = parseForm(ex);
                int orderId = Integer.parseInt(require(f, "orderId"));
                int dueDays = Integer.parseInt(f.getOrDefault("dueDays", "15"));
                PurchaseOrder po = service.getOrderById(orderId);
                if (po == null) throw new IllegalArgumentException("Purchase order not found");
                Invoice inv = service.generateInvoice(po, dueDays);
                sendJson(ex, 201, invoiceJson(inv));
            } else {
                sendJson(ex, 405, JsonUtil.errorJson("Method not allowed"));
            }
        } catch (Exception e) {
            sendJson(ex, 400, JsonUtil.errorJson(e.getMessage()));
        }
    }

    private static String invoiceJson(Invoice inv) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("id", String.valueOf(inv.getInvoiceId()));
        m.put("orderId", String.valueOf(inv.getPurchaseOrderId()));
        m.put("vendorId", String.valueOf(inv.getVendorId()));
        String vendorName = "";
        try {
            vendorName = service.findVendorById(inv.getVendorId()).getBusinessName();
        } catch (Exception ignored) { }
        m.put("vendorName", JsonUtil.str(vendorName));
        m.put("total", String.valueOf(inv.getTotalAmount()));
        m.put("pending", String.valueOf(inv.getPendingAmount()));
        m.put("status", JsonUtil.str(inv.getStatus().toString()));
        m.put("dueDate", JsonUtil.str(inv.getDueDate().toString()));
        return JsonUtil.obj(m);
    }

    // =========================================================
    // PAYMENTS: POST only (record a payment against an invoice)
    private static void handlePayments(HttpExchange ex) throws IOException {
        try {
            if (!"POST".equals(ex.getRequestMethod())) {
                sendJson(ex, 405, JsonUtil.errorJson("Method not allowed"));
                return;
            }
            Map<String, String> f = parseForm(ex);
            int invoiceId = Integer.parseInt(require(f, "invoiceId"));
            double amount = Double.parseDouble(require(f, "amount"));
            Payment.Mode mode = Payment.Mode.valueOf(require(f, "mode").toUpperCase());

            Invoice inv = service.getInvoiceById(invoiceId);
            if (inv == null) throw new IllegalArgumentException("Invoice not found");

            service.recordPayment(inv, amount, mode);
            sendJson(ex, 201, invoiceJson(inv));
        } catch (Exception e) {
            sendJson(ex, 400, JsonUtil.errorJson(e.getMessage()));
        }
    }

    // =========================================================
    // RATINGS: POST only
    private static void handleRatings(HttpExchange ex) throws IOException {
        try {
            if (!"POST".equals(ex.getRequestMethod())) {
                sendJson(ex, 405, JsonUtil.errorJson("Method not allowed"));
                return;
            }
            Map<String, String> f = parseForm(ex);
            int vendorId = Integer.parseInt(require(f, "vendorId"));
            int score = Integer.parseInt(require(f, "score"));
            String remark = f.getOrDefault("remark", "");
            service.rateVendor(vendorId, score, remark);
            sendJson(ex, 201, vendorJson(service.findVendorById(vendorId)));
        } catch (Exception e) {
            sendJson(ex, 400, JsonUtil.errorJson(e.getMessage()));
        }
    }

    // =========================================================
    // REPORT / DASHBOARD: GET only
    private static void handleReport(HttpExchange ex) throws IOException {
        try {
            double totalInvoiced = 0, totalCollected = 0, totalPending = 0;
            for (Invoice inv : service.getAllInvoices()) {
                totalInvoiced += inv.getTotalAmount();
                totalPending += inv.getPendingAmount();
                totalCollected += (inv.getTotalAmount() - inv.getPendingAmount());
            }

            Map<String, String> m = new LinkedHashMap<>();
            m.put("vendorCount", String.valueOf(service.getAllVendors().size()));
            m.put("orderCount", String.valueOf(service.getAllOrders().size()));
            m.put("invoiceCount", String.valueOf(service.getAllInvoices().size()));
            m.put("totalInvoiced", String.valueOf(round2(totalInvoiced)));
            m.put("totalCollected", String.valueOf(round2(totalCollected)));
            m.put("totalPending", String.valueOf(round2(totalPending)));

            List<Vendor> topVendors = new ArrayList<>(service.getAllVendors());
            topVendors.sort((a, b) -> Double.compare(b.getAverageRating(), a.getAverageRating()));
            List<String> topItems = new ArrayList<>();
            for (Vendor v : topVendors.subList(0, Math.min(5, topVendors.size()))) {
                Map<String, String> tv = new LinkedHashMap<>();
                tv.put("name", JsonUtil.str(v.getBusinessName()));
                tv.put("rating", String.valueOf(v.getAverageRating()));
                topItems.add(JsonUtil.obj(tv));
            }
            m.put("topVendors", JsonUtil.arr(topItems));

            sendJson(ex, 200, JsonUtil.obj(m));
        } catch (Exception e) {
            sendJson(ex, 400, JsonUtil.errorJson(e.getMessage()));
        }
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    // =========================================================
    // Static file serving for index.html / style.css / app.js
    private static void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";

        Path filePath = Path.of(PUBLIC_DIR, path).normalize();
        if (!filePath.startsWith(Path.of(PUBLIC_DIR)) || !Files.exists(filePath) || Files.isDirectory(filePath)) {
            sendText(ex, 404, "Not found");
            return;
        }

        String contentType = "text/plain";
        if (path.endsWith(".html")) contentType = "text/html; charset=utf-8";
        else if (path.endsWith(".css")) contentType = "text/css";
        else if (path.endsWith(".js")) contentType = "application/javascript";

        byte[] bytes = Files.readAllBytes(filePath);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    // =========================================================
    // Helpers: request parsing + response writing
    private static Map<String, String> parseForm(HttpExchange ex) throws IOException {
        InputStream is = ex.getRequestBody();
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        is.transferTo(buf);
        return parseQuery(buf.toString(StandardCharsets.UTF_8));
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new LinkedHashMap<>();
        if (query == null || query.isBlank()) return map;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String value = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            map.put(key, value);
        }
        return map;
    }

    private static String require(Map<String, String> f, String key) {
        String v = f.get(key);
        if (v == null || v.isBlank()) {
            throw new IllegalArgumentException("Missing field: " + key);
        }
        return v;
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendText(HttpExchange ex, int status, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
