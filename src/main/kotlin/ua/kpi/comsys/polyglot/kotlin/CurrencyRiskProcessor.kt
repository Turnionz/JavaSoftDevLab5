package ua.kpi.comsys.polyglot.kotlin

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.future
import ua.kpi.comsys.polyglot.java.ConversionRequest
import ua.kpi.comsys.polyglot.java.JavaRateRepository
import java.math.BigDecimal
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors

class CurrencyRiskProcessor(
    private val repository: JavaRateRepository
) : AutoCloseable {

    private val virtualThreadExecutor = Executors.newVirtualThreadPerTaskExecutor()
    private val loomDispatcher = virtualThreadExecutor.asCoroutineDispatcher()
    private val serviceScope = CoroutineScope(SupervisorJob() + loomDispatcher)

    suspend fun processBatchConversions(
        requests: List<ConversionRequest>,
        fallbackRate: BigDecimal,
        clientTier: String = "STANDARD"
    ): List<BigDecimal> = coroutineScope {
        require(fallbackRate > BigDecimal.ZERO) { "Fallback rate must be positive" }
        require(clientTier.isNotBlank()) { "Client tier must not be blank" }

        val feePolicy = repository.getFeePolicy(clientTier)
        val feeMultiplier = BigDecimal.ONE.add(feePolicy.feePercent())

        requests.map { req ->
            async(loomDispatcher) {
                val rate: BigDecimal = repository.findExchangeRate(
                    req.sourceCurrency(),
                    req.targetCurrency()
                ) ?: fallbackRate

                val baseAmount = req.amount().multiply(rate)
                baseAmount.multiply(feeMultiplier)
            }
        }.awaitAll()
    }

    @JvmOverloads
    @Throws(IllegalArgumentException::class)
    fun convertBatchAsync(
        requests: List<ConversionRequest>,
        fallbackRate: BigDecimal = BigDecimal.ONE,
        clientTier: String = "STANDARD"
    ): CompletableFuture<List<BigDecimal>> {
        require(fallbackRate > BigDecimal.ZERO) { "Fallback rate must be positive" }
        require(clientTier.isNotBlank()) { "Client tier must not be blank" }

        return serviceScope.future(loomDispatcher) {
            processBatchConversions(requests, fallbackRate, clientTier)
        }
    }

    override fun close() {
        serviceScope.cancel()
        loomDispatcher.close()
        virtualThreadExecutor.close()
    }

    companion object {
        @JvmStatic
        fun createDefault(): CurrencyRiskProcessor = CurrencyRiskProcessor(JavaRateRepository())

        @JvmStatic
        @JvmOverloads
        @Throws(IllegalArgumentException::class)
        fun convertWithDefaultRepository(
            requests: List<ConversionRequest>,
            fallbackRate: BigDecimal = BigDecimal.ONE,
            clientTier: String = "STANDARD"
        ): CompletableFuture<List<BigDecimal>> {
            val defaultProcessor = createDefault()
            return defaultProcessor.convertBatchAsync(requests, fallbackRate, clientTier)
                .whenComplete { _, _ -> defaultProcessor.close() }
        }
    }
}
