package com.gsms.service;

import com.gsms.dao.CitizenDAO;
import com.gsms.dao.DocumentDAO;
import com.gsms.exception.DataAccessException;
import com.gsms.exception.GsmsException;
import com.gsms.exception.InvalidOperationException;
import com.gsms.exception.ValidationException;
import com.gsms.model.Citizen;
import com.gsms.model.CitizenDocument;
import com.gsms.model.Officer;
import com.gsms.model.Role;
import com.gsms.util.LoggerUtil;
import com.gsms.util.Session;
import com.gsms.util.Validator;

import java.util.List;
import java.util.logging.Logger;

// Citizen profile and documents.
public class CitizenService {

    private static final Logger LOG = LoggerUtil.getLogger(CitizenService.class);

    private final CitizenDAO citizenDAO = new CitizenDAO();
    private final DocumentDAO documentDAO = new DocumentDAO();

    // Shared by registration and profile edit. Identity fields are checked only when creating.
    static Validator validateCitizen(Citizen c, boolean creating) {
        Validator v = new Validator();
        v.required("Full name", c.getFullName()).maxLength("Full name", c.getFullName(), 100);
        if (creating) {
            v.aadhaar(c.getAadhaarNumber());
            v.check("M".equals(c.getGender()) || "F".equals(c.getGender()), "Select a gender.");
            v.dateOfBirth(c.getDateOfBirth());
        }
        v.check(c.getCategory() != null, "Select a category.");
        v.nonNegative("Annual income", c.getAnnualIncome());
        v.nonNegative("Land holding", c.getLandHoldingAcres());
        v.check(c.getLocationType() != null, "Select rural or urban.");
        v.required("Village / town", c.getVillageTown());
        v.required("District", c.getDistrict());
        v.required("State", c.getState());
        v.pincode(c.getPincode());
        v.phone(c.getPhone(), false);
        v.required("Bank account", c.getBankAccount()).maxLength("Bank account", c.getBankAccount(), 20);
        v.ifsc(c.getIfscCode());
        if (c.getIfscCode() != null) {
            c.setIfscCode(c.getIfscCode().trim().toUpperCase());
        }
        return v;
    }

    public Citizen myProfile() throws GsmsException {
        Citizen me = Session.requireCitizen();
        Citizen fresh = citizenDAO.findById(me.getId());
        if (fresh == null) {
            throw new InvalidOperationException("Profile not found.");
        }
        return fresh;
    }

    public Citizen updateProfile(Citizen edited) throws GsmsException {
        Citizen me = Session.requireCitizen();
        edited.setId(me.getId());
        Validator v = validateCitizen(edited, false);
        if (v.isValid()) {
            v.check(!citizenDAO.bankAccountExists(edited.getBankAccount(), me.getId()),
                    "This bank account is registered to someone else.");
        }
        v.throwIfInvalid();
        citizenDAO.update(edited);
        Citizen fresh = citizenDAO.findById(me.getId());
        Session.refreshProfile(fresh);
        LOG.info("Citizen " + me.getId() + " updated profile");
        return fresh;
    }

    public List<CitizenDocument> myDocuments() throws GsmsException {
        return documentDAO.findByCitizen(Session.requireCitizen().getId());
    }

    public void addDocument(String type, String number) throws GsmsException {
        Citizen me = Session.requireCitizen();
        new Validator().required("Document type", type).required("Document number", number)
                .maxLength("Document number", number, 50).throwIfInvalid();
        CitizenDocument d = new CitizenDocument();
        d.setCitizenId(me.getId());
        d.setDocType(type);
        d.setDocNumber(number.trim());
        try {
            documentDAO.insert(d);
        } catch (DataAccessException e) {
            if (e.isUniqueViolation()) {
                throw new ValidationException("You have already added a " + type + " document.");
            }
            throw e;
        }
    }

    public void removeDocument(int docId) throws GsmsException {
        Citizen me = Session.requireCitizen();
        if (!documentDAO.deletePending(docId, me.getId())) {
            throw new InvalidOperationException("Only documents that are still pending can be removed.");
        }
    }

    // Officer or admin looking at an applicant's documents.
    public List<CitizenDocument> documentsOf(int citizenId) throws GsmsException {
        if (Session.getAccount() == null || Session.getAccount().getRole() == Role.CITIZEN) {
            throw new InvalidOperationException("Not allowed.");
        }
        return documentDAO.findByCitizen(citizenId);
    }

    public void setDocumentStatus(int docId, String status) throws GsmsException {
        Officer officer = Session.requireOfficer();
        documentDAO.setStatus(docId, status, officer.getId());
        LOG.info("Document " + docId + " marked " + status + " by " + Session.getUsername());
    }
}
