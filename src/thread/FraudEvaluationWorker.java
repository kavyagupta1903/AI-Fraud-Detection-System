package thread;

import engine.EngineFactory;
import engine.FraudDetectionEngine;
import model.Transaction;
import service.TransactionService;

import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Consumer worker thread executing continuous asynchronous fraud evaluations.
 * Delegates context enrichment and atomic JDBC persistence cleanly to TransactionService.
 */
public class FraudEvaluationWorker implements Runnable {

    private static final Logger LOGGER = Logger.getLogger(FraudEvaluationWorker.class.getName());

    private final TransactionQueue queue;
    private final TransactionService transactionService;

    public FraudEvaluationWorker(TransactionQueue queue) {
        this.queue = queue;
        this.transactionService = new TransactionService();
    }

    @Override
    public void run() {
        LOGGER.info("FraudEvaluationWorker [" + Thread.currentThread().getName() + "] started.");

        while (!Thread.currentThread().isInterrupted()) {
            Transaction tx = null;
            try {
                tx = queue.poll(1, TimeUnit.SECONDS);
                if (tx == null) {
                    continue;
                }
                evaluateAndPersist(tx);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Unexpected error in FraudEvaluationWorker for TX: " +
                        (tx != null ? tx.getTransactionId() : "N/A"), e);
            }
        }

        LOGGER.info("FraudEvaluationWorker [" + Thread.currentThread().getName() + "] stopped.");
    }

    private void evaluateAndPersist(Transaction tx) {
        long startTime = System.currentTimeMillis();
        queue.incrementInFlight();
        try {
            FraudDetectionEngine engine = EngineFactory.getDefaultEngine();
            Map<String, Object> context = transactionService.buildEvaluationContext(tx);
            FraudDetectionEngine.FraudEvaluationResult result = engine.evaluate(tx, context);

            tx.setRiskScore(result.getRiskScore());
            tx.setStatus(result.getStatus());
            tx.setEvaluationNotes(result.getExplanation());
            tx.setDecisionEngine(engine.getEngineName());
            tx.setRiskFactors(result.getRiskFactors());

            transactionService.persistEvaluationAtomically(tx, result, context, startTime);

            long latency = Math.max(1L, System.currentTimeMillis() - startTime);
            LOGGER.info(String.format("Async Evaluation Finished for TX: %s in %dms | Engine: %s | Risk: %.2f | Status: %s",
                    tx.getTransactionId(), latency, engine.getEngineName(), tx.getRiskScore(), tx.getStatus()));
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Evaluation and persistence failed for TX: " + tx.getTransactionId(), e);
        } finally {
            queue.decrementInFlight();
        }
    }
}
