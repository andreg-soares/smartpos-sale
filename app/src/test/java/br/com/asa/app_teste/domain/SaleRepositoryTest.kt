package br.com.asa.app_teste.domain

import br.com.asa.network.mock.MockPaymentApi
import br.com.asa.network.model.PaymentType
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Test

class SaleRepositoryTest {

    private fun TestScope.repository(printer: Printer): SaleRepository {
        val api = MockPaymentApi(clock = { testScheduler.currentTime })
        val processor = SaleProcessor(api, printer, TEST_MERCHANT_ID, TEST_TERMINAL_ID)
        return SaleRepository(processor, this)
    }

    @Test
    fun saleFinishesAndPrints() = runTest {
        val printer = FakePrinter()
        val repository = repository(printer)

        repository.start(1000, PaymentType.DEBIT)
        advanceUntilIdle()

        Assert.assertEquals(SaleStatus.APPROVED, repository.sales.value.single().status)
        Assert.assertEquals(1, printer.printed.size)
    }

    @Test
    fun result() = runTest {
        val repository = repository(FakePrinter())

        val sale = repository.start(1000, PaymentType.CREDIT)
        advanceUntilIdle()
        Assert.assertEquals(
            listOf(sale.transactionId),
            repository.pendingResults.value.map { it.transactionId })

        repository.resultShow(sale.transactionId)

        Assert.assertTrue(repository.pendingResults.value.isEmpty())
    }

    @Test
    fun parallelSales() = runTest {
        val printer = FakePrinter()
        val repository = repository(printer)

        repository.start(1000, PaymentType.DEBIT)
        repository.start(1001, PaymentType.CREDIT)
        advanceUntilIdle()

        val statuses = repository.sales.value.associate { it.amount to it.status }
        Assert.assertEquals(SaleStatus.APPROVED, statuses[1000L])
        Assert.assertEquals(SaleStatus.REJECTED, statuses[1001L])
        Assert.assertEquals(2, printer.printed.size)
    }

    @Test
    fun reprint() = runTest {
        val printer = FakePrinter().apply { failing = true }
        val repository = repository(printer)
        val sale = repository.start(1000, PaymentType.DEBIT)
        advanceUntilIdle()
        Assert.assertFalse(repository.sales.value.single().printed)

        printer.failing = false
        repository.reprint(sale.transactionId)
        advanceUntilIdle()

        Assert.assertTrue(repository.sales.value.single().printed)
        Assert.assertEquals(1, printer.printed.size)
    }
}