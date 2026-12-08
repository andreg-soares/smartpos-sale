package br.com.asa.network.mock

import br.com.asa.network.PaymentAPI
import br.com.asa.network.model.PollingResponse
import br.com.asa.network.model.TransactionRequest
import br.com.asa.network.model.TransactionStatus
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

enum class MockScenario { APPROVE, REJECT, NEVER_RESOLVE, COMM_ERROR }

fun scenarioByAmount(request: TransactionRequest): MockScenario =
    when ((request.amount % 100).toInt()) {
        1 -> MockScenario.REJECT
        2 -> MockScenario.NEVER_RESOLVE
        3 -> MockScenario.COMM_ERROR
        else -> MockScenario.APPROVE
    }

class MockPaymentApi(
    private val resolveAfterMs: Long = 2_000,
    private val scenarioFor: (TransactionRequest) -> MockScenario = ::scenarioByAmount,
    private val clock: () -> Long = System::currentTimeMillis
) : PaymentAPI {

    private class Entry(
        val request: TransactionRequest,
        val scenario: MockScenario,
        val createdAt: Long,
        @Volatile var undone: Boolean = false,
    )

    private val entries = ConcurrentHashMap<String, Entry>()

    override suspend fun authorize(request: TransactionRequest) {
        val scenario = scenarioFor(request)
        if (scenario == MockScenario.COMM_ERROR) throw IOException("MOCK : communication failure")
        entries.putIfAbsent(request.transactionId, Entry(request, scenario, clock()))
    }

    override suspend fun undo(request: TransactionRequest) {
        entries[request.transactionId]?.undone = true
    }

    override suspend fun poll(transactionId: String): PollingResponse? {
        val e = entries[transactionId] ?: return null
        val status = when {
            e.undone -> TransactionStatus.UNDONE
            e.scenario == MockScenario.NEVER_RESOLVE -> return null
            clock() - e.createdAt < resolveAfterMs -> return null
            e.scenario == MockScenario.REJECT -> TransactionStatus.REJECTED
            else -> TransactionStatus.APPROVED
        }
        val r = e.request
        return PollingResponse(r.paymentType, r.transactionId, r.amount, r.merchantId, r.terminalId, status)
    }

}