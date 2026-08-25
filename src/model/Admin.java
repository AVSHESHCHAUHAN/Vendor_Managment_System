package model;

import enums.UserRole;

/**
 * INHERITANCE:
 * Admin "IS-A" User. It reuses userId/name/email/password from User
 * and only adds what is unique to an Admin (accessLevel).
 *
 * POLYMORPHISM:
 * getDashboardSummary() and notifyUser() are OVERRIDDEN here with
 * Admin-specific behaviour. When called through a User reference,
 * Java picks THIS version at runtime (runtime/dynamic polymorphism).
 */
public class Admin extends User {

    private String accessLevel; // e.g. "SUPER_ADMIN", "MANAGER"

    public Admin(String name, String email, String password, String accessLevel) {
        super(name, email, password, UserRole.ADMIN);
        this.accessLevel = accessLevel;
    }

    public String getAccessLevel() {
        return accessLevel;
    }

    public void setAccessLevel(String accessLevel) {
        this.accessLevel = accessLevel;
    }

    @Override
    public String getDashboardSummary() {
        return "Admin Dashboard -> " + getName() + " | Access Level: " + accessLevel;
    }

    @Override
    public void notifyUser(String message) {
        System.out.println("[ADMIN ALERT to " + getName() + "]: " + message);
    }
}
