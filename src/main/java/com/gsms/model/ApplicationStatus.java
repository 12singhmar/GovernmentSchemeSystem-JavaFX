package com.gsms.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Application lifecycle:
 * <pre>
 *   SUBMITTED -> UNDER_REVIEW -> APPROVED -> DISBURSED
 *                             \-> REJECTED
 * </pre>
 */
public enum ApplicationStatus {
    SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED, DISBURSED;

    /** Which statuses this one may move to next. */
    public Set<ApplicationStatus> nextAllowed() {
        switch (this) {
            case SUBMITTED:
                return EnumSet.of(UNDER_REVIEW);
            case UNDER_REVIEW:
                return EnumSet.of(APPROVED, REJECTED);
            case APPROVED:
                return EnumSet.of(DISBURSED);
            default:
                return EnumSet.noneOf(ApplicationStatus.class);
        }
    }

    public boolean canMoveTo(ApplicationStatus next) {
        return nextAllowed().contains(next);
    }

    /** Still waiting for an officer's decision. */
    public boolean isPending() {
        return this == SUBMITTED || this == UNDER_REVIEW;
    }

    public String label() {
        String s = name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
