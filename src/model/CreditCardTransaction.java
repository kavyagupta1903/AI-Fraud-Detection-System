package model;

import java.math.BigDecimal;

/**
 * Concrete subclass of Transaction representing card-based purchases.
 */
public class CreditCardTransaction extends Transaction {

    private static final long serialVersionUID = 1L;

    private String cardNumberLast4;
    private String cardNetwork; // VISA, MASTERCARD, AMEX, DISCOVER
    private boolean cvvVerified;
    private String billingZip;
    private String cardTier = "CREDIT"; // CREDIT, DEBIT, PREPAID, VIRTUAL
    private boolean luhnValid = true;

    public CreditCardTransaction() {
        super();
        setTransactionType(TransactionType.CREDIT_CARD);
        this.cvvVerified = true;
    }

    public CreditCardTransaction(String transactionId, Long userId, BigDecimal amount, String currency,
                                 String location, String ipAddress, String deviceFingerprint, String category,
                                 String cardNumberLast4, String cardNetwork, boolean cvvVerified, String billingZip) {
        super(transactionId, userId, amount, currency, TransactionType.CREDIT_CARD, location, ipAddress, deviceFingerprint, category);
        this.cardNumberLast4 = cardNumberLast4;
        this.cardNetwork = (cardNetwork != null) ? cardNetwork.toUpperCase() : "VISA";
        this.cvvVerified = cvvVerified;
        this.billingZip = billingZip;
    }

    @Override
    public String getTransactionDetails() {
        return String.format("Credit Card (%s %s ending in %s) | Luhn: %s | CVV: %s | Zip: %s",
                cardNetwork != null ? cardNetwork : "CARD",
                cardTier != null ? cardTier : "CREDIT",
                cardNumberLast4 != null ? cardNumberLast4 : "****",
                luhnValid ? "VALID" : "INVALID",
                cvvVerified ? "YES" : "NO",
                billingZip != null ? billingZip : "N/A");
    }

    @Override
    public double calculateBaseRiskFactor() {
        double baseRisk = 0.05; // standard low baseline for card purchases
        if (!cvvVerified) {
            baseRisk += 0.45; // significant penalty for unverified CVV
        }
        if (!luhnValid) {
            baseRisk += 0.50; // mathematical forgery checksum failure
        }
        if ("PREPAID".equalsIgnoreCase(cardTier)) {
            baseRisk += 0.25; // untraceable prepaid/gift card penalty
        }
        if (getAmount() != null && getAmount().compareTo(new BigDecimal("2500.00")) > 0) {
            baseRisk += 0.15; // elevated risk for large credit card swipes
        }
        return Math.min(1.0, baseRisk);
    }

    public String getCardTier() {
        return cardTier;
    }

    public void setCardTier(String cardTier) {
        this.cardTier = cardTier;
    }

    public boolean isLuhnValid() {
        return luhnValid;
    }

    public void setLuhnValid(boolean luhnValid) {
        this.luhnValid = luhnValid;
    }

    public String getCardNumberLast4() {
        return cardNumberLast4;
    }

    public void setCardNumberLast4(String cardNumberLast4) {
        this.cardNumberLast4 = cardNumberLast4;
    }

    public String getCardNetwork() {
        return cardNetwork;
    }

    public void setCardNetwork(String cardNetwork) {
        this.cardNetwork = cardNetwork;
    }

    public boolean isCvvVerified() {
        return cvvVerified;
    }

    public void setCvvVerified(boolean cvvVerified) {
        this.cvvVerified = cvvVerified;
    }

    public String getBillingZip() {
        return billingZip;
    }

    public void setBillingZip(String billingZip) {
        this.billingZip = billingZip;
    }
}
