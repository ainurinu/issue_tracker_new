package server.model;

import common.enums.Role;

/**
 * Developer — can create and update issues, change status, cannot manage users.
 */
public class Developer extends User {
    private static final long serialVersionUID = 1L;

    public Developer() { super(); this.role = Role.DEVELOPER; }

    public Developer(int id, String username, String passwordHash, String email, String fullName) {
        super(id, username, passwordHash, email, fullName, Role.DEVELOPER);
    }

    @Override public boolean canCreateIssue()  { return true; }
    @Override public boolean canDeleteIssue()  { return false; }
    @Override public boolean canManageUsers()  { return false; }
    @Override public boolean canChangeStatus() { return true; }
}
