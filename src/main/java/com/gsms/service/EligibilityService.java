package com.gsms.service;

import com.gsms.model.Citizen;
import com.gsms.model.EligibilityResult;
import com.gsms.model.EligibilityRule;
import com.gsms.model.Scheme;
import com.gsms.util.Fmt;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Java versions of the Oracle functions check_eligibility, calculate_benefit and
 * get_priority_score. Pure logic, no database access, so it is easy to unit test.
 */
public class EligibilityService {

    /** Checks every rule and lists all failures (Oracle stopped at the first one). */
    public EligibilityResult evaluate(Citizen c, Scheme s, LocalDate on) {
        EligibilityResult result = new EligibilityResult();

        if (!s.isActive()) {
            result.fail("The scheme is currently inactive.");
        }
        if (s.getLaunchDate() != null && s.getLaunchDate().isAfter(on)) {
            result.fail("The scheme opens on " + Fmt.date(s.getLaunchDate()) + ".");
        }
        if (s.getEndDate() != null && s.getEndDate().isBefore(on)) {
            result.fail("The scheme closed on " + Fmt.date(s.getEndDate()) + ".");
        }
        if (!"ALL".equalsIgnoreCase(s.getApplicableStates())) {
            Set<String> states = new HashSet<>();
            for (String st : Arrays.asList(s.getApplicableStates().split(","))) {
                states.add(st.trim().toLowerCase());
            }
            if (!states.contains(c.getState().trim().toLowerCase())) {
                result.fail("The scheme is not offered in " + c.getState() + ".");
            }
        }

        EligibilityRule r = s.getRule();
        if (r == null) {
            result.fail("No eligibility rules have been set for this scheme yet.");
            return result;
        }

        int age = c.getAgeOn(on);
        if (age < r.getMinAge() || age > r.getMaxAge()) {
            result.fail("Age " + age + " is outside the allowed range " + r.getMinAge() + "-" + r.getMaxAge() + ".");
        }
        if (r.getMaxIncome() != null && c.getAnnualIncome() > r.getMaxIncome()) {
            result.fail("Annual income " + Fmt.money(c.getAnnualIncome()) + " is above the limit of "
                    + Fmt.money(r.getMaxIncome()) + ".");
        }
        if (c.getAnnualIncome() < r.getMinIncome()) {
            result.fail("Annual income " + Fmt.money(c.getAnnualIncome()) + " is below the minimum of "
                    + Fmt.money(r.getMinIncome()) + ".");
        }
        Set<String> categories = r.getCategorySet();
        if (!categories.isEmpty() && !categories.contains(c.getCategory())) {
            result.fail("Category " + c.getCategory() + " is not eligible (allowed: " + r.getAllowedCategories() + ").");
        }
        if (!"ALL".equals(r.getLocationType()) && !r.getLocationType().equals(c.getLocationType())) {
            result.fail("The scheme is for " + r.getLocationType().toLowerCase() + " residents only.");
        }
        if (!"ALL".equals(r.getGenderRestriction()) && !r.getGenderRestriction().equals(c.getGender())) {
            result.fail("The scheme is for " + ("F".equals(r.getGenderRestriction()) ? "women" : "men") + " only.");
        }
        if (r.getMinLandAcres() > 0 && c.getLandHoldingAcres() < r.getMinLandAcres()) {
            result.fail("Land holding " + c.getLandHoldingAcres() + " acres is below the minimum of "
                    + r.getMinLandAcres() + " acres.");
        }
        return result;
    }

    public EligibilityResult evaluate(Citizen c, Scheme s) {
        return evaluate(c, s, LocalDate.now());
    }

    /**
     * Base amount scaled by income band, raised for SC/ST (+20%), OBC (+10%), rural (+8%)
     * and senior citizens (+12%), capped at the scheme maximum. Same formula as the Oracle version.
     */
    public double calculateBenefit(Citizen c, Scheme s, LocalDate on) {
        double income = c.getAnnualIncome();
        double factor;
        if (income <= 50000) {
            factor = 1.00;
        } else if (income <= 150000) {
            factor = 0.88;
        } else if (income <= 300000) {
            factor = 0.75;
        } else if (income <= 500000) {
            factor = 0.60;
        } else {
            factor = 0.40;
        }
        double benefit = s.getBaseBenefitAmount() * factor;

        switch (c.getCategory()) {
            case "SC":
            case "ST":
                benefit *= 1.20;
                break;
            case "OBC":
                benefit *= 1.10;
                break;
            default:
                break;
        }
        if ("RURAL".equals(c.getLocationType())) {
            benefit *= 1.08;
        }
        if (c.getAgeOn(on) >= 60) {
            benefit *= 1.12;
        }
        double rounded = Math.round(benefit * 100.0) / 100.0;
        return Math.min(rounded, s.getMaxBenefitAmount());
    }

    public double calculateBenefit(Citizen c, Scheme s) {
        return calculateBenefit(c, s, LocalDate.now());
    }

    /** 0-100: lower income, SC/ST/OBC, rural and senior applicants are reviewed first. */
    public int priorityScore(Citizen c, LocalDate on) {
        double income = c.getAnnualIncome();
        int score;
        if (income <= 50000) {
            score = 50;
        } else if (income <= 100000) {
            score = 44;
        } else if (income <= 200000) {
            score = 36;
        } else if (income <= 350000) {
            score = 26;
        } else if (income <= 500000) {
            score = 16;
        } else {
            score = 5;
        }
        switch (c.getCategory()) {
            case "ST":
                score += 25;
                break;
            case "SC":
                score += 22;
                break;
            case "OBC":
                score += 14;
                break;
            default:
                score += 5;
        }
        score += "RURAL".equals(c.getLocationType()) ? 15 : 5;
        if (c.getAgeOn(on) >= 60) {
            score += 10;
        }
        return Math.min(score, 100);
    }

    public int priorityScore(Citizen c) {
        return priorityScore(c, LocalDate.now());
    }
}
