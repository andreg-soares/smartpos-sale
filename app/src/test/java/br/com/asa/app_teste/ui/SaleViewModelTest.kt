package br.com.asa.app_teste.ui

import br.com.asa.app_teste.R
import br.com.asa.app_teste.domain.SaleProcessor
import br.com.asa.app_teste.domain.SaleRepository
import br.com.asa.app_teste.domain.FakePrinter
import br.com.asa.app_teste.domain.TEST_MERCHANT_ID
import br.com.asa.app_teste.domain.TEST_TERMINAL_ID
import br.com.asa.app_teste.ui.sale.SaleViewModel
import br.com.asa.network.mock.MockPaymentApi
import br.com.asa.network.model.PaymentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SaleViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): SaleViewModel {
        val api = MockPaymentApi(clock = { testScheduler.currentTime })
        val processor = SaleProcessor(api, FakePrinter(), TEST_MERCHANT_ID, TEST_TERMINAL_ID)
        return SaleViewModel(SaleRepository(processor, backgroundScope))
    }

    @Test
    fun zeroAmount() = runTest {
        val viewModel = viewModel()

        viewModel.startSale("R$ 0,00", PaymentType.DEBIT)

        Assert.assertEquals(R.string.sale_invalid_amount, viewModel.state.value.amountError)
        Assert.assertEquals(0, viewModel.state.value.sales.size)
    }

    @Test
    fun maskedAmount() = runTest {
        val viewModel = viewModel()

        viewModel.startSale("R$ 10,50", PaymentType.CREDIT)

        Assert.assertNull(viewModel.state.value.amountError)
        Assert.assertEquals(1050L, viewModel.state.value.sales.single().amount)
    }
}