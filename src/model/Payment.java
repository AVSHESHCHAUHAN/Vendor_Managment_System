package model;

import java.time.LocalDateTime;

/**
 * ASSOCIATION: A Payment always relates to exactly one Invoice (by id),
 * but is a standalone record/object of its own - useful for keeping
 * an audit trail of every transaction, not just a running total.
 */
public class Payment {

    private static int idCounter = 3000;

    public enum Mode { CASH, UPI, BANK_TRANSFER, CHEQUE }

    private final int paymentId;
    private final int invoiceId;
    private final double amount;
    private final Mode mode;
    private final LocalDateTime timestamp;

    public Payment(int invoiceId, double amount, Mode mode) {
        this.paymentId = ++idCounter;
        this.invoiceId = invoiceId;
        this.amount = amount;
        this.mode = mode;
        this.timestamp = LocalDateTime.now();
    }

    public int getPaymentId() {
        return paymentId;
    }

    public int getInvoiceId() {
        return invoiceId;
    }

    public double getAmount() {
        return amount;
    }

    public Mode getMode() {
        return mode;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return "Payment#" + paymentId + " | Invoice#" + invoiceId + " | Rs." + amount
                + " | " + mode + " | " + timestamp.toLocalDate();
    }
}
