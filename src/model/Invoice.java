package model;

import enums.PaymentStatus;
import interfaces.Payable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * POLYMORPHISM via interface implementation:
 * Invoice "IS-A" Payable. Anywhere in the code that expects a Payable
 * (e.g. a generic "collect dues" routine), an Invoice object can be
 * passed in, and makePayment()/getPendingAmount() will run THIS
 * class's specific logic automatically.
 *
 * ENCAPSULATION: paidAmount is private and can only change through
 * makePayment(), which also enforces business rules (no overpaying).
 */
public class Invoice implements Payable {

    private static int idCounter = 7000;

    private final int invoiceId;
    private final int purchaseOrderId;
    private final int vendorId;
    private final double totalAmount;
    private double paidAmount;
    private final LocalDate issueDate;
    private final LocalDate dueDate;
    private final List<Payment> payments = new ArrayList<>();

    public Invoice(int purchaseOrderId, int vendorId, double totalAmount, int dueInDays) {
        this.invoiceId = ++idCounter;
        this.purchaseOrderId = purchaseOrderId;
        this.vendorId = vendorId;
        this.totalAmount = totalAmount;
        this.paidAmount = 0;
        this.issueDate = LocalDate.now();
        this.dueDate = issueDate.plusDays(dueInDays);
    }

    public int getInvoiceId() {
        return invoiceId;
    }

    public int getPurchaseOrderId() {
        return purchaseOrderId;
    }

    public int getVendorId() {
        return vendorId;
    }

    @Override
    public double getTotalAmount() {
        return totalAmount;
    }

    @Override
    public double getPendingAmount() {
        return Math.round((totalAmount - paidAmount) * 100.0) / 100.0;
    }

    @Override
    public void makePayment(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive");
        }
        if (amount > getPendingAmount()) {
            throw new IllegalArgumentException("Payment exceeds pending amount");
        }
        this.paidAmount += amount;
    }

    @Override
    public boolean isFullyPaid() {
        return getPendingAmount() <= 0.0;
    }

    public void linkPayment(Payment payment) {
        payments.add(payment);
    }

    public List<Payment> getPayments() {
        return new ArrayList<>(payments);
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public PaymentStatus getStatus() {
        if (isFullyPaid()) return PaymentStatus.PAID;
        if (paidAmount > 0) return PaymentStatus.PARTIALLY_PAID;
        if (LocalDate.now().isAfter(dueDate)) return PaymentStatus.OVERDUE;
        return PaymentStatus.UNPAID;
    }

    @Override
    public String toString() {
        return "Invoice#" + invoiceId + " | PO#" + purchaseOrderId + " | Total: Rs." + totalAmount
                + " | Pending: Rs." + getPendingAmount() + " | Status: " + getStatus()
                + " | Due: " + dueDate;
    }
}
