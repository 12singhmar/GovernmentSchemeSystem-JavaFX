package com.gsms.exception;

/**
 * Base of the GSMS exception hierarchy. Checked, so callers must handle it;
 * the UI catches it and shows getMessage() in an alert.
 */
public class GsmsException extends Exception {

    public GsmsException(String message) {
        super(message);
    }

    public GsmsException(String message, Throwable cause) {
        super(message, cause);
    }
}
