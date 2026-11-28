package com.gsms.exception;

import com.gsms.model.EligibilityResult;

import java.util.List;

/** Thrown when a citizen fails one or more of a scheme's rules (or the scheme is closed). */
public class NotEligibleException extends GsmsException {

    private final List<String> reasons;

    public NotEligibleException(EligibilityResult result) {
        super("Not eligible: " + String.join("; ", result.getFailures()));
        this.reasons = result.getFailures();
    }

    public List<String> getReasons() {
        return reasons;
    }
}
