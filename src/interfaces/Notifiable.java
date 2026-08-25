package interfaces;

/**
 * ABSTRACTION + enables POLYMORPHISM:
 * Different classes (Admin, Vendor) implement notify() in their OWN way.
 * When we call notify() on a User reference, Java decides at RUNTIME
 * which version to execute -> this is runtime polymorphism.
 */
public interface Notifiable {
    void notifyUser(String message);
}
