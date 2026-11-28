package com.gsms.service;

import com.gsms.exception.DataAccessException;
import com.gsms.exception.DuplicateApplicationException;
import com.gsms.exception.InsufficientFundException;
import com.gsms.exception.InvalidOperationException;
import com.gsms.exception.NotEligibleException;
import com.gsms.exception.ValidationException;
import com.gsms.model.Application;
import com.gsms.model.ApplicationStatus;
import com.gsms.model.AuditEntry;
import com.gsms.model.Disbursement;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The business rules from the plan, end to end through the service layer. */
class WorkflowTest extends TestDb {

    private final ApplicationService apps = new ApplicationService();
    private final DisbursementService payments = new DisbursementService();

    private static final int KISAN_SAMMAN = 1;
    private static final int GRAMIN_AWAS = 2;
    private static final int SWASTHYA = 3;
    private static final int SCHOLARSHIP = 8;
    private static final int KISAN_YANTRA = 9;   // ended 2026-03-31
    private static final int DIVYANG = 10;       // tiny fund pool

    @Test
    void eligibleCitizenCanApply() throws Exception {
        loginAs("ramu");
        Application a = apps.apply(GRAMIN_AWAS, "Need a pucca house");
        assertEquals(ApplicationStatus.SUBMITTED, a.getStatus());
        assertTrue(a.getPriorityScore() > 0);
        List<AuditEntry> history = apps.history(a.getId());
        assertEquals(1, history.size());
        assertEquals("ramu", history.get(0).getChangedBy());
    }

    @Test
    void ineligibleCitizenIsBlockedWithReasons() throws Exception {
        loginAs("arjunm");   // urban, income 9 lakh
        NotEligibleException e = assertThrows(NotEligibleException.class, () -> apps.apply(GRAMIN_AWAS, null));
        assertTrue(e.getReasons().stream().anyMatch(r -> r.contains("rural")), e.getReasons().toString());
        assertTrue(e.getReasons().stream().anyMatch(r -> r.contains("income")), e.getReasons().toString());
        assertEquals(0, number("SELECT COUNT(*) FROM application a JOIN user_account u ON u.citizen_id = a.citizen_id"
                + " WHERE u.username = 'arjunm'").intValue());
    }

    @Test
    void endedSchemeIsBlocked() throws Exception {
        loginAs("harbhajan");
        NotEligibleException e = assertThrows(NotEligibleException.class, () -> apps.apply(KISAN_YANTRA, null));
        assertTrue(e.getMessage().contains("closed"), e.getMessage());
    }

    @Test
    void duplicateApplicationIsBlocked() throws Exception {
        loginAs("ramu");     // already has a disbursed Kisan Samman application
        assertThrows(DuplicateApplicationException.class, () -> apps.apply(KISAN_SAMMAN, null));
    }

    @Test
    void rejectedApplicantMayApplyAgain() throws Exception {
        loginAs("kavyas");
        assertEquals(ApplicationStatus.SUBMITTED, apps.apply(SCHOLARSHIP, "Re-applying with documents").getStatus());
    }

    @Test
    void approveAndDisburseWithEnoughFunds() throws Exception {
        int id = appId("ramu", SWASTHYA);
        double before = poolDisbursed(SWASTHYA);
        loginAs("emp003");   // health department owns Swasthya Suraksha
        Application a = apps.approve(id, "Documents verified", true);

        assertEquals(ApplicationStatus.DISBURSED, a.getStatus());
        assertNotNull(a.getBenefitAmount());
        assertEquals(before + a.getBenefitAmount(), poolDisbursed(SWASTHYA), 0.01);
        assertEquals(1, number("SELECT COUNT(*) FROM fund_disbursement WHERE application_id = ?", id).intValue());
        List<String> trail = apps.history(id).stream().map(AuditEntry::getNewStatus).toList();
        assertEquals(List.of("SUBMITTED", "UNDER_REVIEW", "APPROVED", "DISBURSED"), trail);
    }

    @Test
    void approveThenDisburseAsTwoSteps() throws Exception {
        int id = appId("ramu", SWASTHYA);
        loginAs("emp003");
        assertEquals(ApplicationStatus.APPROVED, apps.approve(id, null, false).getStatus());
        assertEquals(0, number("SELECT COUNT(*) FROM fund_disbursement WHERE application_id = ?", id).intValue());
        assertTrue(apps.awaitingDisbursement().stream().anyMatch(x -> x.getId() == id));

        Disbursement d = payments.disburse(id);
        assertTrue(d.getTransactionRef().startsWith("TXN"));
        assertEquals(ApplicationStatus.DISBURSED, apps.load(id).getStatus());
        assertThrows(InvalidOperationException.class, () -> payments.disburse(id)); // cannot pay twice
    }

    @Test
    void insufficientFundBlocksApproval() throws Exception {
        int id = appId("meenak", DIVYANG);
        double before = poolDisbursed(DIVYANG);
        loginAs("emp009");   // social justice department owns Divyang Sahayata
        InsufficientFundException e = assertThrows(InsufficientFundException.class, () -> apps.approve(id, null, true));
        assertTrue(e.getAvailable() < e.getRequired());
        assertEquals(ApplicationStatus.UNDER_REVIEW, apps.load(id).getStatus());
        assertEquals(before, poolDisbursed(DIVYANG), 0.001);
    }

    @Test
    void failureMidTransactionRollsEverythingBack() throws Exception {
        int id = appId("ramu", SWASTHYA);
        double poolBefore = poolDisbursed(SWASTHYA);
        int auditBefore = number("SELECT COUNT(*) FROM application_audit_log WHERE application_id = ?", id).intValue();
        int paymentsBefore = number("SELECT COUNT(*) FROM fund_disbursement").intValue();

        System.setProperty(DisbursementService.SIMULATE_FAILURE_KEY, "true");
        loginAs("emp003");
        assertThrows(DataAccessException.class, () -> apps.approve(id, "will fail", true));

        assertEquals(ApplicationStatus.UNDER_REVIEW, apps.load(id).getStatus());
        assertEquals(poolBefore, poolDisbursed(SWASTHYA), 0.001);
        assertEquals(paymentsBefore, number("SELECT COUNT(*) FROM fund_disbursement").intValue());
        assertEquals(auditBefore, number("SELECT COUNT(*) FROM application_audit_log WHERE application_id = ?", id).intValue());
    }

    @Test
    void rejectionNeedsAReason() throws Exception {
        int id = appId("ramu", SWASTHYA);
        loginAs("emp003");
        assertThrows(ValidationException.class, () -> apps.reject(id, "  "));
        Application a = apps.reject(id, "Income certificate not attached");
        assertEquals(ApplicationStatus.REJECTED, a.getStatus());
        assertEquals("Income certificate not attached", a.getRejectionReason());
        assertThrows(InvalidOperationException.class, () -> apps.approve(id, null, false));
    }

    @Test
    void openingASubmittedApplicationStartsReview() throws Exception {
        int id = appId("savitri", 5);   // Ujjwala, submitted, rural development department
        loginAs("emp004");
        ReviewDetails r = apps.openForReview(id);
        assertEquals(ApplicationStatus.UNDER_REVIEW, r.getApplication().getStatus());
        assertTrue(r.getEligibility().isEligible());
        assertTrue(r.getBenefitIfApproved() > 0);
    }

    @Test
    void eachRoleSeesOnlyItsOwnData() throws Exception {
        int ramuApp = appId("ramu", SWASTHYA);
        loginAs("savitri");
        assertThrows(InvalidOperationException.class, () -> apps.history(ramuApp));
        assertThrows(InvalidOperationException.class, () -> apps.approve(ramuApp, null, false));
        assertTrue(apps.myApplications().stream().allMatch(a -> a.getCitizenName().startsWith("Savitri")));

        loginAs("emp001");   // agriculture officer, Swasthya is health's
        assertThrows(InvalidOperationException.class, () -> apps.approve(ramuApp, null, false));
        assertFalse(apps.pendingForMyDepartment().stream().anyMatch(a -> a.getId() == ramuApp));
        assertThrows(InvalidOperationException.class, () -> new AdminService().schemes());
    }

    @Test
    void pendingListIsSortedByPriority() throws Exception {
        loginAs("emp004");
        List<Application> pending = apps.pendingForMyDepartment();
        assertFalse(pending.isEmpty());
        for (int i = 1; i < pending.size(); i++) {
            assertTrue(pending.get(i - 1).getPriorityScore() >= pending.get(i).getPriorityScore());
        }
    }
}
