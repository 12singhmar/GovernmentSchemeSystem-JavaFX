package com.gsms.model;

import java.time.LocalDate;
import java.time.Period;

public class Citizen extends Person {

    private String aadhaarNumber;
    private String gender;          // M / F
    private LocalDate dateOfBirth;
    private String category;        // SC / ST / OBC / GEN
    private double annualIncome;
    private String occupation;
    private double landHoldingAcres;
    private String locationType;    // RURAL / URBAN
    private String villageTown;
    private String district;
    private String state;
    private String pincode;
    private String bankAccount;
    private String ifscCode;
    private boolean verified;
    private LocalDate registrationDate;

    @Override
    public Role getRole() {
        return Role.CITIZEN;
    }

    /** Age is derived from date of birth (the Oracle table stored it, which goes stale). */
    public int getAge() {
        return getAgeOn(LocalDate.now());
    }

    public int getAgeOn(LocalDate day) {
        return dateOfBirth == null ? 0 : Period.between(dateOfBirth, day).getYears();
    }

    public String getMaskedAadhaar() {
        return aadhaarNumber == null || aadhaarNumber.length() < 4 ? ""
                : "XXXX XXXX " + aadhaarNumber.substring(aadhaarNumber.length() - 4);
    }

    public String getAadhaarNumber() { return aadhaarNumber; }
    public void setAadhaarNumber(String v) { this.aadhaarNumber = v; }
    public String getGender() { return gender; }
    public void setGender(String v) { this.gender = v; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate v) { this.dateOfBirth = v; }
    public String getCategory() { return category; }
    public void setCategory(String v) { this.category = v; }
    public double getAnnualIncome() { return annualIncome; }
    public void setAnnualIncome(double v) { this.annualIncome = v; }
    public String getOccupation() { return occupation; }
    public void setOccupation(String v) { this.occupation = v; }
    public double getLandHoldingAcres() { return landHoldingAcres; }
    public void setLandHoldingAcres(double v) { this.landHoldingAcres = v; }
    public String getLocationType() { return locationType; }
    public void setLocationType(String v) { this.locationType = v; }
    public String getVillageTown() { return villageTown; }
    public void setVillageTown(String v) { this.villageTown = v; }
    public String getDistrict() { return district; }
    public void setDistrict(String v) { this.district = v; }
    public String getState() { return state; }
    public void setState(String v) { this.state = v; }
    public String getPincode() { return pincode; }
    public void setPincode(String v) { this.pincode = v; }
    public String getBankAccount() { return bankAccount; }
    public void setBankAccount(String v) { this.bankAccount = v; }
    public String getIfscCode() { return ifscCode; }
    public void setIfscCode(String v) { this.ifscCode = v; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean v) { this.verified = v; }
    public LocalDate getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(LocalDate v) { this.registrationDate = v; }
}
