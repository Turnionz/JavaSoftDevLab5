package ua.kpi.comsys.polyglot.java;

import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

public class JavaRateRepository {

    public static final String MODULE_CODE = "FX-RISK-25";

    private static final long MIN_DELAY_MS = 150L;
    private static final long MAX_DELAY_MS = 250L;

    private final Map<String, BigDecimal> exchangeRates;
    private final long minDelayMs;
    private final long maxDelayMs;

    public JavaRateRepository() {
        this(defaultRates(), MIN_DELAY_MS, MAX_DELAY_MS);
    }

    public JavaRateRepository(Map<String, BigDecimal> exchangeRates, long minDelayMs, long maxDelayMs) {
        this.exchangeRates = Map.copyOf(Objects.requireNonNull(exchangeRates, "Exchange rates required"));
        if (minDelayMs < 0 || maxDelayMs < minDelayMs) {
            throw new IllegalArgumentException("Invalid delay range");
        }
        this.minDelayMs = minDelayMs;
        this.maxDelayMs = maxDelayMs;
    }

    private static Map<String, BigDecimal> defaultRates() {
        return Map.of(
                "USD->EUR", new BigDecimal("0.92"),
                "EUR->USD", new BigDecimal("1.09"),
                "USD->UAH", new BigDecimal("41.50"),
                "UAH->USD", new BigDecimal("0.024"),
                "EUR->UAH", new BigDecimal("45.10"),
                "GBP->USD", new BigDecimal("1.27"),
                "USD->GBP", new BigDecimal("0.79")
        );
    }

    @Nullable
    public BigDecimal findExchangeRate(String from, String to) {
        Objects.requireNonNull(from, "Source currency must not be null");
        Objects.requireNonNull(to, "Target currency must not be null");

        simulateDatabaseLatency();

        String pairKey = from.trim().toUpperCase() + "->" + to.trim().toUpperCase();
        return exchangeRates.get(pairKey);
    }

    public RateFeePolicy getFeePolicy(String clientTier) {
        Objects.requireNonNull(clientTier, "Client tier must not be null");
        return new RateFeePolicy(new BigDecimal("0.01"), "VIP".equalsIgnoreCase(clientTier));
    }

    private void simulateDatabaseLatency() {
        long delay = (minDelayMs == maxDelayMs)
                ? minDelayMs
                : ThreadLocalRandom.current().nextLong(minDelayMs, maxDelayMs + 1);
        if (delay <= 0) {
            return;
        }
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Database rate lookup interrupted", e);
        }
    }
}
