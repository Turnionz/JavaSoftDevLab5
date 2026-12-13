package ua.kpi.comsys.polyglot;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.kpi.comsys.polyglot.java.ConversionRequest;
import ua.kpi.comsys.polyglot.java.JavaRateRepository;
import ua.kpi.comsys.polyglot.kotlin.CurrencyRiskProcessor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurrencyRiskProcessorInteropTest {

    @Test
    @DisplayName("convertBatchAsync applies known rate, falls back on null rate, and adds fee multiplier")
    void shouldConvertBatchWithNullFallbackAndFee() {
        JavaRateRepository repo = new JavaRateRepository(
                Map.of("USD->EUR", new BigDecimal("0.90")),
                0L,
                0L
        );

        try (CurrencyRiskProcessor processor = new CurrencyRiskProcessor(repo)) {
            List<ConversionRequest> requests = List.of(
                    new ConversionRequest("USD", "EUR", new BigDecimal("100.00")),
                    new ConversionRequest("USD", "UNKNOWN", new BigDecimal("50.00"))
            );

            // Uses @JvmOverloads default parameters: fallbackRate = BigDecimal.ONE, clientTier = "STANDARD"
            List<BigDecimal> results = processor.convertBatchAsync(requests).join();

            assertEquals(2, results.size());
            // 100.00 * 0.90 * 1.01 = 90.9000
            assertEquals(0, new BigDecimal("90.90").compareTo(results.get(0)));
            // 50.00 * 1.0 (fallback) * 1.01 = 50.5000
            assertEquals(0, new BigDecimal("50.50").compareTo(results.get(1)));
        }
    }

    @Test
    @DisplayName("convertBatchAsync executes requests in parallel over Virtual Threads")
    void shouldExecuteRequestsInParallelOverVirtualThreads() {
        JavaRateRepository slowRepo = new JavaRateRepository(
                Map.of("USD->EUR", new BigDecimal("0.92")),
                160L,
                160L
        );

        List<ConversionRequest> batch = IntStream.range(0, 10)
                .mapToObj(i -> new ConversionRequest("USD", "EUR", new BigDecimal("10.00")))
                .toList();

        try (CurrencyRiskProcessor processor = new CurrencyRiskProcessor(slowRepo)) {
            long startNanos = System.nanoTime();
            List<BigDecimal> results = processor.convertBatchAsync(batch, BigDecimal.ONE, "VIP").join();
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);

            assertEquals(10, results.size());
            // Sequential execution of 10 x 160ms would take >= 1600ms; virtual threads finish in ~200-600ms
            assertTrue(elapsedMs < 900, "Expected parallel execution under 900ms, got: " + elapsedMs + "ms");
        }
    }

    @Test
    @DisplayName("@JvmThrows method throws IllegalArgumentException for invalid fallbackRate or clientTier")
    void shouldThrowIllegalArgumentExceptionFromJavaAbi() {
        JavaRateRepository repo = new JavaRateRepository(Map.of(), 0L, 0L);

        try (CurrencyRiskProcessor processor = new CurrencyRiskProcessor(repo)) {
            List<ConversionRequest> requests = List.of(
                    new ConversionRequest("USD", "EUR", BigDecimal.TEN)
            );

            assertThrows(IllegalArgumentException.class,
                    () -> processor.convertBatchAsync(requests, BigDecimal.ZERO));
            assertThrows(IllegalArgumentException.class,
                    () -> processor.convertBatchAsync(requests, BigDecimal.ONE, "   "));
        }
    }

    @Test
    @DisplayName("@JvmStatic factory methods work without .Companion in Java")
    void shouldInvokeJvmStaticMethodsDirectlyFromJava() {
        try (CurrencyRiskProcessor processor = CurrencyRiskProcessor.createDefault()) {
            assertNotNull(processor);
        }
    }
}
