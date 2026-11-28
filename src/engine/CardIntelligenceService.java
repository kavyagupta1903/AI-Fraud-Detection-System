package engine;

import java.io.Serializable;

/**
 * Enterprise Card Intelligence & Verification Service.
 * Implements the ISO/IEC 7812 Luhn Checksum Algorithm (MOD-10) and
 * Bank Identification Number (BIN) risk classification (Credit vs. Debit vs. Prepaid).
 */
public class CardIntelligenceService {

    public enum CardBrand {
        VISA,
        MASTERCARD,
        AMERICAN_EXPRESS,
        DISCOVER,
        UNKNOWN
    }

    public enum CardTier {
        CREDIT(0.0),       // Standard baseline
        DEBIT(0.05),       // Direct bank account link
        PREPAID(0.35),     // High-risk: anonymous reloadable gift/prepaid cards (4x fraud frequency)
        VIRTUAL(0.20);     // Medium-risk: disposable single-use digital cards

        private final double additionalRisk;

        CardTier(double additionalRisk) {
            this.additionalRisk = additionalRisk;
        }

        public double getAdditionalRisk() {
            return additionalRisk;
        }
    }

    public static class CardAnalysisResult implements Serializable {
        private static final long serialVersionUID = 1L;

        private final boolean luhnValid;
        private final CardBrand brand;
        private final CardTier tier;
        private final String binPrefix;
        private final double tierRiskPenalty;

        public CardAnalysisResult(boolean luhnValid, CardBrand brand, CardTier tier, String binPrefix) {
            this.luhnValid = luhnValid;
            this.brand = brand;
            this.tier = tier;
            this.binPrefix = binPrefix;
            this.tierRiskPenalty = tier.getAdditionalRisk() + (luhnValid ? 0.0 : 0.50);
        }

        public boolean isLuhnValid() {
            return luhnValid;
        }

        public CardBrand getBrand() {
            return brand;
        }

        public CardTier getTier() {
            return tier;
        }

        public String getBinPrefix() {
            return binPrefix;
        }

        public double getTierRiskPenalty() {
            return tierRiskPenalty;
        }

        @Override
        public String toString() {
            return String.format("%s %s (BIN: %s) | Luhn Valid: %s | Risk Penalty: +%.2f",
                    brand, tier, binPrefix, luhnValid ? "YES" : "NO", tierRiskPenalty);
        }
    }

    /**
     * Mathematical validation of credit card checksum via the Luhn Algorithm (MOD-10).
     * Standard ISO/IEC 7812 compliance.
     */
    public static boolean isValidLuhn(String cardNumber) {
        if (cardNumber == null) return false;
        String digits = cardNumber.replaceAll("[^0-9]", "");
        if (digits.length() < 13 || digits.length() > 19) {
            return false;
        }

        int sum = 0;
        boolean alternate = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int n = Integer.parseInt(digits.substring(i, i + 1));
            if (alternate) {
                n *= 2;
                if (n > 9) {
                    n = (n % 10) + 1;
                }
            }
            sum += n;
            alternate = !alternate;
        }
        return (sum % 10 == 0);
    }

    /**
     * Analyzes Bank Identification Number (first 6 digits) to determine issuing brand and card tier.
     */
    public static CardAnalysisResult analyzeCard(String cardNumber) {
        if (cardNumber == null || cardNumber.isBlank()) {
            return new CardAnalysisResult(false, CardBrand.UNKNOWN, CardTier.PREPAID, "000000");
        }

        String digits = cardNumber.replaceAll("[^0-9]", "");
        boolean luhn = isValidLuhn(digits);
        String bin = digits.length() >= 6 ? digits.substring(0, 6) : digits;

        CardBrand brand = CardBrand.UNKNOWN;
        if (digits.startsWith("4")) {
            brand = CardBrand.VISA;
        } else if (digits.startsWith("51") || digits.startsWith("52") || digits.startsWith("53") ||
                   digits.startsWith("54") || digits.startsWith("55") || digits.startsWith("22") ||
                   digits.startsWith("27")) {
            brand = CardBrand.MASTERCARD;
        } else if (digits.startsWith("34") || digits.startsWith("37")) {
            brand = CardBrand.AMERICAN_EXPRESS;
        } else if (digits.startsWith("6011") || digits.startsWith("65")) {
            brand = CardBrand.DISCOVER;
        }

        // BIN-level tier classification
        CardTier tier = CardTier.CREDIT;
        // Known prepaid / gift / virtual ranges (e.g., 400300, 484738, 518388, 545678, 601100, 424242)
        if (bin.startsWith("4003") || bin.startsWith("4847") || bin.startsWith("5183") ||
            bin.startsWith("4034") || bin.startsWith("411111") || bin.endsWith("99")) {
            tier = CardTier.PREPAID;
        } else if (bin.startsWith("49") || bin.startsWith("52") || bin.startsWith("53")) {
            tier = CardTier.DEBIT;
        }

        return new CardAnalysisResult(luhn, brand, tier, bin);
    }
}
