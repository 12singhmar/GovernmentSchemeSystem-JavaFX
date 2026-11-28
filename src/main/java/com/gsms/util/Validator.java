package com.gsms.util;

import com.gsms.exception.ValidationException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Collects every input problem, then throws them together:
 * <pre>
 *   new Validator().required("Name", name).aadhaar(aadhaar).throwIfInvalid();
 * </pre>
 */
public class Validator {

    private static final Pattern AADHAAR = Pattern.compile("\\d{12}");
    private static final Pattern PHONE = Pattern.compile("\\d{10}");
    private static final Pattern PINCODE = Pattern.compile("\\d{6}");
    private static final Pattern IFSC = Pattern.compile("[A-Z]{4}0[A-Z0-9]{6}");
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{3,30}");
    private static final Pattern FIN_YEAR = Pattern.compile("\\d{4}-\\d{2}");

    private final List<String> errors = new ArrayList<>();

    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public Validator error(String message) {
        errors.add(message);
        return this;
    }

    public Validator check(boolean ok, String message) {
        if (!ok) {
            errors.add(message);
        }
        return this;
    }

    public Validator required(String field, String value) {
        return check(!isBlank(value), field + " is required.");
    }

    public Validator required(String field, Object value) {
        return check(value != null, field + " is required.");
    }

    public Validator maxLength(String field, String value, int max) {
        return check(value == null || value.trim().length() <= max, field + " must be at most " + max + " characters.");
    }

    public Validator aadhaar(String value) {
        return check(value != null && AADHAAR.matcher(value.trim()).matches(), "Aadhaar number must be exactly 12 digits.");
    }

    public Validator phone(String value, boolean required) {
        if (isBlank(value)) {
            return check(!required, "Phone number is required.");
        }
        return check(PHONE.matcher(value.trim()).matches(), "Phone number must be 10 digits.");
    }

    public Validator pincode(String value) {
        if (isBlank(value)) {
            return this;
        }
        return check(PINCODE.matcher(value.trim()).matches(), "Pincode must be 6 digits.");
    }

    public Validator ifsc(String value) {
        return check(value != null && IFSC.matcher(value.trim().toUpperCase()).matches(),
                "IFSC code must look like SBIN0001234 (4 letters, 0, then 6 letters or digits).");
    }

    public Validator username(String value) {
        return check(value != null && USERNAME.matcher(value.trim()).matches(),
                "Username must be 3-30 letters, digits or underscores.");
    }

    public Validator password(String value, String confirm) {
        check(value != null && value.length() >= 6, "Password must be at least 6 characters.");
        return check(value != null && value.equals(confirm), "Passwords do not match.");
    }

    public Validator nonNegative(String field, double value) {
        return check(value >= 0, field + " cannot be negative.");
    }

    public Validator positive(String field, double value) {
        return check(value > 0, field + " must be greater than zero.");
    }

    public Validator range(String field, int value, int min, int max) {
        return check(value >= min && value <= max, field + " must be between " + min + " and " + max + ".");
    }

    public Validator dateOfBirth(LocalDate dob) {
        if (dob == null) {
            return error("Date of birth is required.");
        }
        check(!dob.isAfter(LocalDate.now()), "Date of birth cannot be in the future.");
        return check(dob.isAfter(LocalDate.now().minusYears(121)), "Date of birth is too far in the past.");
    }

    public Validator financialYear(String value) {
        return check(value != null && FIN_YEAR.matcher(value.trim()).matches(), "Financial year must look like 2026-27.");
    }

    public boolean isValid() {
        return errors.isEmpty();
    }

    public void throwIfInvalid() throws ValidationException {
        if (!errors.isEmpty()) {
            throw new ValidationException(new ArrayList<>(errors));
        }
    }

    /** Parses a number typed into a form; adds an error and returns the fallback if it is not one. */
    public double parseDouble(String field, String text, double fallback) {
        if (isBlank(text)) {
            error(field + " is required.");
            return fallback;
        }
        try {
            return Double.parseDouble(text.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            error(field + " must be a number.");
            return fallback;
        }
    }

    public Double parseOptionalDouble(String field, String text) {
        if (isBlank(text)) {
            return null;
        }
        try {
            return Double.parseDouble(text.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            error(field + " must be a number.");
            return null;
        }
    }

    public int parseInt(String field, String text, int fallback) {
        if (isBlank(text)) {
            error(field + " is required.");
            return fallback;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            error(field + " must be a whole number.");
            return fallback;
        }
    }
}
