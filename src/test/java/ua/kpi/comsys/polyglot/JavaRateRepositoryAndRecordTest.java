package ua.kpi.comsys.polyglot;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.kpi.comsys.polyglot.java.ConversionRequest;
import ua.kpi.comsys.polyglot.java.JavaRateRepository;
import ua.kpi.comsys.polyglot.java.RateFeePolicy;
import ua.kpi.comsys.polyglot.kotlin.RateRepositoryExtensionsKt;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JavaRateRepositoryAndRecordTest {

    @Test
    @DisplayName("ConversionRequest validates non-null currencies and positive amount")
    void shouldValidateConversionRequest() {
        assertThrows(NullPointerException.class,
                () -> new ConversionRequest(null, "EUR", BigDecimal.TEN));
        assertThrows(NullPointerException.class,
                () -> new ConversionRequest("USD", null, BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class,
                () -> new ConversionRequest(" ", "EUR", BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class,
                () -> new ConversionRequest("USD", "EUR", null));
        assertThrows(IllegalArgumentException.class,
                () -> new ConversionRequest("USD", "EUR", BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new ConversionRequest("USD", "EUR", new BigDecimal("-15.00")));
    }

    @Test
    @DisplayName("JavaRateRepository returns rate for known pairs and null for unknown pairs")
    void shouldReturnKnownRatesAndNullForUnknownPairs() {
        JavaRateRepository repo = new JavaRateRepository(
                Map.of("USD->EUR", new BigDecimal("0.92")),
                0L,
                0L
        );

        assertEquals(new BigDecimal("0.92"), repo.findExchangeRate("USD", "EUR"));
        assertNull(repo.findExchangeRate("USD", "JPY"));
    }

    @Test
    @DisplayName("JavaRateRepository returns non-null RateFeePolicy for client tiers")
    void shouldReturnFeePolicy() {
        JavaRateRepository repo = new JavaRateRepository(Map.of(), 0L, 0L);

        RateFeePolicy standard = repo.getFeePolicy("STANDARD");
        assertNotNull(standard);
        assertEquals(new BigDecimal("0.01"), standard.feePercent());
        assertFalse(standard.isVip());

        RateFeePolicy vip = repo.getFeePolicy("vip");
        assertTrue(vip.isVip());
    }

    @Test
    @DisplayName("Kotlin extension formattedHeader() is callable statically from Java via RateRepositoryExtensionsKt")
    void shouldCallKotlinExtensionFromJava() {
        JavaRateRepository repo = new JavaRateRepository(Map.of(), 0L, 0L);
        assertEquals("[PROVIDER: FX-RISK-25]", RateRepositoryExtensionsKt.formattedHeader(repo));
    }
}
