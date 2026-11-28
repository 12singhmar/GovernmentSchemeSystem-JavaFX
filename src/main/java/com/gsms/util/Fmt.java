package com.gsms.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Display formatting shared by screens, messages and reports. */
public final class Fmt {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private Fmt() {
    }

    /** 7599670048.5 -> "₹7,59,96,70,048.50" (Indian lakh/crore digit grouping). */
    public static String money(Double amount) {
        if (amount == null) {
            return "";
        }
        long paise = Math.round(Math.abs(amount) * 100);
        String rupees = Long.toString(paise / 100);
        StringBuilder grouped = new StringBuilder();
        if (rupees.length() <= 3) {
            grouped.append(rupees);
        } else {
            String rest = rupees.substring(0, rupees.length() - 3);
            for (int i = 0; i < rest.length(); i++) {
                if (i > 0 && (rest.length() - i) % 2 == 0) {
                    grouped.append(',');
                }
                grouped.append(rest.charAt(i));
            }
            grouped.append(',').append(rupees.substring(rupees.length() - 3));
        }
        return (amount < 0 ? "-" : "") + "₹" + grouped + String.format(".%02d", paise % 100);
    }

    public static String date(LocalDate d) {
        return d == null ? "" : d.format(DATE);
    }

    public static String percent(double p) {
        return String.format("%.2f%%", p);
    }
}
