package com.gsms.service;

import com.gsms.dao.ApplicationDAO;
import com.gsms.dao.AuditDAO;
import com.gsms.dao.CitizenDAO;
import com.gsms.dao.DocumentDAO;
import com.gsms.dao.FundDAO;
import com.gsms.dao.SchemeDAO;
import com.gsms.exception.DataAccessException;
import com.gsms.exception.DuplicateApplicationException;
import com.gsms.exception.GsmsException;
import com.gsms.exception.InsufficientFundException;
import com.gsms.exception.InvalidOperationException;
import com.gsms.exception.NotEligibleException;
import com.gsms.exception.ValidationException;
import com.gsms.model.Application;
import com.gsms.model.ApplicationStatus;
import com.gsms.model.AuditEntry;
import com.gsms.model.Citizen;
import com.gsms.model.EligibilityResult;
import com.gsms.model.FundPool;
import com.gsms.model.Officer;
import com.gsms.model.Role;
import com.gsms.model.Scheme;
import com.gsms.model.UserAccount;
import com.gsms.util.DBConnection;
import com.gsms.util.LoggerUtil;
import com.gsms.util.Session;
import com.gsms.util.Validator;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

// Applying, reviewing, approving and rejecting.
// Status flow: SUBMITTED -> UNDER_REVIEW -> APPROVED -> DISBURSED, or UNDER_REVIEW -> REJECTED.
// Every status change is saved together with an audit log row in one transaction.
public class ApplicationService {

    private static final Logger LOG = LoggerUtil.getLogger(ApplicationService.class);

    private final ApplicationDAO applicationDAO = new ApplicationDAO();
    private final SchemeDAO schemeDAO = new SchemeDAO();
    private final CitizenDAO citizenDAO = new CitizenDAO();
    private final FundDAO fundDAO = new FundDAO();
    private final AuditDAO auditDAO = new AuditDAO();
    private final DocumentDAO documentDAO = new DocumentDAO();
    private final EligibilityService eligibility = new EligibilityService();
    private final DisbursementService disbursementService = new DisbursementService();

    // ---- citizen ----
    public EligibilityResult checkMyEligibility(int schemeId) throws GsmsException {
        Citizen me = loadCitizen(Session.requireCitizen().getId());
        return eligibility.evaluate(me, loadScheme(schemeId));
    }

    public double estimateMyBenefit(int schemeId) throws GsmsException {
        Citizen me = loadCitizen(Session.requireCitizen().getId());
        return eligibility.calculateBenefit(me, loadScheme(schemeId));
    }

    public Application apply(int schemeId, String remarks) throws GsmsException {
        Citizen me = Session.requireCitizen();
        new Validator().maxLength("Remarks", remarks, 400).throwIfInvalid();
        String actor = Session.getUsername();

        Connection con = DBConnection.begin();
        try {
            Citizen citizen = citizenDAO.findById(con, me.getId());
            Scheme scheme = schemeDAO.findById(con, schemeId);
            if (scheme == null) {
                throw new InvalidOperationException("Scheme not found.");
            }
            if (applicationDAO.hasActive(con, citizen.getId(), schemeId)) {
                throw new DuplicateApplicationException(scheme.getName());
            }
            EligibilityResult result = eligibility.evaluate(citizen, scheme);
            if (!result.isEligible()) {
                throw new NotEligibleException(result);
            }

            Application a = new Application();
            a.setCitizenId(citizen.getId());
            a.setSchemeId(schemeId);
            a.setStatus(ApplicationStatus.SUBMITTED);
            a.setPriorityScore(eligibility.priorityScore(citizen));
            a.setRemarks(Validator.isBlank(remarks) ? "Self-applied" : remarks.trim());
            int id = applicationDAO.insert(con, a);
            auditDAO.log(con, new AuditEntry(id, null, ApplicationStatus.SUBMITTED, actor, null));
            Application saved = applicationDAO.findById(con, id);

            DBConnection.commit(con);
            LOG.info("Application " + id + ": citizen " + citizen.getId() + " applied to scheme " + schemeId);
            return saved;
        } catch (GsmsException | RuntimeException e) {
            DBConnection.rollback(con);
            // a double click can get past hasActive(); the unique index in the database still stops it
            if (e instanceof DataAccessException && ((DataAccessException) e).isUniqueViolation()) {
                throw new DuplicateApplicationException(loadScheme(schemeId).getName());
            }
            throw e;
        }
    }

    public List<Application> myApplications() throws GsmsException {
        return applicationDAO.findByCitizen(Session.requireCitizen().getId());
    }

    // Ids of the schemes the citizen has applied to (and was not rejected).
    public Set<Integer> mySchemeIds() throws GsmsException {
        return applicationDAO.activeSchemeIds(Session.requireCitizen().getId());
    }

    // ---- shared ----
    public List<AuditEntry> history(int applicationId) throws GsmsException {
        Application a = load(applicationId);
        checkCanView(a);
        return auditDAO.findByApplication(applicationId);
    }

    public Application load(int applicationId) throws GsmsException {
        Application a = applicationDAO.findById(applicationId);
        if (a == null) {
            throw new InvalidOperationException("Application " + applicationId + " not found.");
        }
        return a;
    }

    // Citizens may only see their own applications, officers only their department's.
    private void checkCanView(Application a) throws GsmsException {
        UserAccount user = Session.getAccount();
        if (user == null) {
            throw new InvalidOperationException("Please log in first.");
        }
        if (user.getRole() == Role.CITIZEN && a.getCitizenId() != user.getCitizenId()) {
            throw new InvalidOperationException("You can only view your own applications.");
        }
        if (user.getRole() == Role.OFFICER) {
            Officer officer = (Officer) Session.getProfile();
            checkDepartment(a, officer);
        }
    }

    // ---- officer ----
    public List<Application> pendingForMyDepartment() throws GsmsException {
        Officer me = Session.requireOfficer();
        List<Application> list = applicationDAO.findByDepartment(me.getDepartmentId(),
                ApplicationStatus.SUBMITTED, ApplicationStatus.UNDER_REVIEW);
        list.sort(new PriorityComparator());
        return list;
    }

    public List<Application> processedForMyDepartment() throws GsmsException {
        Officer me = Session.requireOfficer();
        return applicationDAO.findByDepartment(me.getDepartmentId(),
                ApplicationStatus.APPROVED, ApplicationStatus.REJECTED, ApplicationStatus.DISBURSED);
    }

    public List<Application> awaitingDisbursement() throws GsmsException {
        Officer me = Session.requireOfficer();
        return applicationDAO.findByDepartment(me.getDepartmentId(), ApplicationStatus.APPROVED);
    }

    // Opening a new application moves it to UNDER_REVIEW and assigns it to this officer.
    public ReviewDetails openForReview(int applicationId) throws GsmsException {
        Officer me = Session.requireOfficer();
        Application a = load(applicationId);
        checkCanView(a);
        if (a.getStatus() == ApplicationStatus.SUBMITTED) {
            Connection con = DBConnection.begin();
            try {
                startReview(con, a, me, Session.getUsername());
                DBConnection.commit(con);
            } catch (GsmsException | RuntimeException e) {
                DBConnection.rollback(con);
                throw e;
            }
        }
        return reviewDetails(applicationId);
    }

    public ReviewDetails reviewDetails(int applicationId) throws GsmsException {
        Application a = load(applicationId);
        checkCanView(a);
        Citizen c = loadCitizen(a.getCitizenId());
        Scheme s = loadScheme(a.getSchemeId());
        return new ReviewDetails(a, c, s, eligibility.evaluate(c, s), eligibility.calculateBenefit(c, s),
                documentDAO.findByCitizen(c.getId()), auditDAO.findByApplication(applicationId));
    }

    // Approve, and if payNow is true also pay at once. One transaction: if anything fails
    // (not eligible, not enough money, database error) nothing is saved.
    public Application approve(int applicationId, String remarks, boolean payNow) throws GsmsException {
        Officer me = Session.requireOfficer();
        new Validator().maxLength("Remarks", remarks, 400).throwIfInvalid();
        String actor = Session.getUsername();

        Connection con = DBConnection.begin();
        try {
            Application a = applicationDAO.findById(con, applicationId);
            if (a == null) {
                throw new InvalidOperationException("Application " + applicationId + " not found.");
            }
            checkDepartment(a, me);
            if (a.getStatus() == ApplicationStatus.SUBMITTED) {
                startReview(con, a, me, actor);
            }
            ApplicationStatus old = a.getStatus();
            if (!old.canMoveTo(ApplicationStatus.APPROVED)) {
                throw new InvalidOperationException("Application " + applicationId + " is " + old.label()
                        + " and cannot be approved.");
            }

            Citizen c = citizenDAO.findById(con, a.getCitizenId());
            Scheme s = schemeDAO.findById(con, a.getSchemeId());
            EligibilityResult result = eligibility.evaluate(c, s);
            if (!result.isEligible()) {
                throw new NotEligibleException(result);
            }
            double benefit = eligibility.calculateBenefit(c, s);
            FundPool pool = fundDAO.findByScheme(con, s.getId());
            if (pool == null) {
                throw new InvalidOperationException("Scheme has no fund pool.");
            }
            if (!pool.canPay(benefit)) {
                throw new InsufficientFundException(s.getName(), pool.getRemaining(), benefit);
            }

            a.setStatus(ApplicationStatus.APPROVED);
            a.setOfficerId(me.getId());
            a.setBenefitAmount(benefit);
            a.setDecisionDate(LocalDate.now());
            if (!Validator.isBlank(remarks)) {
                a.setRemarks(remarks.trim());
            }
            saveStatus(con, a, old, actor, "Benefit " + String.format("%.2f", benefit));

            if (payNow) {
                disbursementService.pay(con, a, me, actor);
            }
            DBConnection.commit(con);
        } catch (GsmsException | RuntimeException e) {
            DBConnection.rollback(con);
            LOG.warning("Approval of application " + applicationId + " rolled back: " + e.getMessage());
            throw e;
        }
        LOG.info("Application " + applicationId + " approved by " + actor + (payNow ? " and paid" : ""));
        return load(applicationId);
    }

    public Application reject(int applicationId, String reason) throws GsmsException {
        Officer me = Session.requireOfficer();
        if (Validator.isBlank(reason)) {
            throw new ValidationException("Enter a reason for rejecting the application.");
        }
        new Validator().maxLength("Reason", reason, 500).throwIfInvalid();
        String actor = Session.getUsername();

        Connection con = DBConnection.begin();
        try {
            Application a = applicationDAO.findById(con, applicationId);
            if (a == null) {
                throw new InvalidOperationException("Application " + applicationId + " not found.");
            }
            checkDepartment(a, me);
            if (a.getStatus() == ApplicationStatus.SUBMITTED) {
                startReview(con, a, me, actor);
            }
            ApplicationStatus old = a.getStatus();
            if (!old.canMoveTo(ApplicationStatus.REJECTED)) {
                throw new InvalidOperationException("Application " + applicationId + " is " + old.label()
                        + " and cannot be rejected.");
            }
            a.setStatus(ApplicationStatus.REJECTED);
            a.setOfficerId(me.getId());
            a.setDecisionDate(LocalDate.now());
            a.setRejectionReason(reason.trim());
            saveStatus(con, a, old, actor, reason.trim());
            DBConnection.commit(con);
        } catch (GsmsException | RuntimeException e) {
            DBConnection.rollback(con);
            throw e;
        }
        LOG.info("Application " + applicationId + " rejected by " + actor);
        return load(applicationId);
    }

    // ---- helpers ----
    private void startReview(Connection con, Application a, Officer me, String actor) throws GsmsException {
        a.setStatus(ApplicationStatus.UNDER_REVIEW);
        a.setOfficerId(me.getId());
        saveStatus(con, a, ApplicationStatus.SUBMITTED, actor, "Review started");
    }

    private void checkDepartment(Application a, Officer me) throws InvalidOperationException {
        if (a.getSchemeDepartmentId() != me.getDepartmentId()) {
            throw new InvalidOperationException("This application belongs to another department.");
        }
    }

    // Saves the new status and writes the audit row. Fails if someone else changed the application first.
    private void saveStatus(Connection con, Application a, ApplicationStatus oldStatus, String actor, String note)
            throws GsmsException {
        if (!applicationDAO.updateDecision(con, a, oldStatus)) {
            throw new InvalidOperationException("Application " + a.getId()
                    + " was changed by someone else. Refresh and try again.");
        }
        auditDAO.log(con, new AuditEntry(a.getId(), oldStatus, a.getStatus(), actor, note));
    }

    private Citizen loadCitizen(int id) throws GsmsException {
        Citizen c = citizenDAO.findById(id);
        if (c == null) {
            throw new InvalidOperationException("Citizen not found.");
        }
        return c;
    }

    private Scheme loadScheme(int id) throws GsmsException {
        Scheme s = schemeDAO.findById(id);
        if (s == null) {
            throw new InvalidOperationException("Scheme not found.");
        }
        return s;
    }
}
