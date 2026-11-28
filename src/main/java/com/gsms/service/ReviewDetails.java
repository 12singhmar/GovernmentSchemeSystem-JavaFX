package com.gsms.service;

import com.gsms.model.Application;
import com.gsms.model.AuditEntry;
import com.gsms.model.Citizen;
import com.gsms.model.CitizenDocument;
import com.gsms.model.EligibilityResult;
import com.gsms.model.Scheme;

import java.util.List;

/** Everything an officer needs on the review screen, loaded in one call. */
public record ReviewDetails(Application application,
                            Citizen applicant,
                            Scheme scheme,
                            EligibilityResult eligibility,
                            double benefitIfApproved,
                            List<CitizenDocument> documents,
                            List<AuditEntry> history) {
}
