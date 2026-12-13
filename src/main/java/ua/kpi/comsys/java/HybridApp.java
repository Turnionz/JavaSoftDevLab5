package ua.kpi.comsys.java;

import ua.kpi.comsys.polyglot.java.ConversionRequest;
import ua.kpi.comsys.polyglot.java.JavaRateRepository;
import ua.kpi.comsys.polyglot.kotlin.CurrencyRiskProcessor;
import ua.kpi.comsys.polyglot.kotlin.RateRepositoryExtensionsKt;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class HybridApp {
    public static void main(String[] args) {
        System.out.println("=== Java 25 - Kotlin Polyglot Interop Application ===");

        // 1. Initialize JavaRateRepository
        var repo = new JavaRateRepository();

        // 2. Call Kotlin extension method via generated *Kt class
        String badge = RateRepositoryExtensionsKt.formattedHeader(repo);
        System.out.println("Extension Result: " + badge);

        // 3. Initialize Kotlin service with `repo`
        try (var service = new CurrencyRiskProcessor(repo)) {
            List<ConversionRequest> requests = List.of(
                    new ConversionRequest("USD", "EUR", new BigDecimal("100.00")),
                    new ConversionRequest("EUR", "UAH", new BigDecimal("200.00")),
                    new ConversionRequest("USD", "JPY", new BigDecimal("50.00"))
            );

            // 4. Call async Kotlin facade with default arguments (@JvmOverloads)
            CompletableFuture<List<BigDecimal>> future = service.convertBatchAsync(requests);

            var result = future.join();
            System.out.println("Processed result: " + result);
        }
    }
}
