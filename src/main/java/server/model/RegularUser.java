package server.model;

import common.enums.Role;

/**
 * RegularUser — standard client or employee.
 * Can only create complaints/issues and comment on their own.
 * Cannot assign, delete, change status, or see other users' issues.
 */
public class RegularUser extends User {
    private static final long serialVersionUID = 1L;

    public RegularUser() { super(); this.role = Role.USER; }

    public RegularUser(int id, String username, String passwordHash, String email, String fullName) {
        super(id, username, passwordHash, email, fullName, Role.USER);
    }

    @Override public boolean canCreateIssue()  { return true; }
    @Override public boolean canDeleteIssue()  { return false; }
    @Override public boolean canManageUsers()  { return false; }
    @Override public boolean canChangeStatus() { return false; }
    @Override public boolean canAssignIssue()  { return false; }
    @Override public boolean canSeeAllIssues() { return false; }
}