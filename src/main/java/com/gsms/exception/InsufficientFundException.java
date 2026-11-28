package com.gsms.exception;

/** The scheme's fund pool cannot cover the benefit amount. */
public class InsufficientFundException extends GsmsException {

    private final double available;
    private final double required;

    public InsufficientFundException(String schemeName, double available, double required) {
        super("Insufficient funds in the " + schemeName + " pool: " + com.gsms.util.Fmt.money(available)
                + " available, " + com.gsms.util.Fmt.money(required) + " required.");
        this.available = available;
        this.required = required;
    }

    public double getAvailable() {
        return available;
    }

    public double getRequired() {
        return required;
    }
}
