package com.escheatment.model;

public enum PropertyType {
    BANK_ACCOUNT,
    INSURANCE,
    PAYROLL,
    STOCK_DIVIDEND,
    UTILITY_DEPOSIT,
    TAX_REFUND,
    SAFE_DEPOSIT,
    TRUST,
    COURT_DEPOSIT,
    OTHER;

    /**
     * Map common state-specific property type strings to our enum.
     */
    public static PropertyType fromStateCode(String raw) {
        if (raw == null) return OTHER;
        String upper = raw.toUpperCase().trim();

        if (upper.contains("BANK") || upper.contains("CHECK") || upper.contains("DEMAND DEPOSIT")
                || upper.contains("SAVING") || upper.contains("CD") || upper.contains("CERTIFICATE")) {
            return BANK_ACCOUNT;
        }
        if (upper.contains("INSURANCE") || upper.contains("LIFE") || upper.contains("ANNUIT")) {
            return INSURANCE;
        }
        if (upper.contains("WAGE") || upper.contains("PAYROLL") || upper.contains("SALARY")
                || upper.contains("COMMISSION")) {
            return PAYROLL;
        }
        if (upper.contains("STOCK") || upper.contains("DIVIDEND") || upper.contains("SHARE")
                || upper.contains("EQUITY") || upper.contains("MUTUAL FUND")) {
            return STOCK_DIVIDEND;
        }
        if (upper.contains("UTILITY") || upper.contains("DEPOSIT") || upper.contains("REFUND")) {
            return UTILITY_DEPOSIT;
        }
        if (upper.contains("TAX")) {
            return TAX_REFUND;
        }
        if (upper.contains("SAFE") || upper.contains("BOX")) {
            return SAFE_DEPOSIT;
        }
        if (upper.contains("TRUST")) {
            return TRUST;
        }
        if (upper.contains("COURT") || upper.contains("ESCROW")) {
            return COURT_DEPOSIT;
        }
        return OTHER;
    }
}
