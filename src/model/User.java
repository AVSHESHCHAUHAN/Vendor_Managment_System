package model;

import enums.UserRole;
import interfaces.Notifiable;

/**
 * ABSTRACTION + INHERITANCE (base class):
 * User is declared "abstract" because a generic "User" should never be
 * created directly in real life - you always create a specific type
 * (Admin or Vendor). Admin and Vendor classes will EXTEND this class
 * and reuse id/name/email/password logic instead of rewriting it.
 *
 * ENCAPSULATION:
 * All fields are PRIVATE. Outside classes cannot touch them directly -
 * they MUST go through public getters/setters, which lets us add
 * validation (see setPassword) in one central place.
 */
public abstract class User implements Notifiable {

    private static int idCounter = 1000;

    private final int userId;
    private String name;
    private String email;
    private String password;   // encapsulated - never exposed directly
    private final UserRole role;

    public User(String name, String email, String password, UserRole role) {
        this.userId = ++idCounter;
        this.name = name;
        this.email = email;
        setPassword(password);   // goes through validation
        this.role = role;
    }

    // ----- Encapsulated getters/setters -----
    public int getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty");
        }
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Invalid email format");
        }
        this.email = email;
    }

    // Password is never returned directly (no getPassword()) - only verified.
    public void setPassword(String password) {
        if (password == null || password.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters");
        }
        this.password = password;
    }

    public boolean checkPassword(String attempt) {
        return this.password.equals(attempt);
    }

    public UserRole getRole() {
        return role;
    }

    /**
     * ABSTRACTION:
     * Every concrete subclass MUST provide its own dashboard summary.
     * There is no "default" implementation here on purpose.
     */
    public abstract String getDashboardSummary();

    @Override
    public String toString() {
        return "[" + role + "] #" + userId + " - " + name + " (" + email + ")";
    }
}
