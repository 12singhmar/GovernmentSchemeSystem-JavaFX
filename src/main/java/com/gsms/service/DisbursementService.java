package com.gsms.service;

import com.gsms.dao.ApplicationDAO;
import com.gsms.dao.AuditDAO;
import com.gsms.dao.CitizenDAO;
import com.gsms.dao.DisbursementDAO;
import com.gsms.dao.FundDAO;
import com.gsms.dao.SchemeDAO;
import com.gsms.exception.DataAccessException;
import com.gsms.exception.GsmsException;
import com.gsms.exception.InsufficientFundException;
import com.gsms.exception.InvalidOperationException;
import com.gsms.model.Application;
import com.gsms.model.ApplicationStatus;
import com.gsms.model.AuditEntry;
import com.gsms.model.Citizen;
import com.gsms.model.Disbursement;
import com.gsms.model.FundPool;
import com.gsms.model.Officer;
import com.gsms.model.Scheme;
import com.gsms.util.ConfigLoader;
import com.gsms.util.DBConnection;
import com.gsms.util.LoggerUtil;
import com.gsms.util.Session;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Logger;

// Paying an approved application: the payment row, the fund pool update, the status change
// and the audit row are saved together, or not at all.
public class DisbursementService {

    private static final Logger LOG = LoggerUtil.getLogger(DisbursementService.class);

    // Setting this to true in config.properties makes every payment fail half-way,
    // so we can show in the demo that the transaction is rolled back.
    public static final String SIMULATE_FAILURE_KEY = "debug.simulate.disbursement.failure";

    private final ApplicationDAO applicationDAO = new ApplicationDAO();
    private final DisbursementDAO disbursementDAO = new DisbursementDAO();
    private final FundDAO fundDAO = new FundDAO();
    private final CitizenDAO citizenDAO = new CitizenDAO();
    private final SchemeDAO schemeDAO = new SchemeDAO();
    private final AuditDAO auditDAO = new AuditDAO();

    // Called from the officer's Payments page.
    public Disbursement disburse(int applicationId) throws GsmsException {
        Officer me = Session.requireOfficer();
        String actor = Session.getUsername();

        Connection con = DBConnection.begin();
        Disbursement d;
        try {
            Application a = applicationDAO.findById(con, applicationId);
            if (a == null) {
                throw new InvalidOperationException("Application " + applicationId + " not found.");
            }
            if (a.getSchemeDepartmentId() != me.getDepartmentId()) {
                throw new InvalidOperationException("This application belongs to another department.");
            }
            d = pay(con, a, me, actor);
            DBConnection.commit(con);
        } catch (GsmsException | RuntimeException e) {
            DBConnection.rollback(con);
            LOG.warning("Payment for application " + applicationId + " rolled back: " + e.getMessage());
            throw e;
        }
        LOG.info("Paid " + d.getAmount() + " for application " + applicationId + ", ref " + d.getTransactionRef());
        return d;
    }

    // Does the actual payment on the caller's connection. ApplicationService uses this
    // too for "Approve and pay", so both steps end up in one transaction.
    Disbursement pay(Connection con, Application a, Officer officer, String actor) throws GsmsException {
        if (a.getStatus() != ApplicationStatus.APPROVED) {
            throw new InvalidOperationException("Only approved applications can be paid. This one is "
                    + a.getStatus().label() + ".");
        }
        double amount = a.getBenefitAmount() == null ? 0 : a.getBenefitAmount();
        if (amount <= 0) {
            throw new InvalidOperationException("Approved amount is missing.");
        }
        Scheme scheme = schemeDAO.findById(con, a.getSchemeId());
        FundPool pool = fundDAO.findByScheme(con, a.getSchemeId());
        if (pool == null) {
            throw new InvalidOperationException("Scheme has no fund pool.");
        }
        if (!pool.canPay(amount)) {
            throw new InsufficientFundException(scheme.getName(), pool.getRemaining(), amount);
        }
        Citizen c = citizenDAO.findById(con, a.getCitizenId());

        Disbursement d = new Disbursement();
        d.setApplicationId(a.getId());
        d.setAmount(amount);
        d.setPaymentMode("DBT");
        d.setTransactionRef("TXN" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + String.format("%08d", a.getId()));
        d.setBankAccount(c.getBankAccount());
        d.setStatus("PROCESSED");
        d.setDisbursedBy(officer.getId());
        d.setId(disbursementDAO.insert(con, d));

        fundDAO.addDisbursed(con, a.getSchemeId(), amount);

        if (ConfigLoader.getBoolean(SIMULATE_FAILURE_KEY, false)) {
            throw new DataAccessException("Simulated failure after the fund pool was updated ("
                    + SIMULATE_FAILURE_KEY + "=true). Everything in this transaction is rolled back.");
        }

        ApplicationStatus old = a.getStatus();
        a.setStatus(ApplicationStatus.DISBURSED);
        if (!applicationDAO.updateDecision(con, a, old)) {
            throw new InvalidOperationException("Application " + a.getId() + " was changed by someone else.");
        }
        auditDAO.log(con, new AuditEntry(a.getId(), old, ApplicationStatus.DISBURSED, actor,
                "Paid " + String.format("%.2f", amount) + " ref " + d.getTransactionRef()));

        d.setSchemeName(scheme.getName());
        d.setCitizenName(c.getFullName());
        d.setDisbursementDate(LocalDate.now());
        return d;
    }

    public List<Disbursement> myPayments() throws GsmsException {
        return disbursementDAO.findByCitizen(Session.requireCitizen().getId());
    }

    public List<Disbursement> departmentPayments() throws GsmsException {
        return disbursementDAO.findByDepartment(Session.requireOfficer().getDepartmentId());
    }
}
