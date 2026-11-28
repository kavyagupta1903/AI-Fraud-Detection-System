package engine;

import java.io.Serializable;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * High-Throughput In-Memory Graph Intelligence Engine for Money Mule & Syndicate Ring Detection.
 * Models directed transactional edges (source -> destination) to identify fan-in concentration,
 * mule aggregation nodes, and cyclic layering loops in pure Java.
 */
public class AccountRelationshipGraph {

    private static volatile AccountRelationshipGraph instance;

    // Destination Account -> Set of distinct source accounts/cards
    private final ConcurrentHashMap<String, Set<String>> destinationSenders = new ConcurrentHashMap<>();
    // Destination Account -> Cumulative incoming volume in current window
    private final ConcurrentHashMap<String, Double> destinationIncomingVolume = new ConcurrentHashMap<>();
    // Directed Edges for cycle detection: Source -> Set of Destinations
    private final ConcurrentHashMap<String, Set<String>> sourceReceivers = new ConcurrentHashMap<>();

    private static final int MULE_FAN_IN_THRESHOLD = 3; // 3+ distinct sources funding 1 beneficiary
    private static final double MULE_VOLUME_SPIKE_THRESHOLD = 20000.0; // High concentration threshold

    private AccountRelationshipGraph() {}

    public static AccountRelationshipGraph getInstance() {
        if (instance == null) {
            synchronized (AccountRelationshipGraph.class) {
                if (instance == null) {
                    instance = new AccountRelationshipGraph();
                }
            }
        }
        return instance;
    }

    public static class GraphAnomalyResult implements Serializable {
        private static final long serialVersionUID = 1L;

        private final boolean isMuleCandidate;
        private final boolean isCyclicTransfer;
        private final int fanInDegree;
        private final double totalAggregatedVolume;
        private final double graphRiskScore;
        private final String diagnosticNote;

        public GraphAnomalyResult(boolean isMuleCandidate, boolean isCyclicTransfer, int fanInDegree,
                                  double totalAggregatedVolume, double graphRiskScore, String diagnosticNote) {
            this.isMuleCandidate = isMuleCandidate;
            this.isCyclicTransfer = isCyclicTransfer;
            this.fanInDegree = fanInDegree;
            this.totalAggregatedVolume = totalAggregatedVolume;
            this.graphRiskScore = graphRiskScore;
            this.diagnosticNote = diagnosticNote;
        }

        public boolean isMuleCandidate() {
            return isMuleCandidate;
        }

        public boolean isCyclicTransfer() {
            return isCyclicTransfer;
        }

        public int getFanInDegree() {
            return fanInDegree;
        }

        public double getTotalAggregatedVolume() {
            return totalAggregatedVolume;
        }

        public double getGraphRiskScore() {
            return graphRiskScore;
        }

        public String getDiagnosticNote() {
            return diagnosticNote;
        }
    }

    /**
     * Records an edge and evaluates whether the destination node represents an active mule funnel.
     *
     * @param sourceId sender account or card token
     * @param destinationId target beneficiary account or SWIFT recipient
     * @param amount transaction value
     * @return GraphAnomalyResult containing fan-in topology and anomaly score
     */
    public GraphAnomalyResult recordAndEvaluate(String sourceId, String destinationId, double amount) {
        if (sourceId == null || destinationId == null || sourceId.isBlank() || destinationId.isBlank()) {
            return new GraphAnomalyResult(false, false, 0, 0.0, 0.0, "Normal Topology");
        }

        // Clean identifiers
        String src = sourceId.trim().toUpperCase();
        String dst = destinationId.trim().toUpperCase();

        // 1. Update In-Degree (Senders into Destination)
        destinationSenders.computeIfAbsent(dst, k -> ConcurrentHashMap.newKeySet()).add(src);
        int fanIn = destinationSenders.get(dst).size();

        // 2. Update Out-Degree (Source into Destination)
        sourceReceivers.computeIfAbsent(src, k -> ConcurrentHashMap.newKeySet()).add(dst);

        // 3. Update Volume
        double newVol = destinationIncomingVolume.compute(dst, (k, current) -> (current == null ? 0.0 : current) + amount);

        // 4. Cycle Detection (Did destination previously transfer to this source?)
        boolean isCyclic = sourceReceivers.containsKey(dst) && sourceReceivers.get(dst).contains(src);

        // 5. Fan-In Mule Detection
        boolean isMule = fanIn >= MULE_FAN_IN_THRESHOLD || (fanIn >= 2 && newVol >= MULE_VOLUME_SPIKE_THRESHOLD);

        double score = 0.0;
        StringBuilder note = new StringBuilder();

        if (isMule) {
            score += 0.85;
            note.append(String.format("MULE_ACCOUNT_FAN_IN (Node: %s has %d distinct senders, Volume: $%,.2f)", dst, fanIn, newVol));
        }
        if (isCyclic) {
            score = Math.max(score, 0.90);
            if (note.length() > 0) note.append(" | ");
            note.append(String.format("CYCLIC_TRANSACTION_RING (%s <-> %s)", src, dst));
        }

        if (score == 0.0) {
            note.append(String.format("Normal Topology (In-Degree: %d)", fanIn));
        }

        return new GraphAnomalyResult(isMule, isCyclic, fanIn, newVol, Math.min(1.0, score), note.toString());
    }

    public void reset() {
        destinationSenders.clear();
        destinationIncomingVolume.clear();
        sourceReceivers.clear();
    }

    public int getTrackedNodesCount() {
        return destinationSenders.size() + sourceReceivers.size();
    }
}
