package engine;

import model.Transaction;
import model.TransactionRiskFactor;
import model.UserBehaviorProfile;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Phase 1 Behavioral Transaction Profiling Engine.
 * Evaluates a candidate transaction against a user's persisted spending baseline
 * (mean, Welford online standard deviation, maximum amount, common locations,
 * trusted devices, typical transaction hours, and preferred rail) and updates
 * positive baselines cleanly as legitimate transactions settle.
 */
public class BehavioralProfiler {

    public static class BehavioralAssessment {
        public final double behavioralRiskScore;
        public final double zScore;
        public final boolean amountSpike;
        public final boolean unfamiliarLocation;
        public final boolean unfamiliarDevice;
        public final boolean unusualTime;
        public final boolean unusualType;
        public final List<String> triggeredCodes;
        public final List<TransactionRiskFactor> factors;

        public BehavioralAssessment(double behavioralRiskScore, double zScore, boolean amountSpike,
                                    boolean unfamiliarLocation, boolean unfamiliarDevice,
                                    boolean unusualTime, boolean unusualType,
                                    List<String> triggeredCodes, List<TransactionRiskFactor> factors) {
            this.behavioralRiskScore = Math.max(0.0, Math.min(1.0, behavioralRiskScore));
            this.zScore = zScore;
            this.amountSpike = amountSpike;
            this.unfamiliarLocation = unfamiliarLocation;
            this.unusualTime = unusualTime;
            this.unfamiliarDevice = unfamiliarDevice;
            this.unusualType = unusualType;
            this.triggeredCodes = Collections.unmodifiableList(triggeredCodes);
            this.factors = Collections.unmodifiableList(factors);
        }
    }

    /**
     * Compares a transaction against the user's persistent behavioral profile.
     */
    public static BehavioralAssessment evaluate(Transaction tx, UserBehaviorProfile profile) {
        List<String> codes = new ArrayList<>();
        List<TransactionRiskFactor> factors = new ArrayList<>();

        if (tx == null || profile == null || profile.getTxCount() < 2) {
            return new BehavioralAssessment(0.0, 0.0, false, false, false, false, false, codes, factors);
        }

        double amount = tx.getAmount() != null ? tx.getAmount().doubleValue() : 0.0;
        double score = 0.0;

        // 1. Amount Z-Score & Max Historical Multiplier
        double stdDev = Math.max(15.0, profile.getStdDevAmount());
        double zScore = (amount - profile.getAvgAmount()) / stdDev;
        boolean amountSpike = false;

        if ((profile.getMaxAmount() > 0 && amount > profile.getMaxAmount() * 3.0 && amount > 500.0) || zScore > 3.0) {
            amountSpike = true;
            double amtPenalty = Math.min(0.65, 0.35 + Math.max(0.0, (zScore - 3.0) * 0.06));
            score += amtPenalty;
            codes.add("BEHAVIOR_AMOUNT_OUTLIER");
            factors.add(new TransactionRiskFactor(
                    tx.getTransactionId(),
                    "BEHAVIOR_AMOUNT_OUTLIER",
                    "BEHAVIORAL",
                    amtPenalty,
                    String.format("Transaction amount ($%,.2f) significantly exceeds your historical average ($%,.2f).",
                            amount, profile.getAvgAmount())
            ));
        }

        // 2. Familiar Location Comparison
        boolean unfamiliarLocation = false;
        String loc = tx.getLocation() != null ? tx.getLocation().trim() : "";
        if (!loc.isBlank() && profile.getCommonLocations() != null && !profile.getCommonLocations().isBlank()) {
            if (!containsTokenIgnoreCase(profile.getCommonLocations(), loc)) {
                unfamiliarLocation = true;
                score += 0.22;
                codes.add("BEHAVIOR_UNFAMILIAR_LOCATION");
                factors.add(new TransactionRiskFactor(
                        tx.getTransactionId(),
                        "BEHAVIOR_UNFAMILIAR_LOCATION",
                        "GEOGRAPHY",
                        0.22,
                        "Transaction originated from an unfamiliar location (" + loc + ")."
                ));
            }
        }

        // 3. Familiar Device Comparison
        boolean unfamiliarDevice = false;
        String dev = tx.getDeviceFingerprint() != null ? tx.getDeviceFingerprint().trim() : "";
        if (!dev.isBlank() && profile.getCommonDevices() != null && !profile.getCommonDevices().isBlank()) {
            if (!containsTokenIgnoreCase(profile.getCommonDevices(), dev)) {
                unfamiliarDevice = true;
                score += 0.25;
                codes.add("BEHAVIOR_UNFAMILIAR_DEVICE");
                factors.add(new TransactionRiskFactor(
                        tx.getTransactionId(),
                        "BEHAVIOR_UNFAMILIAR_DEVICE",
                        "DEVICE",
                        0.25,
                        "Unrecognized device detected during payment initiation."
                ));
            }
        }

        // 4. Typical Time-of-Day Pattern
        boolean unusualTime = false;
        if (tx.getTimestamp() != null && profile.getCommonHours() != null && !profile.getCommonHours().isBlank()) {
            int hour = ZonedDateTime.ofInstant(Instant.ofEpochMilli(tx.getTimestamp().getTime()), ZoneOffset.UTC).getHour();
            String hourToken = String.format("%02d", hour);
            if (!containsTokenIgnoreCase(profile.getCommonHours(), hourToken) && amountSpike) {
                unusualTime = true;
                score += 0.10;
                codes.add("BEHAVIOR_UNUSUAL_HOUR");
                factors.add(new TransactionRiskFactor(
                        tx.getTransactionId(),
                        "BEHAVIOR_UNUSUAL_HOUR",
                        "BEHAVIORAL",
                        0.10,
                        "Payment occurred outside your normal activity hours."
                ));
            }
        }

        // 5. Preferred Transaction Type Shift
        boolean unusualType = false;
        if (profile.getPreferredTxType() != null && tx.getTransactionType() != null
                && !profile.getPreferredTxType().equalsIgnoreCase(tx.getTransactionType().name())
                && amount > 2000.0) {
            unusualType = true;
            score += 0.12;
            codes.add("BEHAVIOR_RAIL_SHIFT");
            factors.add(new TransactionRiskFactor(
                    tx.getTransactionId(),
                    "BEHAVIOR_RAIL_SHIFT",
                    "BEHAVIORAL",
                    0.12,
                    "High-value payment used a different payment rail than your usual pattern."
            ));
        }

        return new BehavioralAssessment(score, zScore, amountSpike, unfamiliarLocation, unfamiliarDevice,
                unusualTime, unusualType, codes, factors);
    }

    /**
     * Updates the user's persisted behavioral profile using Welford's online variance algorithm.
     * Blocked transactions only update lastLocation/lastTxTimestamp (for travel checks) and never
     * corrupt trusted locations/devices or positive spending averages.
     */
    public static void updateProfile(UserBehaviorProfile profile, Transaction tx) {
        if (profile == null || tx == null) return;

        // Always track last known point-in-time for Haversine impossible travel checks
        if (tx.getLocation() != null && !tx.getLocation().isBlank()) {
            profile.setLastLocation(tx.getLocation());
        }
        profile.setLastTxTimestamp(tx.getTimestamp());

        if (tx.getStatus() == Transaction.Status.BLOCKED) {
            return; // Never learn fraudulent baseline values as normal behavior
        }

        double amount = tx.getAmount() != null ? tx.getAmount().doubleValue() : 0.0;
        int n = profile.getTxCount() + 1;
        double delta = amount - profile.getAvgAmount();
        double newMean = profile.getAvgAmount() + (delta / n);
        double delta2 = amount - newMean;
        double newM2 = profile.getM2Amount() + (delta * delta2);
        double newStdDev = (n > 1) ? Math.sqrt(Math.max(0.0, newM2 / (n - 1))) : 0.0;

        profile.setTxCount(n);
        profile.setAvgAmount(Math.round(newMean * 100.0) / 100.0);
        profile.setM2Amount(newM2);
        profile.setStdDevAmount(Math.round(newStdDev * 100.0) / 100.0);
        if (amount > profile.getMaxAmount()) {
            profile.setMaxAmount(amount);
        }

        // Only expand trusted baseline locations/devices on cleanly APPROVED transactions
        if (tx.getStatus() == Transaction.Status.APPROVED) {
            if (tx.getLocation() != null && !tx.getLocation().isBlank()) {
                profile.setCommonLocations(appendUniqueToken(profile.getCommonLocations(), tx.getLocation().trim(), 8));
            }
            if (tx.getDeviceFingerprint() != null && !tx.getDeviceFingerprint().isBlank()
                    && !tx.getDeviceFingerprint().startsWith("dev-fp-unknown")) {
                profile.setCommonDevices(appendUniqueToken(profile.getCommonDevices(), tx.getDeviceFingerprint().trim(), 8));
            }
            if (tx.getTimestamp() != null) {
                int hour = ZonedDateTime.ofInstant(Instant.ofEpochMilli(tx.getTimestamp().getTime()), ZoneOffset.UTC).getHour();
                profile.setCommonHours(appendUniqueToken(profile.getCommonHours(), String.format("%02d", hour), 12));
            }
            if (tx.getTransactionType() != null) {
                profile.setPreferredTxType(tx.getTransactionType().name());
            }
        }
    }

    private static boolean containsTokenIgnoreCase(String pipeList, String candidate) {
        if (pipeList == null || candidate == null) return false;
        String cand = candidate.trim().toLowerCase();
        return Arrays.stream(pipeList.split("[|,]"))
                .map(s -> s.trim().toLowerCase())
                .anyMatch(s -> !s.isEmpty() && (s.equals(cand) || cand.contains(s) || s.contains(cand)));
    }

    private static String appendUniqueToken(String existing, String token, int maxTokens) {
        List<String> tokens = new ArrayList<>();
        if (existing != null && !existing.isBlank()) {
            for (String s : existing.split("[|,]")) {
                String trimmed = s.trim();
                if (!trimmed.isEmpty() && !trimmed.equalsIgnoreCase(token)) {
                    tokens.add(trimmed);
                }
            }
        }
        tokens.add(token);
        if (tokens.size() > maxTokens) {
            tokens = tokens.subList(tokens.size() - maxTokens, tokens.size());
        }
        return String.join("|", tokens);
    }
}
