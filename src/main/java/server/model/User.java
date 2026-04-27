package server.model;

import common.dto.UserDTO;
import common.enums.Role;

/**
 * Abstract User — base for Admin, Developer, Tester.
 * Demonstrates inheritance hierarchy + abstraction.
 */
public abstract class User extends BaseEntity {
    private static final long serialVersionUID = 1L;

    protected String username;
    protected String passwordHash;
    protected String email;
    protected String fullName;
    protected Role role;
    protected boolean active;

    protected User() { super(); }

    protected User(int id, String username, String passwordHash,
                   String email, String fullName, Role role) {
        super(id);
        this.username = username;
        this.passwordHash = passwordHash;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.active = true;
    }

    /** Polymorphic: each role defines its own permissions check */
    public abstract boolean canCreateIssue();
    public abstract boolean canDeleteIssue();
    public abstract boolean canManageUsers();
    public abstract boolean canChangeStatus();
    public abstract boolean canAssignIssue();
    public abstract boolean canSeeAllIssues();

    public UserDTO toDTO() {
        return new UserDTO(id, username, email, role, fullName);
    }

    @Override
    public String toLogString() {
        return "User[" + role + "]{id=" + id + ", username=" + username + "}";
    }

    // --- Getters / Setters ---
    public String getUsername() { return username; }
    public void setUsername(String u) { this.username = u; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String p) { this.passwordHash = p; }
    public String getEmail() { return email; }
    public void setEmail(String e) { this.email = e; }
    public String getFullName() { return fullName; }
    public void setFullName(String f) { this.fullName = f; }
    public Role getRole() { return role; }
    public void setRole(Role r) { this.role = r; }
    public boolean isActive() { return active; }
    public void setActive(boolean a) { this.active = a; }
}