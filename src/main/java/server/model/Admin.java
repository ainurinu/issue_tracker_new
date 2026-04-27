package server.model;

import common.enums.Role;

/**
 * Admin — full system access.
 * Polymorphism: overrides all permission methods.
 */
public class Admin extends User {
    private static final long serialVersionUID = 1L;

    public Admin() { super(); this.role = Role.ADMIN; }

    public Admin(int id, String username, String passwordHash, String email, String fullName) {
        super(id, username, passwordHash, email, fullName, Role.ADMIN);
    }

    @Override public boolean canCreateIssue()  { return true; }
    @Override public boolean canDeleteIssue()  { return true; }
    @Override public boolean canManageUsers()  { return true; }
    @Override public boolean canChangeStatus() { return true; }
    @Override public boolean canAssignIssue()  { return true; }
    @Override public boolean canSeeAllIssues() { return true; }
}