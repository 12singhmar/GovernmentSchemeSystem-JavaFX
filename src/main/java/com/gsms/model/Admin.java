package com.gsms.model;

/** Admins have no profile table of their own; id is the user_account id. */
public class Admin extends Person {

    public Admin(int userId, String username) {
        super(userId, username);
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }
}
