package br.com.asa.network

import br.com.asa.network.mock.MockPaymentApi
import br.com.asa.network.mock.MockScenario
import br.com.asa.network.mock.scenarioByAmount
import br.com.asa.network.model.PaymentType
import br.com.asa.network.model.TransactionRequest
import br.com.asa.network.model.TransactionStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert
import org.junit.Test
import java.io.IOException

class MockPaymentApiTest {

    private var now = 0L
    private val api = MockPaymentApi(resolveAfterMs = 2_000, clock = { now })

    private fun request(amount: Long) =
        TransactionRequest(PaymentType.DEBIT, "x-$amount", amount, "123456789012345", "12345678")

    @Test
    fun isChosenByTheCents() {
        Assert.assertEquals(MockScenario.APPROVE, scenarioByAmount(request(1000)))
        Assert.assertEquals(MockScenario.REJECT, scenarioByAmount(request(1001)))
        Assert.assertEquals(MockScenario.NEVER_RESOLVE, scenarioByAmount(request(1002)))
        Assert.assertEquals(MockScenario.COMM_ERROR, scenarioByAmount(request(1003)))
    }

    @Test
    fun approvedSale() = runBlocking {
        api.authorize(request(1000))

        Assert.assertNull(api.poll("x-1000"))
        now = 2_000
        Assert.assertEquals(TransactionStatus.APPROVED, api.poll("x-1000")?.status)
    }

    @Test
    fun rejectedSale() = runBlocking {
        api.authorize(request(1001))
        now = 2_000

        Assert.assertEquals(TransactionStatus.REJECTED, api.poll("x-1001")?.status)
    }

    @Test
    fun neverResolving() = runBlocking {
        api.authorize(request(1002))
        now = 60_000

        Assert.assertNull(api.poll("x-1002"))
    }

    @Test
    fun communicationError() {
        Assert.assertThrows(IOException::class.java) { runBlocking { api.authorize(request(1003)) } }
    }

    @Test
    fun undo() = runBlocking {
        api.authorize(request(1002))

        api.undo(request(1002))

        Assert.assertEquals(TransactionStatus.UNDONE, api.poll("x-1002")?.status)
    }

    @Test
    fun unknownTransaction() = runBlocking {
        Assert.assertNull(api.poll("does-not-exist"))
    }
}