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
import com.gsms.util.LoggerUtil;
import com.gsms.util.Session;
import com.gsms.util.Validator;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * The application workflow (replaces apply_scheme and approve_application):
 * SUBMITTED -> UNDER_REVIEW -> APPROVED -> DISBURSED, or UNDER_REVIEW -> REJECTED.
 * Every status change writes an audit row in the same transaction.
 */
public class ApplicationService {

    private static final Logger LOG = LoggerUtil.getLogger(ApplicationService.class);

    /** Officers see the most vulnerable applicants first, then the oldest applications. */
    public static final Comparator<Application> BY_PRIORITY =
            Comparator.comparingDouble(Application::getPriorityScore).reversed()
                    .thenComparing(Application::getApplyDate);

    private final ApplicationDAO applicationDAO = new ApplicationDAO();
    private final SchemeDAO schemeDAO = new SchemeDAO();
    private final CitizenDAO citizenDAO = new CitizenDAO();
    private final FundDAO fundDAO = new FundDAO();
    private final AuditDAO auditDAO = new AuditDAO();
    private final DocumentDAO documentDAO = new DocumentDAO();
    private final EligibilityService eligibility = new EligibilityService();
    private final DisbursementService disbursementService = new DisbursementService();

    // ================================================================ citizen side

    public EligibilityResult checkMyEligibility(int schemeId) throws GsmsException {
        Citizen me = freshCitizen(Session.requireCitizen().getId());
        Scheme scheme = schemeDAO.findById(schemeId).orElseThrow(() -> new InvalidOperationException("Scheme not found."));
        return eligibility.evaluate(me, scheme);
    }

    /** What the citizen would receive if approved today (shown on the scheme details screen). */
    public double estimateMyBenefit(int schemeId) throws GsmsException {
        Citizen me = freshCitizen(Session.requireCitizen().getId());
        Scheme scheme = schemeDAO.findById(schemeId).orElseThrow(() -> new InvalidOperationException("Scheme not found."));
        return eligibility.calculateBenefit(me, scheme);
    }

    /** Rules 1-3 of the plan: scheme open, citizen eligible, no duplicate. */
    public Application apply(int schemeId, String remarks) throws GsmsException {
        Citizen me = Session.requireCitizen();
        new Validator().maxLength("Remarks", remarks, 400).throwIfInvalid();
        String actor = Session.getUsername();

        try {
            return Transaction.run("apply", con -> {
                Citizen citizen = citizenDAO.findById(con, me.getId())
                        .orElseThrow(() -> new InvalidOperationException("Citizen not found."));
                Scheme scheme = schemeDAO.findById(con, schemeId)
                        .orElseThrow(() -> new InvalidOperationException("Scheme not found."));

                if (applicationDAO.hasActive(con, citizen.getId(), schemeId)) {
                    throw new DuplicateApplicationException(scheme.getName());
                }
                EligibilityResult result = eligibility.evaluate(citizen, scheme, LocalDate.now());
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
                LOG.info("Application " + id + ": citizen " + citizen.getId() + " applied to scheme " + schemeId);
                return applicationDAO.findById(con, id).orElseThrow();
            });
        } catch (DataAccessException e) {
            // the unique index catches a duplicate that slipped past the check (e.g. a double click)
            if (e.isUniqueViolation()) {
                throw new DuplicateApplicationException(schemeDAO.findById(schemeId).map(Scheme::getName).orElse("this scheme"));
            }
            throw e;
        }
    }

    public List<Application> myApplications() throws GsmsException {
        return applicationDAO.findByCitizen(Session.requireCitizen().getId());
    }

    /** Scheme ids the citizen has a live application for. */
    public Set<Integer> mySchemeIds() throws GsmsException {
        return applicationDAO.activeSchemeIds(Session.requireCitizen().getId());
    }

    // ================================================================ shared

    /** Status history. Citizens see only their own; officers only their department's. */
    public List<AuditEntry> history(int applicationId) throws GsmsException {
        Application a = load(applicationId);
        checkCanView(a);
        return auditDAO.findByApplication(applicationId);
    }

    public Application load(int applicationId) throws GsmsException {
        return applicationDAO.findById(applicationId)
                .orElseThrow(() -> new InvalidOperationException("Application " + applicationId + " not found."));
    }

    private void checkCanView(Application a) throws GsmsException {
        UserAccount user = Session.getAccount();
        if (user == null) {
            throw new InvalidOperationException("Please log in first.");
        }
        if (user.getRole() == Role.CITIZEN && a.getCitizenId() != user.getCitizenId()) {
            throw new InvalidOperationException("You can only view your own applications.");
        }
        if (user.getRole() == Role.OFFICER
                && a.getSchemeDepartmentId() != ((Officer) Session.getProfile()).getDepartmentId()) {
            throw new InvalidOperationException("This application belongs to another department.");
        }
    }

    // ================================================================ officer side

    public List<Application> pendingForMyDepartment() throws GsmsException {
        Officer me = Session.requireOfficer();
        List<Application> list = applicationDAO.findByDepartment(me.getDepartmentId(),
                ApplicationStatus.SUBMITTED, ApplicationStatus.UNDER_REVIEW);
        list.sort(BY_PRIORITY);
        return list;
    }

    public List<Application> processedForMyDepartment() throws GsmsException {
        Officer me = Session.requireOfficer();
        return applicationDAO.findByDepartment(me.getDepartmentId(),
                ApplicationStatus.APPROVED, ApplicationStatus.REJECTED, ApplicationStatus.DISBURSED);
    }

    public List<Application> awaitingDisbursement() throws GsmsException {
        Officer me = Session.requireOfficer();
        List<Application> list = applicationDAO.findByDepartment(me.getDepartmentId(), ApplicationStatus.APPROVED);
        list.sort(Comparator.comparing(Application::getDecisionDate, Comparator.nullsLast(Comparator.naturalOrder())));
        return list;
    }

    /** Officer opens an application: SUBMITTED moves to UNDER_REVIEW and the officer is assigned. */
    public ReviewDetails openForReview(int applicationId) throws GsmsException {
        Officer me = Session.requireOfficer();
        Application a = load(applicationId);
        checkCanView(a);
        if (a.getStatus() == ApplicationStatus.SUBMITTED) {
            String actor = Session.getUsername();
            Transaction.run("start review", con -> {
                Application current = loadForUpdate(con, applicationId);
                current.setStatus(ApplicationStatus.UNDER_REVIEW);
                current.setOfficerId(me.getId());
                saveTransition(con, current, ApplicationStatus.SUBMITTED, actor, "Review started");
                return null;
            });
        }
        return reviewDetails(applicationId);
    }

    public ReviewDetails reviewDetails(int applicationId) throws GsmsException {
        Application a = load(applicationId);
        checkCanView(a);
        Citizen c = freshCitizen(a.getCitizenId());
        Scheme s = schemeDAO.findById(a.getSchemeId()).orElseThrow();
        return new ReviewDetails(a, c, s, eligibility.evaluate(c, s), eligibility.calculateBenefit(c, s),
                documentDAO.findByCitizen(c.getId()), auditDAO.findByApplication(applicationId));
    }

    /**
     * Approve (and optionally pay at once). One transaction: re-check eligibility, compute the
     * benefit, check the fund pool, set APPROVED, write the audit row, and if disburseNow also
     * record the payment, deduct the pool and set DISBURSED. Any failure rolls back all of it.
     */
    public Application approve(int applicationId, String remarks, boolean disburseNow) throws GsmsException {
        Officer me = Session.requireOfficer();
        new Validator().maxLength("Remarks", remarks, 400).throwIfInvalid();
        String actor = Session.getUsername();

        Transaction.run(disburseNow ? "approve and disburse" : "approve", con -> {
            Application a = loadForUpdate(con, applicationId);
            checkDepartment(a, me);
            ApplicationStatus old = a.getStatus();
            if (old == ApplicationStatus.SUBMITTED) {
                // reviewing and deciding in one step is allowed; record both transitions
                a.setStatus(ApplicationStatus.UNDER_REVIEW);
                a.setOfficerId(me.getId());
                saveTransition(con, a, old, actor, "Review started");
                old = ApplicationStatus.UNDER_REVIEW;
            }
            if (!old.canMoveTo(ApplicationStatus.APPROVED)) {
                throw new InvalidOperationException("Application " + applicationId + " is " + old.label()
                        + " and cannot be approved.");
            }
            Citizen c = citizenDAO.findById(con, a.getCitizenId()).orElseThrow();
            Scheme s = schemeDAO.findById(con, a.getSchemeId()).orElseThrow();
            EligibilityResult result = eligibility.evaluate(c, s);
            if (!result.isEligible()) {
                throw new NotEligibleException(result);
            }
            double benefit = eligibility.calculateBenefit(c, s);
            FundPool pool = fundDAO.findByScheme(con, s.getId())
                    .orElseThrow(() -> new InvalidOperationException("Scheme has no fund pool."));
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
            saveTransition(con, a, old, actor, "Benefit " + String.format("%.2f", benefit));

            if (disburseNow) {
                disbursementService.disburse(con, a, me, actor);
            }
            return null;
        });
        LOG.info("Application " + applicationId + " approved by " + actor + (disburseNow ? " and disbursed" : ""));
        return load(applicationId);
    }

    public Application reject(int applicationId, String reason) throws GsmsException {
        Officer me = Session.requireOfficer();
        if (Validator.isBlank(reason)) {
            throw new ValidationException("Enter a reason for rejecting the application.");
        }
        new Validator().maxLength("Reason", reason, 500).throwIfInvalid();
        String actor = Session.getUsername();

        Transaction.run("reject", con -> {
            Application a = loadForUpdate(con, applicationId);
            checkDepartment(a, me);
            ApplicationStatus old = a.getStatus();
            if (old == ApplicationStatus.SUBMITTED) {
                a.setStatus(ApplicationStatus.UNDER_REVIEW);
                a.setOfficerId(me.getId());
                saveTransition(con, a, old, actor, "Review started");
                old = ApplicationStatus.UNDER_REVIEW;
            }
            if (!old.canMoveTo(ApplicationStatus.REJECTED)) {
                throw new InvalidOperationException("Application " + applicationId + " is " + old.label()
                        + " and cannot be rejected.");
            }
            a.setStatus(ApplicationStatus.REJECTED);
            a.setOfficerId(me.getId());
            a.setDecisionDate(LocalDate.now());
            a.setRejectionReason(reason.trim());
            saveTransition(con, a, old, actor, reason.trim());
            return null;
        });
        LOG.info("Application " + applicationId + " rejected by " + actor);
        return load(applicationId);
    }

    // ================================================================ helpers

    private Application loadForUpdate(Connection con, int id) throws GsmsException {
        return applicationDAO.findById(con, id)
                .orElseThrow(() -> new InvalidOperationException("Application " + id + " not found."));
    }

    private static void checkDepartment(Application a, Officer me) throws InvalidOperationException {
        if (a.getSchemeDepartmentId() != me.getDepartmentId()) {
            throw new InvalidOperationException("This application belongs to another department.");
        }
    }

    /** Writes the new status (guarded by the expected old one) and its audit row. */
    void saveTransition(Connection con, Application a, ApplicationStatus expectedOld, String actor, String note)
            throws GsmsException {
        if (!applicationDAO.updateDecision(con, a, expectedOld)) {
            throw new InvalidOperationException("Application " + a.getId()
                    + " was changed by someone else. Refresh and try again.");
        }
        auditDAO.log(con, new AuditEntry(a.getId(), expectedOld, a.getStatus(), actor, note));
    }

    private Citizen freshCitizen(int id) throws GsmsException {
        return citizenDAO.findById(id).orElseThrow(() -> new InvalidOperationException("Citizen not found."));
    }
}
