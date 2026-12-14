package br.com.asa.app_teste.domain

import br.com.asa.network.PaymentAPI
import br.com.asa.network.mock.MockPaymentApi
import br.com.asa.network.model.PaymentType
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Test

class SaleProcessorTest {

    private fun TestScope.mock() = MockPaymentApi(clock = { testScheduler.currentTime })

    private fun processor(api: PaymentAPI, printer: Printer) =
        SaleProcessor(api, printer, TEST_MERCHANT_ID, TEST_TERMINAL_ID)

    private fun sale(amount: Long) = Sale("t-$amount", amount, PaymentType.DEBIT)

    @Test
    fun approvedSale() = runTest {
        val printer = FakePrinter()
        val result = processor(mock(), printer).process(sale(1000))

        Assert.assertEquals(SaleStatus.APPROVED, result.status)
        Assert.assertTrue(result.printed)
        Assert.assertEquals(1, printer.printed.size)
    }

    @Test
    fun rejectedSale() = runTest {
        val printer = FakePrinter()
        val result = processor(mock(), printer).process(sale(1001))

        Assert.assertEquals(SaleStatus.REJECTED, result.status)
        Assert.assertEquals(1, printer.printed.size)
    }

    @Test
    fun saleThatNeverResolves() = runTest {
        val api = RecordingApi(mock())
        val result = processor(api, FakePrinter()).process(sale(1002))

        Assert.assertEquals(SaleStatus.UNDONE, result.status)
        Assert.assertEquals(1, api.undoCalls)
        Assert.assertEquals(15_000L, testScheduler.currentTime)
    }

    @Test
    fun communicationError() = runTest {
        val api = RecordingApi(mock())
        val result = processor(api, FakePrinter()).process(sale(1003))

        Assert.assertEquals(SaleStatus.UNDONE, result.status)
        Assert.assertEquals(1, api.undoCalls)
        Assert.assertEquals(0L, testScheduler.currentTime)
    }

    @Test
    fun undoKeepsFailing() = runTest {
        val api = RecordingApi(mock(), undoFails = true)
        val result = processor(api, FakePrinter()).process(sale(1003))

        Assert.assertEquals(SaleStatus.UNDO_FAILED, result.status)
        Assert.assertEquals(3, api.undoCalls)
    }

    @Test
    fun printerFailure() = runTest {
        val printer = FakePrinter().apply { failing = true }
        val result = processor(mock(), printer).process(sale(1000))

        Assert.assertEquals(SaleStatus.APPROVED, result.status)
        Assert.assertFalse(result.printed)
    }

    @Test
    fun cancelledMidFlight() = runTest {
        val api = RecordingApi(mock())
        val job = launch { processor(api, FakePrinter()).process(sale(1002)) }

        runCurrent()
        job.cancelAndJoin()

        Assert.assertEquals(1, api.undoCalls)
    }
}