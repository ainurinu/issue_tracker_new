package server.model;

import common.enums.Role;

/**
 * Tester — can create issues, cannot delete or manage users.
 * Can change status only to BLOCKED or DONE (enforced in service layer).
 */
public class Tester extends User {
    private static final long serialVersionUID = 1L;

    public Tester() { super(); this.role = Role.TESTER; }

    public Tester(int id, String username, String passwordHash, String email, String fullName) {
        super(id, username, passwordHash, email, fullName, Role.TESTER);
    }

    @Override public boolean canCreateIssue()  { return true; }
    @Override public boolean canDeleteIssue()  { return false; }
    @Override public boolean canManageUsers()  { return false; }
    @Override public boolean canChangeStatus() { return true; }
}
