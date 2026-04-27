package server.model;

import common.enums.Role;

/**
 * Manager — senior staff member.
 * Can create, edit issues and assign them.
 * Cannot delete issues or manage users.
 */
public class Manager extends User {
    private static final long serialVersionUID = 1L;

    public Manager() { super(); this.role = Role.MANAGER; }

    public Manager(int id, String username, String passwordHash, String email, String fullName) {
        super(id, username, passwordHash, email, fullName, Role.MANAGER);
    }

    @Override public boolean canCreateIssue()  { return true; }
    @Override public boolean canDeleteIssue()  { return false; }
    @Override public boolean canManageUsers()  { return false; }
    @Override public boolean canChangeStatus() { return true; }
    @Override public boolean canAssignIssue()  { return true; }
    @Override public boolean canSeeAllIssues() { return true; }
}