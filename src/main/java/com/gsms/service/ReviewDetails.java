package com.gsms.service;

import com.gsms.model.Application;
import com.gsms.model.AuditEntry;
import com.gsms.model.Citizen;
import com.gsms.model.CitizenDocument;
import com.gsms.model.EligibilityResult;
import com.gsms.model.Scheme;

import java.util.List;

/** Everything the officer's review screen needs, loaded in one go. */
public class ReviewDetails {

    private final Application application;
    private final Citizen applicant;
    private final Scheme scheme;
    private final EligibilityResult eligibility;
    private final double benefitIfApproved;
    private final List<CitizenDocument> documents;
    private final List<AuditEntry> history;

    public ReviewDetails(Application application, Citizen applicant, Scheme scheme, EligibilityResult eligibility,
                         double benefitIfApproved, List<CitizenDocument> documents, List<AuditEntry> history) {
        this.application = application;
        this.applicant = applicant;
        this.scheme = scheme;
        this.eligibility = eligibility;
        this.benefitIfApproved = benefitIfApproved;
        this.documents = documents;
        this.history = history;
    }

    public Application getApplication() { return application; }
    public Citizen getApplicant() { return applicant; }
    public Scheme getScheme() { return scheme; }
    public EligibilityResult getEligibility() { return eligibility; }
    public double getBenefitIfApproved() { return benefitIfApproved; }
    public List<CitizenDocument> getDocuments() { return documents; }
    public List<AuditEntry> getHistory() { return history; }
}
