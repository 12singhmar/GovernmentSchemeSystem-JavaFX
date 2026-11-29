package com.gsms.exception;

// Parent of all our exceptions. It is a checked exception, so the compiler makes callers handle it.
public class GsmsException extends Exception {

    public GsmsException(String message) {
        super(message);
    }

    public GsmsException(String message, Throwable cause) {
        super(message, cause);
    }
}
