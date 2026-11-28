package com.gsms.service;

import com.gsms.dao.CitizenDAO;
import com.gsms.dao.OfficerDAO;
import com.gsms.dao.UserDAO;
import com.gsms.exception.DataAccessException;
import com.gsms.exception.GsmsException;
import com.gsms.exception.InvalidLoginException;
import com.gsms.exception.ValidationException;
import com.gsms.model.Admin;
import com.gsms.model.Citizen;
import com.gsms.model.Officer;
import com.gsms.model.Person;
import com.gsms.model.Role;
import com.gsms.model.UserAccount;
import com.gsms.util.LoggerUtil;
import com.gsms.util.Session;
import com.gsms.util.Validator;

import java.util.Optional;
import java.util.logging.Logger;

public class AuthService {

    private static final Logger LOG = LoggerUtil.getLogger(AuthService.class);

    private final UserDAO userDAO = new UserDAO();
    private final CitizenDAO citizenDAO = new CitizenDAO();
    private final OfficerDAO officerDAO = new OfficerDAO();

    /** Checks the credentials, loads the user's profile and starts the Session. */
    public UserAccount login(String username, String password) throws GsmsException {
        if (Validator.isBlank(username) || Validator.isBlank(password)) {
            throw new InvalidLoginException("Enter your username and password.");
        }
        Optional<UserAccount> found = userDAO.findByUsername(username);
        // Same message for unknown user and wrong password, so usernames cannot be probed.
        if (found.isEmpty() || !found.get().getPassword().equals(password)) {
            LOG.info("Failed login for '" + username.trim() + "'");
            throw new InvalidLoginException("Wrong username or password.");
        }
        UserAccount user = found.get();
        if (!user.isActive()) {
            throw new InvalidLoginException("This account has been disabled. Contact the administrator.");
        }

        Person profile;
        switch (user.getRole()) {
            case CITIZEN:
                profile = citizenDAO.findById(user.getCitizenId())
                        .orElseThrow(() -> new InvalidLoginException("Citizen profile is missing."));
                break;
            case OFFICER:
                Officer officer = officerDAO.findById(user.getOfficerId())
                        .orElseThrow(() -> new InvalidLoginException("Officer profile is missing."));
                if (!officer.isActive()) {
                    throw new InvalidLoginException("This officer account is inactive.");
                }
                profile = officer;
                break;
            default:
                profile = new Admin(user.getUserId(), user.getUsername());
        }
        userDAO.updateLastLogin(user.getUserId());
        Session.start(user, profile);
        LOG.info("Login: " + user.getUsername() + " as " + user.getRole());
        return user;
    }

    public void logout() {
        LOG.info("Logout: " + Session.getUsername());
        Session.end();
    }

    /** Self-registration: creates the citizen row and its login in one transaction. */
    public UserAccount registerCitizen(Citizen c, String username, String password, String confirm)
            throws GsmsException {
        Validator v = CitizenService.validateCitizen(c, true);
        v.username(username).password(password, confirm);
        if (v.isValid()) {
            v.check(!userDAO.usernameExists(username), "Username '" + username.trim() + "' is already taken.");
            v.check(!citizenDAO.aadhaarExists(c.getAadhaarNumber()), "This Aadhaar number is already registered.");
            v.check(!citizenDAO.bankAccountExists(c.getBankAccount(), -1), "This bank account is already registered.");
        }
        v.throwIfInvalid();

        try {
            return Transaction.run("register citizen", con -> {
                int citizenId = citizenDAO.insert(con, c);
                UserAccount u = new UserAccount();
                u.setUsername(username.trim());
                u.setPassword(password);
                u.setRole(Role.CITIZEN);
                u.setCitizenId(citizenId);
                u.setUserId(userDAO.insert(con, u));
                c.setId(citizenId);
                LOG.info("Registered citizen " + citizenId + " as " + u.getUsername());
                return u;
            });
        } catch (DataAccessException e) {
            if (e.isUniqueViolation()) {
                throw new ValidationException("Username, Aadhaar or bank account is already registered.");
            }
            throw e;
        }
    }

    public void changePassword(String current, String newPassword, String confirm) throws GsmsException {
        UserAccount user = Session.getAccount();
        if (user == null) {
            throw new InvalidLoginException("Please log in first.");
        }
        UserAccount fresh = userDAO.findByUsername(user.getUsername())
                .orElseThrow(() -> new InvalidLoginException("Account not found."));
        Validator v = new Validator();
        v.check(fresh.getPassword().equals(current), "Current password is wrong.");
        v.password(newPassword, confirm);
        v.throwIfInvalid();
        userDAO.updatePassword(user.getUserId(), newPassword);
        user.setPassword(newPassword);
        LOG.info("Password changed for " + user.getUsername());
    }
}
