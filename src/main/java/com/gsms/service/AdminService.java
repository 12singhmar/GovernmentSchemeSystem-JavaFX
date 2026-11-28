package com.gsms.service;

import com.gsms.dao.AuditDAO;
import com.gsms.dao.CitizenDAO;
import com.gsms.dao.DepartmentDAO;
import com.gsms.dao.EligibilityRuleDAO;
import com.gsms.dao.FundDAO;
import com.gsms.dao.OfficerDAO;
import com.gsms.dao.SchemeDAO;
import com.gsms.dao.UserDAO;
import com.gsms.exception.DataAccessException;
import com.gsms.exception.GsmsException;
import com.gsms.exception.InvalidOperationException;
import com.gsms.exception.ValidationException;
import com.gsms.model.AuditEntry;
import com.gsms.model.Citizen;
import com.gsms.model.Department;
import com.gsms.model.EligibilityRule;
import com.gsms.model.FundPool;
import com.gsms.model.Officer;
import com.gsms.model.Role;
import com.gsms.model.Scheme;
import com.gsms.model.UserAccount;
import com.gsms.util.LoggerUtil;
import com.gsms.util.Session;
import com.gsms.util.Validator;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;

/** Everything on the Admin dashboard. Every method checks the caller is an admin. */
public class AdminService {

    private static final Logger LOG = LoggerUtil.getLogger(AdminService.class);
    private static final Set<String> CATEGORIES = Set.of("SC", "ST", "OBC", "GEN");

    private final DepartmentDAO departmentDAO = new DepartmentDAO();
    private final SchemeDAO schemeDAO = new SchemeDAO();
    private final EligibilityRuleDAO ruleDAO = new EligibilityRuleDAO();
    private final FundDAO fundDAO = new FundDAO();
    private final OfficerDAO officerDAO = new OfficerDAO();
    private final CitizenDAO citizenDAO = new CitizenDAO();
    private final UserDAO userDAO = new UserDAO();
    private final AuditDAO auditDAO = new AuditDAO();

    // ================================================================ departments

    public List<Department> departments() throws GsmsException {
        Session.requireAdmin();
        return departmentDAO.findAll();
    }

    public void saveDepartment(Department d) throws GsmsException {
        Session.requireAdmin();
        Validator v = new Validator()
                .required("Department name", d.getName()).maxLength("Department name", d.getName(), 100)
                .required("Code", d.getCode()).maxLength("Code", d.getCode(), 10)
                .required("Ministry", d.getMinistry());
        if (d.getEstablishedYear() != null) {
            v.range("Established year", d.getEstablishedYear(), 1947, LocalDate.now().getYear());
        }
        v.throwIfInvalid();
        try {
            if (d.getId() == 0) {
                d.setId(departmentDAO.insert(d));
            } else {
                departmentDAO.update(d);
            }
            LOG.info("Department saved: " + d.getCode() + " by " + Session.getUsername());
        } catch (DataAccessException e) {
            if (e.isUniqueViolation()) {
                throw new ValidationException("Another department already uses that name or code.");
            }
            throw e;
        }
    }

    public void deleteDepartment(int id) throws GsmsException {
        Session.requireAdmin();
        try {
            departmentDAO.delete(id);
            LOG.info("Department " + id + " deleted by " + Session.getUsername());
        } catch (DataAccessException e) {
            if (e.isForeignKeyViolation()) {
                throw new InvalidOperationException("This department still owns schemes or officers, so it cannot be deleted.");
            }
            throw e;
        }
    }

    // ================================================================ schemes, rules, fund pools

    public List<Scheme> schemes() throws GsmsException {
        Session.requireAdmin();
        return schemeDAO.findAll();
    }

    /** Saves the scheme, its eligibility rule and its fund pool together (one transaction). */
    public Scheme saveScheme(Scheme s) throws GsmsException {
        Session.requireAdmin();
        validateScheme(s);
        boolean creating = s.getId() == 0;
        try {
            int id = Transaction.run("save scheme", con -> {
                int schemeId = s.getId();
                if (creating) {
                    schemeId = schemeDAO.insert(con, s);
                } else {
                    schemeDAO.update(con, s);
                }
                s.getRule().setSchemeId(schemeId);
                ruleDAO.save(con, s.getRule());

                FundPool pool = s.getFundPool();
                pool.setSchemeId(schemeId);
                Optional<FundPool> existing = fundDAO.findByScheme(con, schemeId);
                if (existing.isPresent() && pool.getTotalBudget() < existing.get().getDisbursedAmount()) {
                    throw new ValidationException(String.format(
                            "Budget cannot be lower than the Rs.%,.2f already paid out.", existing.get().getDisbursedAmount()));
                }
                fundDAO.saveBudget(con, pool);
                return schemeId;
            });
            LOG.info("Scheme " + id + " saved by " + Session.getUsername());
            return schemeDAO.findById(id).orElseThrow();
        } catch (DataAccessException e) {
            if (e.isUniqueViolation()) {
                throw new ValidationException("Another scheme already uses that name or code.");
            }
            throw e;
        }
    }

    private void validateScheme(Scheme s) throws ValidationException {
        Validator v = new Validator()
                .required("Scheme name", s.getName()).maxLength("Scheme name", s.getName(), 150)
                .required("Scheme code", s.getCode()).maxLength("Scheme code", s.getCode(), 20)
                .check(s.getDepartmentId() > 0, "Select a department.")
                .maxLength("Description", s.getDescription(), 500)
                .required("Launch date", s.getLaunchDate())
                .positive("Base benefit", s.getBaseBenefitAmount())
                .check(s.getMaxBenefitAmount() >= s.getBaseBenefitAmount(), "Maximum benefit must be at least the base benefit.");
        if (s.getLaunchDate() != null && s.getEndDate() != null) {
            v.check(!s.getEndDate().isBefore(s.getLaunchDate()), "End date cannot be before the launch date.");
        }
        EligibilityRule r = s.getRule();
        if (r == null) {
            v.error("Eligibility rules are required.");
        } else {
            v.range("Minimum age", r.getMinAge(), 0, 120).range("Maximum age", r.getMaxAge(), 0, 120)
                    .check(r.getMaxAge() >= r.getMinAge(), "Maximum age must be at least the minimum age.")
                    .nonNegative("Minimum income", r.getMinIncome())
                    .check(r.getMaxIncome() == null || r.getMaxIncome() >= r.getMinIncome(),
                            "Maximum income must be at least the minimum income.")
                    .nonNegative("Minimum land", r.getMinLandAcres());
            if (!"ALL".equals(r.getAllowedCategories())) {
                v.check(!r.getCategorySet().isEmpty() && CATEGORIES.containsAll(r.getCategorySet()),
                        "Allowed categories must be ALL or a list from SC, ST, OBC, GEN.");
            }
        }
        if (s.getFundPool() == null) {
            v.error("A budget is required.");
        } else {
            v.financialYear(s.getFundPool().getFinancialYear()).positive("Total budget", s.getFundPool().getTotalBudget());
        }
        v.throwIfInvalid();
    }

    public void setSchemeActive(int schemeId, boolean active) throws GsmsException {
        Session.requireAdmin();
        schemeDAO.setActive(schemeId, active);
        LOG.info("Scheme " + schemeId + (active ? " activated" : " deactivated") + " by " + Session.getUsername());
    }

    public void deleteScheme(int schemeId) throws GsmsException {
        Session.requireAdmin();
        try {
            schemeDAO.delete(schemeId);
            LOG.info("Scheme " + schemeId + " deleted by " + Session.getUsername());
        } catch (DataAccessException e) {
            if (e.isForeignKeyViolation()) {
                throw new InvalidOperationException("Citizens have applied to this scheme, so it cannot be deleted. Deactivate it instead.");
            }
            throw e;
        }
    }

    // ================================================================ officers

    public List<Officer> officers() throws GsmsException {
        Session.requireAdmin();
        return officerDAO.findAll();
    }

    /** New officer: password required, and the officer row and login are created in one transaction. */
    public Officer saveOfficer(Officer o, String password) throws GsmsException {
        Session.requireAdmin();
        boolean creating = o.getId() == 0;
        Validator v = new Validator()
                .required("Name", o.getFullName()).maxLength("Name", o.getFullName(), 100)
                .required("Employee code", o.getEmployeeCode()).maxLength("Employee code", o.getEmployeeCode(), 20)
                .check(o.getDepartmentId() > 0, "Select a department.")
                .required("Join date", o.getJoinDate())
                .phone(o.getPhone(), false);
        if (creating) {
            v.password(password, password);
            if (!Validator.isBlank(o.getEmployeeCode())) {
                v.username(o.getEmployeeCode());
            }
        }
        if (v.isValid()) {
            v.check(!officerDAO.employeeCodeExists(o.getEmployeeCode(), o.getId()), "That employee code is already used.");
            if (creating) {
                v.check(!userDAO.usernameExists(o.getEmployeeCode()), "A login named " + o.getEmployeeCode().toLowerCase() + " already exists.");
            }
        }
        v.throwIfInvalid();

        if (creating) {
            int id = Transaction.run("create officer", con -> {
                int officerId = officerDAO.insert(con, o);
                UserAccount u = new UserAccount();
                u.setUsername(o.getEmployeeCode().trim().toLowerCase());
                u.setPassword(password);
                u.setRole(Role.OFFICER);
                u.setOfficerId(officerId);
                userDAO.insert(con, u);
                return officerId;
            });
            o.setId(id);
            LOG.info("Officer " + o.getEmployeeCode() + " created by " + Session.getUsername());
        } else {
            officerDAO.update(o);
            Optional<UserAccount> login = userDAO.findByOfficerId(o.getId());
            if (login.isPresent()) {
                userDAO.setActive(login.get().getUserId(), o.isActive());
            }
            LOG.info("Officer " + o.getEmployeeCode() + " updated by " + Session.getUsername());
        }
        return officerDAO.findById(o.getId()).orElseThrow();
    }

    public void resetOfficerPassword(int officerId, String newPassword) throws GsmsException {
        Session.requireAdmin();
        new Validator().password(newPassword, newPassword).throwIfInvalid();
        UserAccount u = userDAO.findByOfficerId(officerId)
                .orElseThrow(() -> new InvalidOperationException("This officer has no login."));
        userDAO.updatePassword(u.getUserId(), newPassword);
        LOG.info("Password reset for " + u.getUsername() + " by " + Session.getUsername());
    }

    // ================================================================ citizens

    public List<Citizen> citizens(String search) throws GsmsException {
        Session.requireAdmin();
        return Validator.isBlank(search) ? citizenDAO.findAll() : citizenDAO.search(search);
    }

    /** citizen id -> login, so the citizens table can show each account's state. */
    public Map<Integer, UserAccount> citizenLogins() throws GsmsException {
        Session.requireAdmin();
        Map<Integer, UserAccount> map = new HashMap<>();
        for (UserAccount u : userDAO.findByRole(Role.CITIZEN)) {
            map.put(u.getCitizenId(), u);
        }
        return map;
    }

    public void setCitizenVerified(int citizenId, boolean verified) throws GsmsException {
        Session.requireAdmin();
        citizenDAO.setVerified(citizenId, verified);
        LOG.info("Citizen " + citizenId + (verified ? " verified" : " unverified") + " by " + Session.getUsername());
    }

    public void setLoginActive(int userId, boolean active) throws GsmsException {
        Session.requireAdmin();
        if (userId == Session.getAccount().getUserId()) {
            throw new InvalidOperationException("You cannot disable your own account.");
        }
        userDAO.setActive(userId, active);
        LOG.info("Login " + userId + (active ? " enabled" : " disabled") + " by " + Session.getUsername());
    }

    // ================================================================ audit

    public List<AuditEntry> auditLog(String filter) throws GsmsException {
        Session.requireAdmin();
        return auditDAO.search(filter, 1000);
    }
}
