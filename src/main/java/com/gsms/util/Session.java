package com.gsms.util;

import com.gsms.exception.InvalidOperationException;
import com.gsms.model.Admin;
import com.gsms.model.Citizen;
import com.gsms.model.Officer;
import com.gsms.model.Person;
import com.gsms.model.Role;
import com.gsms.model.UserAccount;

/**
 * Who is logged in. Static because a desktop app has exactly one user at a time;
 * every screen and service reads the role and id from here.
 */
public final class Session {

    private static UserAccount account;
    private static Person profile;

    private Session() {
    }

    public static void start(UserAccount user, Person person) {
        account = user;
        profile = person;
    }

    public static void end() {
        account = null;
        profile = null;
    }

    public static boolean isLoggedIn() {
        return account != null;
    }

    public static UserAccount getAccount() {
        return account;
    }

    public static Person getProfile() {
        return profile;
    }

    public static String getUsername() {
        return account == null ? "system" : account.getUsername();
    }

    /** Service-layer guard: throws unless the logged-in user has this role. */
    public static void requireRole(Role role) throws InvalidOperationException {
        if (account == null) {
            throw new InvalidOperationException("Please log in first.");
        }
        if (account.getRole() != role) {
            throw new InvalidOperationException("This action is only available to " + role.label() + " users.");
        }
    }

    public static Citizen requireCitizen() throws InvalidOperationException {
        requireRole(Role.CITIZEN);
        return (Citizen) profile;
    }

    public static Officer requireOfficer() throws InvalidOperationException {
        requireRole(Role.OFFICER);
        return (Officer) profile;
    }

    public static Admin requireAdmin() throws InvalidOperationException {
        requireRole(Role.ADMIN);
        return (Admin) profile;
    }

    /** Keeps the cached profile in step after the user edits it. */
    public static void refreshProfile(Person person) {
        profile = person;
    }
}
