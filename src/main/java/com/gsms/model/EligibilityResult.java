package com.gsms.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Outcome of checking one citizen against one scheme. Every failed rule is listed, not just the first. */
public class EligibilityResult {

    private final List<String> failures = new ArrayList<>();

    public void fail(String reason) {
        failures.add(reason);
    }

    public boolean isEligible() {
        return failures.isEmpty();
    }

    public List<String> getFailures() {
        return Collections.unmodifiableList(failures);
    }

    @Override
    public String toString() {
        return isEligible() ? "ELIGIBLE" : "NOT ELIGIBLE: " + String.join("; ", failures);
    }
}
