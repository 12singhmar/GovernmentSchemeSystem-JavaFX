package com.gsms.exception;

/** The action is not allowed right now, e.g. approving an application that is already disbursed. */
public class InvalidOperationException extends GsmsException {

    public InvalidOperationException(String message) {
        super(message);
    }
}
