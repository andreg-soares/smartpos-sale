package br.com.asa.app_teste

import android.app.Application
import br.com.asa.app_teste.config.PosConfig
import br.com.asa.app_teste.domain.Printer
import br.com.asa.app_teste.domain.SaleProcessor
import br.com.asa.app_teste.domain.SaleRepository
import br.com.asa.app_teste.print.ReceiptPrinter
import br.com.asa.network.PaymentAPI
import br.com.asa.network.http.HttpPaymentApi
import br.com.asa.network.mock.MockPaymentApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val printer: Printer by lazy { ReceiptPrinter(this) }

    private val api: PaymentAPI by lazy {
        if (PosConfig.USE_MOCK) MockPaymentApi()
        else HttpPaymentApi(PosConfig.BASE_URL, PosConfig.AES_KEY)
    }

    val saleProcessor: SaleProcessor by lazy {
        SaleProcessor(api, printer, PosConfig.MERCHANT_ID, PosConfig.TERMINAL_ID)
    }

    val saleRepository: SaleRepository by lazy { SaleRepository(saleProcessor, appScope) }
}