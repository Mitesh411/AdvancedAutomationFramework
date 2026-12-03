package org.miteshdandade.TestComponents;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.miteshdandade.resources.ConfigReader;
import org.testng.ITestResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Tracks per-test execution history, retry counts, and durations in a JSON store
 * to surface flaky tests and auto-quarantine chronic offenders.
 */
public final class FlakinessTracker {

    private static final Logger logger = LogManager.getLogger(FlakinessTracker.class);
    private static final Path STORE_PATH = Paths.get(
            System.getProperty("user.dir"), "reports", "flakiness-history.json"
    );
    private static final FlakinessTracker INSTANCE = new FlakinessTracker();

    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private final Map<String, TestMetrics> metricsByTest = new ConcurrentHashMap<>();

    private FlakinessTracker() {
        load();
    }

    public static FlakinessTracker getInstance() {
        return INSTANCE;
    }

    public static String getTestId(ITestResult result) {
        return result.getTestClass().getName() + "#" + result.getMethod().getMethodName();
    }

    public void recordRetry(ITestResult result) {
        TestMetrics metrics = metricsByTest.computeIfAbsent(getTestId(result), TestMetrics::new);
        metrics.retries++;
    }

    public void recordOutcome(ITestResult result, boolean passed) {
        TestMetrics metrics = metricsByTest.computeIfAbsent(getTestId(result), TestMetrics::new);
        long durationMs = Math.max(0L, result.getEndMillis() - result.getStartMillis());
        metrics.totalRuns++;
        if (passed) {
            metrics.passes++;
        } else {
            metrics.failures++;
        }
        metrics.lastDurationMs = durationMs;
        metrics.avgDurationMs = ((metrics.avgDurationMs * (metrics.totalRuns - 1)) + durationMs) / metrics.totalRuns;
        evaluateQuarantine(metrics);
    }

    public boolean isQuarantined(ITestResult result) {
        if (!ConfigReader.getBoolean("quarantineEnabled", true)) {
            return false;
        }
        TestMetrics metrics = metricsByTest.get(getTestId(result));
        return metrics != null && metrics.quarantined;
    }

    public List<TestMetrics> getTopFlakyTests(int limit) {
        return metricsByTest.values().stream()
                .filter(m -> m.retries > 0 || m.failures > 0)
                .sorted(Comparator.comparingDouble(TestMetrics::flakinessRate).reversed()
                        .thenComparingInt(m -> -m.retries))
                .limit(limit)
                .collect(Collectors.toList());
    }

    public synchronized void save() {
        try {
            Files.createDirectories(STORE_PATH.getParent());
            mapper.writeValue(STORE_PATH.toFile(), metricsByTest);
        } catch (IOException e) {
            logger.error("Failed to persist flakiness history to {}", STORE_PATH, e);
        }
    }

    private synchronized void load() {
        if (!Files.exists(STORE_PATH)) {
            return;
        }
        try {
            Map<String, TestMetrics> loaded = mapper.readValue(
                    STORE_PATH.toFile(),
                    new TypeReference<Map<String, TestMetrics>>() {
                    }
            );
            if (loaded != null) {
                metricsByTest.putAll(loaded);
            }
        } catch (IOException e) {
            logger.warn("Could not read existing flakiness history at {}; starting fresh.", STORE_PATH, e);
        }
    }

    private void evaluateQuarantine(TestMetrics metrics) {
        int minRuns = ConfigReader.getInt("quarantineMinRuns", 3);
        double threshold = Double.parseDouble(
                ConfigReader.getOrDefault("quarantineFailureRateThreshold", "0.5")
        );
        if (metrics.totalRuns >= minRuns && metrics.flakinessRate() >= threshold) {
            if (!metrics.quarantined) {
                metrics.quarantined = true;
                logger.warn("Auto-quarantining flaky test {} (rate={}, runs={})",
                        metrics.testId, String.format("%.2f", metrics.flakinessRate()), metrics.totalRuns);
            }
        } else if (metrics.quarantined && metrics.flakinessRate() < threshold) {
            metrics.quarantined = false;
        }
    }

    public static class TestMetrics {
        public String testId;
        public int totalRuns;
        public int passes;
        public int failures;
        public int retries;
        public long lastDurationMs;
        public double avgDurationMs;
        public boolean quarantined;

        public TestMetrics() {
        }

        public TestMetrics(String testId) {
            this.testId = testId;
        }

        public double flakinessRate() {
            if (totalRuns == 0) {
                return 0.0;
            }
            return (double) (failures + retries) / totalRuns;
        }
    }
}
