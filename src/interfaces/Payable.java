package interfaces;

/**
 * ABSTRACTION:
 * This interface defines a contract (WHAT must be done) without specifying
 * HOW it is done. Any class that "owes money" or "tracks a due amount"
 * (Invoice, PurchaseOrder, etc.) can implement this without exposing
 * internal calculation logic to the outside world.
 */
public interface Payable {
    double getTotalAmount();
    double getPendingAmount();
    void makePayment(double amount);
    boolean isFullyPaid();
}
