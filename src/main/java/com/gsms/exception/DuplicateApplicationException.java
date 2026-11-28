package com.gsms.exception;

/** A citizen already has a live (not rejected) application for the same scheme. */
public class DuplicateApplicationException extends GsmsException {

    public DuplicateApplicationException(String schemeName) {
        super("You already have an active application for " + schemeName
                + ". You can apply again only if that one is rejected.");
    }
}
