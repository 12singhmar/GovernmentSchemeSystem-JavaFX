package com.gsms.model;

/** The three kinds of user. Stored as text in user_account.role. */
public enum Role {
    CITIZEN, OFFICER, ADMIN;

    public String label() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }
}
