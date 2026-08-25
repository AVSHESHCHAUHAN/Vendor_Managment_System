package exception;

/**
 * Custom exception - shows that we design our own error types
 * instead of relying only on generic Java exceptions.
 */
public class VendorNotFoundException extends Exception {
    public VendorNotFoundException(String message) {
        super(message);
    }
}
