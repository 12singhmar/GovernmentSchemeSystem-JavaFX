package com.gsms.exception;

import java.util.Collections;
import java.util.List;

/** Bad form input. Carries every problem found so the user can fix them all at once. */
public class ValidationException extends GsmsException {

    private final List<String> errors;

    public ValidationException(List<String> errors) {
        super(String.join("\n", errors));
        this.errors = Collections.unmodifiableList(errors);
    }

    public ValidationException(String error) {
        this(List.of(error));
    }

    public List<String> getErrors() {
        return errors;
    }
}
