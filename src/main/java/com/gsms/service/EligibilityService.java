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

        // the scheme itself must be open
        boolean open = s.isOpenOn(on);
        String why;
        if (!s.isActive()) {
            why = "The scheme is currently inactive.";
        } else if (s.getLaunchDate() != null && s.getLaunchDate().isAfter(on)) {
            why = "The scheme opens on " + Fmt.date(s.getLaunchDate()) + ".";
        } else {
            why = "The scheme closed on " + Fmt.date(s.getEndDate()) + ".";
        }
        result.check("Scheme", "Open for applications", open ? "Open" : s.getStatusText(), open, why);

        if (!"ALL".equalsIgnoreCase(s.getApplicableStates())) {
            Set<String> states = new HashSet<>();
            for (String st : Arrays.asList(s.getApplicableStates().split(","))) {
                states.add(st.trim().toLowerCase());
            }
            boolean ok = states.contains(c.getState().trim().toLowerCase());
            result.check("State", s.getApplicableStates(), c.getState(), ok,
                    "The scheme is not offered in " + c.getState() + ".");
        }

        EligibilityRule r = s.getRule();
        if (r == null) {
            result.fail("No eligibility rules have been set for this scheme yet.");
            return result;
        }

        int age = c.getAgeOn(on);
        result.check("Age", r.getMinAge() + " to " + r.getMaxAge(), String.valueOf(age),
                age >= r.getMinAge() && age <= r.getMaxAge(),
                "Age " + age + " is outside the allowed range " + r.getMinAge() + "-" + r.getMaxAge() + ".");

        double income = c.getAnnualIncome();
        if (r.getMaxIncome() != null) {
            result.check("Annual income", "up to " + Fmt.money(r.getMaxIncome()), Fmt.money(income),
                    income <= r.getMaxIncome(),
                    "Annual income " + Fmt.money(income) + " is above the limit of " + Fmt.money(r.getMaxIncome()) + ".");
        }
        if (r.getMinIncome() > 0) {
            result.check("Minimum income", "at least " + Fmt.money(r.getMinIncome()), Fmt.money(income),
                    income >= r.getMinIncome(),
                    "Annual income " + Fmt.money(income) + " is below the minimum of " + Fmt.money(r.getMinIncome()) + ".");
        }
        Set<String> categories = r.getCategorySet();
        if (!categories.isEmpty()) {
            result.check("Category", r.getAllowedCategories().replace(",", ", "), c.getCategory(),
                    categories.contains(c.getCategory()),
                    "Category " + c.getCategory() + " is not eligible (allowed: " + r.getAllowedCategories() + ").");
        }
        if (!"ALL".equals(r.getLocationType())) {
            result.check("Location", capitalise(r.getLocationType()), capitalise(c.getLocationType()),
                    r.getLocationType().equals(c.getLocationType()),
                    "The scheme is for " + r.getLocationType().toLowerCase() + " residents only.");
        }
        if (!"ALL".equals(r.getGenderRestriction())) {
            String needed = "F".equals(r.getGenderRestriction()) ? "Women" : "Men";
            result.check("Gender", needed, "F".equals(c.getGender()) ? "Female" : "Male",
                    r.getGenderRestriction().equals(c.getGender()),
                    "The scheme is for " + needed.toLowerCase() + " only.");
        }
        if (r.getMinLandAcres() > 0) {
            result.check("Land holding", "at least " + r.getMinLandAcres() + " acres", c.getLandHoldingAcres() + " acres",
                    c.getLandHoldingAcres() >= r.getMinLandAcres(),
                    "Land holding " + c.getLandHoldingAcres() + " acres is below the minimum of "
                            + r.getMinLandAcres() + " acres.");
        }
        return result;
    }

    private static String capitalise(String s) {
        return s == null || s.isEmpty() ? "" : s.charAt(0) + s.substring(1).toLowerCase();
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
