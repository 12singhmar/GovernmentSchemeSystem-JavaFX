package com.gsms.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Outcome of checking one citizen against one scheme.
 * Every rule that applies is recorded with what was required, what the citizen has, and whether it was met,
 * so screens can show the check rule by rule. Failed rules also get a full sentence for error messages.
 */
public class EligibilityResult {

    /** One row of the eligibility check, e.g. Age | 21 to 70 | 48 | met. */
    public static class RuleCheck {
        private final String rule;
        private final String required;
        private final String actual;
        private final boolean met;

        public RuleCheck(String rule, String required, String actual, boolean met) {
            this.rule = rule;
            this.required = required;
            this.actual = actual;
            this.met = met;
        }

        public String getRule() { return rule; }
        public String getRequired() { return required; }
        public String getActual() { return actual; }
        public boolean isMet() { return met; }
    }

    private final List<RuleCheck> checks = new ArrayList<>();
    private final List<String> failures = new ArrayList<>();

    /** Records one rule; if it is not met, the reason is added to the failure list. */
    public void check(String rule, String required, String actual, boolean met, String reasonIfNotMet) {
        checks.add(new RuleCheck(rule, required, actual, met));
        if (!met) {
            failures.add(reasonIfNotMet);
        }
    }

    public void fail(String reason) {
        failures.add(reason);
    }

    public boolean isEligible() {
        return failures.isEmpty();
    }

    public List<RuleCheck> getChecks() {
        return Collections.unmodifiableList(checks);
    }

    public List<String> getFailures() {
        return Collections.unmodifiableList(failures);
    }

    @Override
    public String toString() {
        return isEligible() ? "ELIGIBLE" : "NOT ELIGIBLE: " + String.join("; ", failures);
    }
}
