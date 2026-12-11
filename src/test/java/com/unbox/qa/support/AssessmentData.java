package com.unbox.qa.support;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.regex.Pattern;

public final class AssessmentData {
    public static final String SEARCH_TERM = "mobile";
    private static final int FIRST_PAGE_END = 24;
    private static final Pattern SEARCH_SUMMARY = Pattern.compile(
            "^Showing\\s+1\\s*[-\\u2013]\\s*" + FIRST_PAGE_END + "\\s+of\\s+"
                    + "([1-9]\\d*|[1-9]\\d{0,2}(?:,\\d{2})*,\\d{3}|[1-9]\\d{0,2}(?:,\\d{3})+)"
                    + "\\s+results\\s+for\\s+[\"\\u201c]"
                    + Pattern.quote(SEARCH_TERM) + "[\"\\u201d]$");
    public static final int FIRST_PHONE = 10;
    public static final int SECOND_PHONE = 11;
    public static final String START_QUANTITY = "1";
    public static final String UPDATED_QUANTITY = "2";
    public static final String EMPTY_CART_HEADING = "Missing Cart items?";
    public static final String EMPTY_CART_LOGIN = "Login to see the items you added previously";

    private static final Pattern PRICE = Pattern.compile(
            "^\\u20B9\\s*(\\d+|\\d{1,3}(?:,\\d{2})*,\\d{3}|\\d{1,3}(?:,\\d{3})+)(\\.\\d{2})?$");

    private AssessmentData() {}

    public static boolean isValidSearchSummary(String text) {
        var match = SEARCH_SUMMARY.matcher(normalize(text));
        return match.matches() && new BigInteger(match.group(1).replace(",", ""))
                .compareTo(BigInteger.valueOf(FIRST_PAGE_END)) >= 0;
    }

    public static boolean isPrice(String text) {
        return PRICE.matcher(normalize(text)).matches();
    }

    public static BigDecimal price(String text) {
        var match = PRICE.matcher(normalize(text));
        if (!match.matches()) {
            throw new IllegalArgumentException("Expected a single INR price, found: " + text);
        }
        return new BigDecimal(match.group(1).replace(",", "") + (match.group(2) == null ? "" : match.group(2)));
    }

    public static String normalize(String text) {
        return text.replace('\u00a0', ' ').replaceAll("\\s+", " ").strip();
    }

    public static String quantityNotice(String product) {
        return "You've changed '" + product + "' QUANTITY to '" + UPDATED_QUANTITY + "'";
    }

    public static Pattern removalNotice(String product) {
        return Pattern.compile("(?i)^(?!.*[\\r\\n]).*(?<![\\p{L}\\p{N}])"
                + Pattern.quote(product) + "(?![\\p{L}\\p{N}]).*\\bfrom your cart\\b.*$");
    }
}
