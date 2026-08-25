package model;

import enums.OrderStatus;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * ASSOCIATION: PurchaseOrder references a Vendor (by id) and a list
 * of OrderLine items (each pointing to a Product). It doesn't own the
 * Vendor or Product objects' lifecycle - just associates with them.
 */
public class PurchaseOrder {

    private static int idCounter = 9000;

    // Small inner class representing one line item - kept simple on purpose
    public static class OrderLine {
        private final Product product;
        private final int quantity;

        public OrderLine(Product product, int quantity) {
            this.product = product;
            this.quantity = quantity;
        }

        public Product getProduct() {
            return product;
        }

        public int getQuantity() {
            return quantity;
        }

        public double getLineTotal() {
            return product.getPrice() * quantity;
        }
    }

    private final int orderId;
    private final int vendorId;
    private final LocalDate orderDate;
    private OrderStatus status;
    private final List<OrderLine> orderLines = new ArrayList<>();

    public PurchaseOrder(int vendorId) {
        this.orderId = ++idCounter;
        this.vendorId = vendorId;
        this.orderDate = LocalDate.now();
        this.status = OrderStatus.PENDING;
    }

    public void addLine(Product product, int quantity) {
        orderLines.add(new OrderLine(product, quantity));
    }

    public double getTotalOrderValue() {
        double total = 0;
        for (OrderLine line : orderLines) {
            total += line.getLineTotal();
        }
        return total;
    }

    public int getOrderId() {
        return orderId;
    }

    public int getVendorId() {
        return vendorId;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public List<OrderLine> getOrderLines() {
        return new ArrayList<>(orderLines);
    }

    @Override
    public String toString() {
        return "PO#" + orderId + " | Vendor#" + vendorId + " | " + status
                + " | Total: Rs." + getTotalOrderValue() + " | Date: " + orderDate;
    }
}
